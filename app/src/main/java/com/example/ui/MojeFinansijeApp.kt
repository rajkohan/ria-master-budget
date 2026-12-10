package com.example.ui

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.signOutFromGoogle
import com.example.data.remote.UserProfileDoc
import com.example.data.repository.FinanceFirestoreRepository
import com.example.ui.components.FintechGradientBackground
import com.example.ui.components.ModalBlurContainer
import com.example.ui.components.RiALogoMark
import com.example.ui.components.RiaSplashScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DugovanjeScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.PrihodiScreen
import com.example.ui.screens.ProfileAvatarView
import com.example.ui.screens.ProfileSelectionScreen
import com.example.ui.screens.RashodiScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UnosPodatakaScreen
import com.example.ui.screens.UstedjenoScreen
import com.example.ui.screens.ZaTrosakScreen
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.FinansijeRiaTheme
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalAppPalette
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_PRIHODI = "prihodi"
const val ROUTE_RASHODI = "rashodi"
const val ROUTE_USTEDJENO = "ustedjeno"
const val ROUTE_ZA_TROSAK = "za_trosak"
const val ROUTE_DUGOVANJE = "dugovanje"
const val ROUTE_UNOS = "unos"
const val ROUTE_PODESAVANJA = "podesavanja"
const val ROUTE_PRETRAGA = "pretraga"
const val ROUTE_IZVESTAJI = "izvestaji"

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    NavTab(ROUTE_DASHBOARD, "Pregled", Icons.Rounded.Dashboard, "nav_dashboard"),
    NavTab(ROUTE_PRIHODI, "Prihodi", Icons.Rounded.AttachMoney, "nav_prihodi"),
    NavTab(ROUTE_RASHODI, "Rashodi", Icons.Rounded.ReceiptLong, "nav_rashodi"),
    NavTab(ROUTE_UNOS, "Unos", Icons.Rounded.AddCircle, "nav_unos"),
    NavTab(ROUTE_USTEDJENO, "Štednja", Icons.Rounded.Savings, "nav_ustedjeno"),
    NavTab(ROUTE_DUGOVANJE, "Dugovi", Icons.Rounded.Handshake, "nav_dugovanje")
)

private val drawerRoutes = listOf(
    NavTab(ROUTE_DASHBOARD, "Pregled", Icons.Rounded.Dashboard, "drawer_dashboard"),
    NavTab(ROUTE_UNOS, "Unos podataka", Icons.Rounded.AddCircle, "drawer_unos"),
    NavTab(ROUTE_PRIHODI, "Prihodi", Icons.Rounded.AttachMoney, "drawer_prihodi"),
    NavTab(ROUTE_RASHODI, "Rashodi", Icons.Rounded.ReceiptLong, "drawer_rashodi"),
    NavTab(ROUTE_USTEDJENO, "Ušteđeno", Icons.Rounded.Savings, "drawer_ustedjeno"),
    NavTab(ROUTE_ZA_TROSAK, "Za Trošak", Icons.Rounded.AccountBalanceWallet, "drawer_za_trosak"),
    NavTab(ROUTE_DUGOVANJE, "Dugovanje", Icons.Rounded.Handshake, "drawer_dugovanje"),
    NavTab(ROUTE_PRETRAGA, "Globalna pretraga", Icons.Rounded.Search, "drawer_pretraga"),
    NavTab(ROUTE_IZVESTAJI, "Izveštaji i izvoz", Icons.Rounded.Assessment, "drawer_izvestaji"),
    NavTab(ROUTE_PODESAVANJA, "Podešavanja", Icons.Rounded.Settings, "drawer_podesavanja")
)

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
}

private enum class AppStage {
    SPLASH, LOADING_AUTH, GOOGLE_AUTH, MAIN
}

