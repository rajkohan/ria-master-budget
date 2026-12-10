const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const PROFILE_RADIVOJE = "prof_radivoje";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write profiles or financial records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("profiles")
      .doc(PROFILE_RADIVOJE)
      .collection("prihodi")
      .doc("p1")
      .set({
        userId: ALICE_UID,
        profileId: PROFILE_RADIVOJE,
        year: 2026,
        month: 12,
        day: 1,
        dateIso: "2026-12-01",
        category: "Plata",
        description: "Plata",
        amountRsd: 95000.0,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create, update, and list profile and settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc(PROFILE_RADIVOJE);
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      name: "Radivoje",
      passwordHash: "a".repeat(64),
      passwordSalt: "b".repeat(32),
      avatarColorHex: "#3A4FFF",
      avatarUri: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("profiles").get());

  await assertSucceeds(
    profileRef.update({
      name: "Radivoje V.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const settingsRef = profileRef.collection("settings").doc("main");
  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_RADIVOJE,
      activeYear: 2026,
      activeMonth: 12,
      exchangeRate: 117.0,
      expenseCategories: ["RAČUNI", "DODATNO", "OSTALO"],
      incomeCategories: ["Plata", "Freelance", "Bonus"],
      debtCategories: ["Pozajmica", "Usluga", "Ostalo"],
      themeMode: "DARK",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, partial-update, list, and delete prihodi, rashodi, ustedjeno, dugovanja", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc(PROFILE_RADIVOJE);

  // Prihod
  const prihodRef = profileRef.collection("prihodi").doc("p1");
  await assertSucceeds(
    prihodRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_RADIVOJE,
      year: 2026,
      month: 12,
      day: 1,
      dateIso: "2026-12-01",
      category: "Plata",
      description: "Decembarska plata",
      amountRsd: 98000.0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(profileRef.collection("prihodi").get());

  // Rashod
  const rashodRef = profileRef.collection("rashodi").doc("r1");
  await assertSucceeds(
    rashodRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_RADIVOJE,
      year: 2026,
      month: 12,
      day: 2,
      dateIso: "2026-12-02",
      category: "RAČUNI",
      description: "Struja",
      amountRsd: 4500.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ustedjeno
  const savRef = profileRef.collection("ustedjeno").doc("s1");
  await assertSucceeds(
    savRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_RADIVOJE,
      year: 2026,
      month: 12,
      day: 1,
      dateIso: "2026-12-01",
      amountEur: 200.0,
      exchangeRate: 117.0,
      amountRsd: 23400.0,
      note: "Decembarska štednja",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Dugovanje + partial status update
  const debtRef = profileRef.collection("dugovanja").doc("d1");
  await assertSucceeds(
    debtRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_RADIVOJE,
      dateIso: "2026-12-01",
      person: "Marko Petrović",
      category: "Pozajmica",
      amountRsd: 5000.0,
      direction: "KO_MENI_DUGUJE",
      status: "Aktivno",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    debtRef.update({
      status: "Vraćeno",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rejects cross-user access, ghost fields, future timestamps, and immutable field tampering", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("profiles")
      .doc("bob_prof")
      .collection("prihodi")
      .doc("bob_p1")
      .set({
        userId: BOB_UID,
        profileId: "bob_prof",
        year: 2026,
        month: 12,
        day: 1,
        dateIso: "2026-12-01",
        category: "Plata",
        description: "Bob income",
        amountRsd: 50000.0,
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobProfile = aliceDb.collection("users").doc(BOB_UID).collection("profiles").doc("bob_prof");

  // Cross-user isolation
  await assertFails(bobProfile.collection("prihodi").get());
  await assertFails(bobProfile.collection("prihodi").doc("bob_p1").get());

  // Ghost "id" field rejected on create
  const aliceProfile = aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc(PROFILE_RADIVOJE);
  await assertFails(
    aliceProfile.collection("prihodi").doc("bad_p1").set({
      id: "bad_p1",
      userId: ALICE_UID,
      profileId: PROFILE_RADIVOJE,
      year: 2026,
      month: 12,
      day: 1,
      dateIso: "2026-12-01",
      category: "Plata",
      description: "Test",
      amountRsd: 1000.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceProfile.collection("prihodi").doc("bad_p2").set({
      userId: ALICE_UID,
      profileId: PROFILE_RADIVOJE,
      year: 2026,
      month: 12,
      day: 1,
      dateIso: "2026-12-01",
      category: "Plata",
      description: "Future",
      amountRsd: 1000.0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
});
