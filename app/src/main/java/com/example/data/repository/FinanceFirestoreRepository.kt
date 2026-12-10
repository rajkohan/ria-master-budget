package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.auth.PasswordHashUtil
import com.example.data.remote.AppThemeMode
import com.example.data.remote.DebtDirection
import com.example.data.remote.DebtStatus
import com.example.data.remote.DugovanjeDoc
import com.example.data.remote.OperationType
import com.example.data.remote.PrihodDoc
import com.example.data.remote.ProfileSettingsDoc
import com.example.data.remote.RashodDoc
import com.example.data.remote.UserProfileDoc
import com.example.data.remote.UstedjenoDoc
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class PrihodDraft(
    val year: Int,
    val month: Int,
    val day: Int,
    val dateIso: String,
    val description: String,
    val amountRsd: Double,
    val category: String = "Prihod"
)

data class RashodDraft(
    val year: Int,
    val month: Int,
    val day: Int,
    val dateIso: String,
    val category: String,
    val description: String,
    val amountRsd: Double
)

data class UstedjenoDraft(
    val year: Int,
    val month: Int,
    val day: Int,
    val dateIso: String,
    val amountEur: Double,
    val exchangeRate: Double,
    val amountRsd: Double,
    val note: String = ""
)

data class DugovanjeDraft(
    val dateIso: String,
    val person: String,
    val category: String,
    val amountRsd: Double,
    val direction: DebtDirection,
    val status: DebtStatus,
    val note: String
)

class FinanceFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val databaseId = context.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(databaseId)
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                instance.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Already started/configured
            }
            return instance
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Korisnik mora biti prijavljen putem Google naloga.")

    private fun profileRef(uid: String, profileId: String) =
        db.collection("users").document(uid).collection("profiles").document(profileId)

    // --- PROFILES ---

    fun observeProfiles(userId: String): Flow<List<UserProfileDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Neslaganje korisničkog ID-a." }
        val path = "users/$uid/profiles"
        emitAll(
            db.collection("users").document(uid).collection("profiles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createProfile(
        userId: String,
        name: String,
        password: String,
        avatarColorHex: String,
        avatarUri: String
    ): Result<String> {
        val cleanName = name.trim()
        val profileId = "prof_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/profiles/$profileId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(cleanName.length in 1..40) { "Ime profila mora imati između 1 i 40 karaktera." }
            require(password.length >= 4) { "Lozinka mora imati najmanje 4 karaktera." }

            val salt = PasswordHashUtil.generateSaltHex()
            val hash = PasswordHashUtil.hashPassword(password, salt)

            val batch = db.batch()
            val pRef = profileRef(uid, profileId)
            batch.set(
                pRef,
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "passwordHash" to hash,
                    "passwordSalt" to salt,
                    "avatarColorHex" to avatarColorHex,
                    "avatarUri" to avatarUri.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                pRef.collection("settings").document("main"),
                mapOf(
                    "userId" to uid,
                    "profileId" to profileId,
                    "activeYear" to 2026L,
                    "activeMonth" to 12L,
                    "exchangeRate" to 117.0,
                    "expenseCategories" to listOf("RAČUNI", "DODATNO", "OSTALO"),
                    "incomeCategories" to listOf("Plata", "Freelance", "Bonus", "Ostali prihodi"),
                    "debtCategories" to listOf("Pozajmica", "Usluga", "Kupovina", "Ostalo"),
                    "themeMode" to AppThemeMode.DARK.code,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(profileId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        profileId: String,
        name: String,
        newPassword: String?,
        avatarColorHex: String,
        avatarUri: String
    ): Result<Unit> {
        val cleanName = name.trim()
        val path = "users/$userId/profiles/$profileId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(cleanName.length in 1..40) { "Ime profila mora imati između 1 i 40 karaktera." }

            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "avatarColorHex" to avatarColorHex,
                "avatarUri" to avatarUri.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!newPassword.isNullOrBlank()) {
                require(newPassword.length >= 4) { "Nova lozinka mora imati najmanje 4 karaktera." }
                val salt = PasswordHashUtil.generateSaltHex()
                val hash = PasswordHashUtil.hashPassword(newPassword, salt)
                updates["passwordSalt"] = salt
                updates["passwordHash"] = hash
            }
            profileRef(uid, profileId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProfile(userId: String, profileId: String): Result<Unit> {
        val path = "users/$userId/profiles/$profileId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val pRef = profileRef(uid, profileId)
            val subCollections = listOf("prihodi", "rashodi", "ustedjeno", "dugovanja", "settings")
            for (sub in subCollections) {
                val docs = pRef.collection(sub).get().await()
                if (!docs.isEmpty) {
                    val batch = db.batch()
                    docs.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            pRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SETTINGS ---

    fun observeSettings(userId: String, profileId: String): Flow<ProfileSettingsDoc> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/profiles/$profileId/settings/main"
        emitAll(
            profileRef(uid, profileId).collection("settings").document("main")
                .snapshots()
                .map { snap ->
                    snap.toObject(ProfileSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: ProfileSettingsDoc(userId = uid, profileId = profileId)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun updateSettings(
        userId: String,
        profileId: String,
        activeYear: Int,
        activeMonth: Int,
        exchangeRate: Double,
        expenseCategories: List<String>,
        incomeCategories: List<String>,
        debtCategories: List<String>,
        themeMode: AppThemeMode,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/settings/main"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val expCats = expenseCategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(30)
                .ifEmpty { listOf("RAČUNI", "DODATNO", "OSTALO") }
            val incCats = incomeCategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(30)
                .ifEmpty { listOf("Plata") }
            val debtCats = debtCategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(30)
                .ifEmpty { listOf("Pozajmica") }

            val docRef = profileRef(uid, profileId).collection("settings").document("main")
            val snap = docRef.get().await()
            val payload = mapOf(
                "activeYear" to activeYear.coerceIn(2000, 2100).toLong(),
                "activeMonth" to activeMonth.coerceIn(1, 12).toLong(),
                "exchangeRate" to exchangeRate.coerceIn(1.0, 10000.0),
                "expenseCategories" to expCats,
                "incomeCategories" to incCats,
                "debtCategories" to debtCats,
                "themeMode" to themeMode.code,
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(
                    payload + mapOf(
                        "userId" to uid,
                        "profileId" to profileId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRIHODI ---

    fun observePrihodi(userId: String, profileId: String): Flow<List<PrihodDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/profiles/$profileId/prihodi"
        emitAll(
            profileRef(uid, profileId).collection("prihodi")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PrihodDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateIso }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addPrihodiBatch(userId: String, profileId: String, drafts: List<PrihodDraft>): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/prihodi"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(drafts.isNotEmpty())
            val batch = db.batch()
            val col = profileRef(uid, profileId).collection("prihodi")
            for (d in drafts) {
                val docRef = col.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "profileId" to profileId,
                        "year" to d.year.coerceIn(2000, 2100).toLong(),
                        "month" to d.month.coerceIn(1, 12).toLong(),
                        "day" to d.day.coerceIn(1, 31).toLong(),
                        "dateIso" to d.dateIso.take(10),
                        "category" to d.category.trim().take(60).ifEmpty { "Plata" },
                        "description" to d.description.trim().take(160),
                        "amountRsd" to d.amountRsd,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrihod(userId: String, profileId: String, id: String, draft: PrihodDraft): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/prihodi/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(id.isNotBlank())
            profileRef(uid, profileId).collection("prihodi").document(id).update(
                mapOf(
                    "year" to draft.year.coerceIn(2000, 2100).toLong(),
                    "month" to draft.month.coerceIn(1, 12).toLong(),
                    "day" to draft.day.coerceIn(1, 31).toLong(),
                    "dateIso" to draft.dateIso.take(10),
                    "category" to draft.category.trim().take(60).ifEmpty { "Plata" },
                    "description" to draft.description.trim().take(160),
                    "amountRsd" to draft.amountRsd,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePrihod(userId: String, profileId: String, id: String): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/prihodi/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            profileRef(uid, profileId).collection("prihodi").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- RASHODI ---

    fun observeRashodi(userId: String, profileId: String): Flow<List<RashodDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/profiles/$profileId/rashodi"
        emitAll(
            profileRef(uid, profileId).collection("rashodi")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RashodDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateIso }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addRashodiBatch(userId: String, profileId: String, drafts: List<RashodDraft>): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/rashodi"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(drafts.isNotEmpty())
            val batch = db.batch()
            val col = profileRef(uid, profileId).collection("rashodi")
            for (d in drafts) {
                val docRef = col.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "profileId" to profileId,
                        "year" to d.year.coerceIn(2000, 2100).toLong(),
                        "month" to d.month.coerceIn(1, 12).toLong(),
                        "day" to d.day.coerceIn(1, 31).toLong(),
                        "dateIso" to d.dateIso.take(10),
                        "category" to d.category.trim().take(60).ifEmpty { "OSTALO" },
                        "description" to d.description.trim().take(160),
                        "amountRsd" to d.amountRsd,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRashod(userId: String, profileId: String, id: String, draft: RashodDraft): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/rashodi/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(id.isNotBlank())
            profileRef(uid, profileId).collection("rashodi").document(id).update(
                mapOf(
                    "year" to draft.year.coerceIn(2000, 2100).toLong(),
                    "month" to draft.month.coerceIn(1, 12).toLong(),
                    "day" to draft.day.coerceIn(1, 31).toLong(),
                    "dateIso" to draft.dateIso.take(10),
                    "category" to draft.category.trim().take(60).ifEmpty { "OSTALO" },
                    "description" to draft.description.trim().take(160),
                    "amountRsd" to draft.amountRsd,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRashod(userId: String, profileId: String, id: String): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/rashodi/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            profileRef(uid, profileId).collection("rashodi").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- UŠTEĐENO ---

    fun observeUstedjeno(userId: String, profileId: String): Flow<List<UstedjenoDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/profiles/$profileId/ustedjeno"
        emitAll(
            profileRef(uid, profileId).collection("ustedjeno")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UstedjenoDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<UstedjenoDoc> { it.dateIso }.thenByDescending { it.year }.thenBy { it.month })
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addUstedjenoBatch(userId: String, profileId: String, drafts: List<UstedjenoDraft>): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/ustedjeno"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(drafts.isNotEmpty())
            val batch = db.batch()
            val col = profileRef(uid, profileId).collection("ustedjeno")
            for (d in drafts) {
                val docRef = col.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "profileId" to profileId,
                        "year" to d.year.coerceIn(2000, 2100).toLong(),
                        "month" to d.month.coerceIn(1, 12).toLong(),
                        "day" to d.day.coerceIn(1, 31).toLong(),
                        "dateIso" to d.dateIso.take(10),
                        "amountEur" to d.amountEur,
                        "exchangeRate" to d.exchangeRate.coerceAtLeast(1.0),
                        "amountRsd" to d.amountRsd,
                        "note" to d.note.trim().take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUstedjeno(userId: String, profileId: String, id: String, draft: UstedjenoDraft): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/ustedjeno/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            profileRef(uid, profileId).collection("ustedjeno").document(id).update(
                mapOf(
                    "year" to draft.year.coerceIn(2000, 2100).toLong(),
                    "month" to draft.month.coerceIn(1, 12).toLong(),
                    "day" to draft.day.coerceIn(1, 31).toLong(),
                    "dateIso" to draft.dateIso.take(10),
                    "amountEur" to draft.amountEur,
                    "exchangeRate" to draft.exchangeRate.coerceAtLeast(1.0),
                    "amountRsd" to draft.amountRsd,
                    "note" to draft.note.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUstedjeno(userId: String, profileId: String, id: String): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/ustedjeno/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            profileRef(uid, profileId).collection("ustedjeno").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DUGOVANJA ---

    fun observeDugovanja(userId: String, profileId: String): Flow<List<DugovanjeDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/profiles/$profileId/dugovanja"
        emitAll(
            profileRef(uid, profileId).collection("dugovanja")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DugovanjeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateIso }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addDugovanjaBatch(userId: String, profileId: String, drafts: List<DugovanjeDraft>): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/dugovanja"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(drafts.isNotEmpty())
            val batch = db.batch()
            val col = profileRef(uid, profileId).collection("dugovanja")
            for (d in drafts) {
                val docRef = col.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "profileId" to profileId,
                        "dateIso" to d.dateIso.take(10),
                        "person" to d.person.trim().take(80),
                        "category" to d.category.trim().take(60).ifEmpty { "Pozajmica" },
                        "amountRsd" to d.amountRsd,
                        "direction" to d.direction.code,
                        "status" to d.status.label,
                        "note" to d.note.trim().take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDugovanje(userId: String, profileId: String, id: String, draft: DugovanjeDraft): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/dugovanja/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            profileRef(uid, profileId).collection("dugovanja").document(id).update(
                mapOf(
                    "dateIso" to draft.dateIso.take(10),
                    "person" to draft.person.trim().take(80),
                    "category" to draft.category.trim().take(60).ifEmpty { "Pozajmica" },
                    "amountRsd" to draft.amountRsd,
                    "direction" to draft.direction.code,
                    "status" to draft.status.label,
                    "note" to draft.note.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDugovanjeStatus(userId: String, profileId: String, doc: DugovanjeDoc): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/dugovanja/${doc.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val nextStatus = if (doc.status == DebtStatus.AKTIVNO.label) {
                DebtStatus.VRACENO.label
            } else {
                DebtStatus.AKTIVNO.label
            }
            profileRef(uid, profileId).collection("dugovanja").document(doc.id).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDugovanje(userId: String, profileId: String, id: String): Result<Unit> {
        val path = "users/$userId/profiles/$profileId/dugovanja/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            profileRef(uid, profileId).collection("dugovanja").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(error: Throwable, operationType: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