@Composable
fun FinansijeRiaApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    val repository = remember { FinanceFirestoreRepository(context.applicationContext) }
    val credentialManager = remember { CredentialManager.create(context) }

    val currentUser by remember { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var splashDone by remember { mutableStateOf(false) }
    var autoSignInChecked by remember { mutableStateOf(auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        } else {
            autoSignInChecked = true
        }
    }

    val stage = when {
        !splashDone -> AppStage.SPLASH
        !autoSignInChecked -> AppStage.LOADING_AUTH
        currentUser == null -> AppStage.GOOGLE_AUTH
        else -> AppStage.MAIN
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            (fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.97f, animationSpec = tween(420)))
                .togetherWith(fadeOut(tween(300, easing = FastOutSlowInEasing)))
        },
        label = "appStageTransition"
    ) { currentStage ->
        when (currentStage) {
            AppStage.SPLASH -> {
                FinansijeRiaTheme(darkTheme = true) {
                    RiaSplashScreen(onFinished = { splashDone = true })
                }
            }
            AppStage.LOADING_AUTH -> {
                FinansijeRiaTheme(darkTheme = true) {
                    FintechGradientBackground {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CyanHighlight)
                        }
                    }
                }
            }
            AppStage.GOOGLE_AUTH -> {
                FinansijeRiaTheme(darkTheme = true) {
                    ModalBlurContainer {
                        GoogleAuthScreen(onAuthSuccess = { /* authStateFlow updates automatically */ })
                    }
                }
            }
            AppStage.MAIN -> {
                val user = currentUser
                if (user != null) {
                    key(user.uid) {
                        val profileViewModel: ProfileViewModel = viewModel(
                            key = "profile_${user.uid}",
                            factory = viewModelFactory {
                                initializer {
                                    ProfileViewModel(
                                        repository = repository,
                                        currentUserId = user.uid,
                                        appContext = context.applicationContext
                                    )
                                }
                            }
                        )
                        val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
                        val activeProfile = profileState.activeProfile

                        AnimatedContent(
                            targetState = activeProfile,
                            transitionSpec = {
                                (fadeIn(tween(360, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.97f, animationSpec = tween(360)))
                                    .togetherWith(
                                        fadeOut(tween(240)) + scaleOut(targetScale = 0.98f, animationSpec = tween(240))
                                    )
                            },
                            label = "profileTransition"
                        ) { profile ->
                            if (profile == null) {
                                FinansijeRiaTheme(darkTheme = true) {
                                    ModalBlurContainer {
                                        ProfileSelectionScreen(
                                            state = profileState,
                                            googleEmail = user.email,
                                            onUnlockWithPassword = { prof, pwd, quick ->
                                                profileViewModel.unlockProfileWithPassword(prof, pwd, quick)
                                            },
                                            onQuickLogin = { prof ->
                                                profileViewModel.quickUnlockRemembered(prof)
                                            },
                                            onCreateProfile = { name, pwd, colorHex, avatarUri ->
                                                profileViewModel.createProfile(name, pwd, colorHex, avatarUri, autoEnter = true)
                                            },
                                            onUpdateProfile = { pid, name, newPwd, colorHex, avatarUri ->
                                                profileViewModel.updateProfile(pid, name, newPwd, colorHex, avatarUri)
                                            },
                                            onDeleteProfile = { pid ->
                                                profileViewModel.deleteProfile(pid)
                                            },
                                            onClearError = { profileViewModel.clearError() },
                                            onSignOutGoogle = {
                                                signOutFromGoogle(credentialManager = credentialManager, scope = scope)
                                            }
                                        )
                                    }
                                }
                            } else {
                                val allProfiles = (profileState.loadState as? ProfilesLoadState.Ready)?.profiles.orEmpty()
                                key("${user.uid}_${profile.id}") {
                                    val financeViewModel: FinanceViewModel = viewModel(
                                        key = "finance_${user.uid}_${profile.id}",
                                        factory = viewModelFactory {
                                            initializer {
                                                FinanceViewModel(
                                                    repository = repository,
                                                    currentUserId = user.uid,
                                                    profileId = profile.id
                                                )
                                            }
                                        }
                                    )
                                    val financeState by financeViewModel.uiState.collectAsStateWithLifecycle()

                                    FinansijeRiaTheme(darkTheme = financeState.isDarkMode) {
                                        ModalBlurContainer {
                                            AuthenticatedFinanceShell(
                                                state = financeState,
                                                activeProfile = profile,
                                                allProfiles = allProfiles,
                                                googleEmail = user.email,
                                                viewModel = financeViewModel,
                                                profileViewModel = profileViewModel,
                                                onSignOutGoogle = {
                                                    signOutFromGoogle(credentialManager = credentialManager, scope = scope)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun AuthenticatedFinanceShell(
    state: FinanceUiState,
    activeProfile: UserProfileDoc,
    allProfiles: List<UserProfileDoc>,
    googleEmail: String?,
    viewModel: FinanceViewModel,
    profileViewModel: ProfileViewModel,
    onSignOutGoogle: () -> Unit
) {
    val p = LocalAppPalette.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()

    LaunchedEffect(state.actionFeedback) {
        val msg = state.actionFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = p.navBar
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RiALogoMark(size = 48.dp, animated = false)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "RiA - MASTER BUDGET",
                                style = MaterialTheme.typography.titleMedium,
                                color = p.textPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Pametno upravljanje ličnim finansijama",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfileAvatarView(profile = activeProfile, size = 38.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(activeProfile.name, style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                            if (!googleEmail.isNullOrBlank()) {
                                Text(googleEmail, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = p.divider)
                    Spacer(modifier = Modifier.height(8.dp))

                    drawerRoutes.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationDrawerItem(
                            selected = selected,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                if (tab.route in listOf(ROUTE_ZA_TROSAK, ROUTE_PRETRAGA, ROUTE_IZVESTAJI, ROUTE_PODESAVANJA)) {
                                    navController.navigate(tab.route) { launchSingleTop = true }
                                } else {
                                    navigateTopLevel(tab.route)
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = IndigoAccent.copy(alpha = 0.22f),
                                selectedIconColor = CyanHighlight,
                                selectedTextColor = p.textPrimary,
                                unselectedIconColor = p.textSecondary,
                                unselectedTextColor = p.textPrimary
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = p.divider)
                    Spacer(modifier = Modifier.height(6.dp))
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            profileViewModel.switchProfile()
                        },
                        icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = "Promeni profil") },
                        label = { Text("Promeni korisnički profil") },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedIconColor = p.spending,
                            unselectedTextColor = p.spending
                        )
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            FintechGradientBackground {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = p.navBar,
                            modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                            NavigationRailItem(
                                selected = currentDestination?.route == ROUTE_ZA_TROSAK,
                                onClick = { navigateTopLevel(ROUTE_ZA_TROSAK) },
                                icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = "Za trošak") },
                                label = { Text("Za trošak", maxLines = 1) },
                                modifier = Modifier.testTag("nav_za_trosak")
                            )
                            NavigationRailItem(
                                selected = currentDestination?.route == ROUTE_PODESAVANJA,
                                onClick = { navigateTopLevel(ROUTE_PODESAVANJA) },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = "Podešavanja") },
                                label = { Text("Podeš.", maxLines = 1) },
                                modifier = Modifier.testTag("nav_podesavanja")
                            )
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!isExpanded) {
                                NavigationBar(
                                    containerColor = p.navBar
                                ) {
                                    bottomTabs.forEach { tab ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(tab.route) },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = CyanHighlight,
                                                selectedTextColor = CyanHighlight,
                                                unselectedIconColor = p.textMuted,
                                                unselectedTextColor = p.textMuted,
                                                indicatorColor = IndigoAccent.copy(alpha = 0.24f)
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_DASHBOARD,
                            enterTransition = {
                                fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 7 } +
                                    scaleIn(initialScale = 0.96f, animationSpec = tween(320))
                            },
                            exitTransition = {
                                fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 10 } +
                                    scaleOut(targetScale = 0.98f, animationSpec = tween(240))
                            },
                            popEnterTransition = {
                                fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it / 7 } +
                                    scaleIn(initialScale = 0.97f, animationSpec = tween(320))
                            },
                            popExitTransition = {
                                fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 7 } +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(240))
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(innerPadding)
                        ) {
                            composable(ROUTE_DASHBOARD) {
                                DashboardScreen(
                                    state = state,
                                    activeProfile = activeProfile,
                                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                                    onSelectScope = viewModel::setDashboardScope,
                                    onSelectYear = viewModel::selectYear,
                                    onSelectMonth = viewModel::selectMonth,
                                    onOpenUnos = { navigateTopLevel(ROUTE_UNOS) },
                                    onOpenPrihodi = { navigateTopLevel(ROUTE_PRIHODI) },
                                    onOpenRashodi = { navigateTopLevel(ROUTE_RASHODI) },
                                    onOpenUstedjeno = { navigateTopLevel(ROUTE_USTEDJENO) },
                                    onOpenZaTrosak = { navController.navigate(ROUTE_ZA_TROSAK) },
                                    onOpenDugovanje = { navigateTopLevel(ROUTE_DUGOVANJE) },
                                    onOpenSettings = { navController.navigate(ROUTE_PODESAVANJA) },
                                    onOpenSearch = { navController.navigate(ROUTE_PRETRAGA) },
                                    onOpenReports = { navController.navigate(ROUTE_IZVESTAJI) },
                                    onSwitchProfile = { profileViewModel.switchProfile() },
                                    onToggleTheme = { viewModel.toggleThemeMode(state.settings) }
                                )
                            }
                            composable(ROUTE_PRIHODI) {
                                PrihodiScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSelectScope = viewModel::setDashboardScope,
                                    onSelectYear = viewModel::selectYear,
                                    onSelectMonth = viewModel::selectMonth,
                                    onSaveBatch = { viewModel.savePrihodiBatch(it) },
                                    onUpdate = { id, draft -> viewModel.updatePrihod(id, draft) },
                                    onDelete = { viewModel.deletePrihod(it) }
                                )
                            }
                            composable(ROUTE_RASHODI) {
                                RashodiScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSelectScope = viewModel::setDashboardScope,
                                    onSelectYear = viewModel::selectYear,
                                    onSelectMonth = viewModel::selectMonth,
                                    onSaveBatch = { viewModel.saveRashodiBatch(it) },
                                    onUpdate = { id, draft -> viewModel.updateRashod(id, draft) },
                                    onDelete = { viewModel.deleteRashod(it) }
                                )
                            }
                            composable(ROUTE_USTEDJENO) {
                                UstedjenoScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSelectScope = viewModel::setDashboardScope,
                                    onSelectYear = viewModel::selectYear,
                                    onSelectMonth = viewModel::selectMonth,
                                    onSaveBatch = { viewModel.saveUstedjenoBatch(it) },
                                    onUpdate = { id, draft -> viewModel.updateUstedjeno(id, draft) },
                                    onDelete = { viewModel.deleteUstedjeno(it) }
                                )
                            }
                            composable(ROUTE_ZA_TROSAK) {
                                ZaTrosakScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onUpdateRashod = { id, draft -> viewModel.updateRashod(id, draft) },
                                    onDeleteRashod = { viewModel.deleteRashod(it) }
                                )
                            }
                            composable(ROUTE_DUGOVANJE) {
                                DugovanjeScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveBatch = { viewModel.saveDugovanjaBatch(it) },
                                    onUpdate = { id, draft -> viewModel.updateDugovanje(id, draft) },
                                    onToggleStatus = { viewModel.toggleDugovanjeStatus(it) },
                                    onDelete = { viewModel.deleteDugovanje(it) }
                                )
                            }
                            composable(ROUTE_UNOS) {
                                UnosPodatakaScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSavePrihodiBatch = { viewModel.savePrihodiBatch(it) },
                                    onSaveRashodiBatch = { viewModel.saveRashodiBatch(it) },
                                    onSaveUstedjenoBatch = { viewModel.saveUstedjenoBatch(it) },
                                    onSaveDugovanjaBatch = { viewModel.saveDugovanjaBatch(it) }
                                )
                            }
                            composable(ROUTE_PODESAVANJA) {
                                SettingsScreen(
                                    state = state,
                                    activeProfile = activeProfile,
                                    allProfiles = allProfiles,
                                    googleEmail = googleEmail,
                                    onBack = { navController.popBackStack() },
                                    onSaveSettings = { y, m, rate, expC, incC, debtC, theme, notif ->
                                        viewModel.updateSettings(y, m, rate, expC, incC, debtC, theme, notif)
                                    },
                                    onCreateProfile = { name, pwd, colorHex, avatarUri ->
                                        profileViewModel.createProfile(name, pwd, colorHex, avatarUri, autoEnter = false)
                                    },
                                    onUpdateProfile = { pid, name, pwd, colorHex, avatarUri ->
                                        profileViewModel.updateProfile(pid, name, pwd, colorHex, avatarUri)
                                    },
                                    onDeleteProfile = { pid -> profileViewModel.deleteProfile(pid) },
                                    onSwitchProfile = { profileViewModel.switchProfile() },
                                    onSignOutGoogle = onSignOutGoogle
                                )
                            }
                            composable(ROUTE_PRETRAGA) {
                                SearchScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenModule = { mod ->
                                        when (mod) {
                                            "PRIHODI" -> navigateTopLevel(ROUTE_PRIHODI)
                                            "RASHODI" -> navigateTopLevel(ROUTE_RASHODI)
                                            "STEDNJA" -> navigateTopLevel(ROUTE_USTEDJENO)
                                            "DUGOVANJA" -> navigateTopLevel(ROUTE_DUGOVANJE)
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_IZVESTAJI) {
                                ReportsScreen(
                                    state = state,
                                    profileName = activeProfile.name,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
