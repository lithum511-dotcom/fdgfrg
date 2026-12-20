package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BluePayRepository
import com.example.data.LanguagePreferences
import com.example.data.MatchEvent
import com.example.data.SportCategory
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.signOut
import com.example.ui.components.BluePayBottomBar
import com.example.ui.components.BluePayTab
import com.example.ui.components.FloatingAiButton
import com.example.ui.components.stringsFor
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AiSupportSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalPolicySheet
import com.example.ui.screens.LiveScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SportsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VipAndPaymentScreen
import com.example.ui.theme.BluePayTheme
import com.example.ui.theme.MidnightNavy
import com.example.viewmodel.BluePayViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            BluePayTheme {
                BluePayRoot()
            }
        }
    }
}

@Composable
private fun BluePayRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langPrefs = remember(context) { LanguagePreferences(context) }
    val savedLang by langPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = "en")
    val strings = remember(savedLang) { stringsFor(savedLang) }

    var showSplash by remember { mutableStateOf(true) }
    var showLegalBeforeAuth by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(showSplash) {
        if (!showSplash && currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    when {
        showSplash -> {
            SplashScreen(
                strings = strings,
                onReady = { showSplash = false }
            )
        }

        currentUser == null -> {
            AuthScreen(
                strings = strings,
                currentLanguage = savedLang,
                onLanguageChange = { lang -> scope.launch { langPrefs.setLanguage(lang) } },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onOpenLegal = { showLegalBeforeAuth = true }
            )
            if (showLegalBeforeAuth) {
                LegalPolicySheet(onDismiss = { showLegalBeforeAuth = false })
            }
        }

        else -> {
            val uid = currentUser!!.uid
            key(uid) {
                val repo = remember(context) { BluePayRepository(context) }
                val viewModel: BluePayViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer { BluePayViewModel(uid = uid, repository = repo) }
                    }
                )
                BluePayAuthenticatedApp(
                    viewModel = viewModel,
                    savedLang = savedLang,
                    onPersistLanguage = { lang ->
                        scope.launch { langPrefs.setLanguage(lang) }
                        viewModel.updateLanguage(lang)
                    },
                    onSignOut = {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun BluePayAuthenticatedApp(
    viewModel: BluePayViewModel,
    savedLang: String,
    onPersistLanguage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val membershipState by viewModel.membershipState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val watchHistoryState by viewModel.watchHistoryState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val supportMessagesState by viewModel.supportMessagesState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val aiStreamingText by viewModel.aiStreamingText.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    val effectiveLang = (profileState as? UiState.Success)?.data?.language ?: savedLang
    val strings = remember(effectiveLang) { stringsFor(effectiveLang) }

    var currentTab by remember { mutableStateOf(BluePayTab.HOME) }
    var selectedSportFilter by remember { mutableStateOf<SportCategory?>(null) }
    var activePlayerMatch by remember { mutableStateOf<MatchEvent?>(null) }
    var showNotifications by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showLegalSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    val isVipActive = viewModel.isVipActive()
    val hasPendingPayment = viewModel.hasPendingPayment()
    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0

    // Full-screen overlay routes
    when {
        activePlayerMatch != null -> {
            val match = activePlayerMatch!!
            val canWatch = !match.requiresVip || isVipActive || viewModel.isAdmin
            VideoPlayerScreen(
                match = match,
                strings = strings,
                canWatch = canWatch,
                onBack = { activePlayerMatch = null },
                onUpgradeVip = {
                    activePlayerMatch = null
                    currentTab = BluePayTab.VIP
                },
                onOpenSupport = { showAiSheet = true },
                onSaveProgress = { pos, dur -> viewModel.recordWatchProgress(match, pos, dur) }
            )
        }

        showNotifications -> {
            NotificationsScreen(
                notificationsState = notificationsState,
                onMarkRead = { viewModel.markNotificationRead(it) },
                onBack = { showNotifications = false }
            )
        }

        showAdmin && viewModel.isAdmin -> {
            val usersState = viewModel.adminUsersState!!.collectAsStateWithLifecycle().value
            val adminPayState = viewModel.adminPaymentsState!!.collectAsStateWithLifecycle().value
            val adminMemState = viewModel.adminMembershipsState!!.collectAsStateWithLifecycle().value
            val adminTicketsState = viewModel.adminTicketsState!!.collectAsStateWithLifecycle().value
            val adminAuditState = viewModel.adminAuditLogsState!!.collectAsStateWithLifecycle().value
            AdminScreen(
                usersState = usersState,
                paymentsState = adminPayState,
                membershipsState = adminMemState,
                matchesState = matchesState,
                ticketsState = adminTicketsState,
                auditLogsState = adminAuditState,
                onApprovePayment = { pay, note -> viewModel.adminApprovePayment(pay, note) },
                onRejectPayment = { pay, reason -> viewModel.adminRejectPayment(pay, reason) },
                onToggleUserStatus = { user -> viewModel.adminToggleUserStatus(user) },
                onSaveMatch = { match -> viewModel.adminSaveMatch(match) },
                onToggleMatchPublished = { match -> viewModel.adminToggleMatchPublished(match) },
                onDeleteMatch = { id -> viewModel.adminDeleteMatch(id) },
                onResolveTicket = { t, reply -> viewModel.adminResolveTicket(t, reply) },
                onSeedSampleCatalog = { viewModel.adminSeedSampleCatalog() },
                onBack = { showAdmin = false }
            )
        }

        else -> {
            Scaffold(
                containerColor = MidnightNavy,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    BluePayBottomBar(
                        currentTab = currentTab,
                        strings = strings,
                        onTabSelected = { currentTab = it }
                    )
                },
                floatingActionButton = {
                    FloatingAiButton(onClick = { showAiSheet = true })
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        BluePayTab.HOME -> HomeScreen(
                            strings = strings,
                            profileState = profileState,
                            membershipState = membershipState,
                            matchesState = matchesState,
                            announcementsState = announcementsState,
                            watchHistoryState = watchHistoryState,
                            unreadNotifications = unreadCount,
                            isAdmin = viewModel.isAdmin,
                            isVipActive = isVipActive,
                            hasPendingPayment = hasPendingPayment,
                            onWatchMatch = { activePlayerMatch = it },
                            onSportSelected = { cat ->
                                selectedSportFilter = cat
                                currentTab = BluePayTab.SPORTS
                            },
                            onOpenNotifications = { showNotifications = true },
                            onOpenVip = { currentTab = BluePayTab.VIP },
                            onOpenAdmin = { showAdmin = true },
                            onSeedSampleCatalog = { viewModel.adminSeedSampleCatalog() }
                        )

                        BluePayTab.LIVE -> LiveScreen(
                            strings = strings,
                            matchesState = matchesState,
                            isAdmin = viewModel.isAdmin,
                            onWatchMatch = { activePlayerMatch = it },
                            onSeedSampleCatalog = { viewModel.adminSeedSampleCatalog() }
                        )

                        BluePayTab.SPORTS -> SportsScreen(
                            strings = strings,
                            matchesState = matchesState,
                            initialSport = selectedSportFilter,
                            isVipActive = isVipActive,
                            onWatchMatch = { activePlayerMatch = it }
                        )

                        BluePayTab.VIP -> VipAndPaymentScreen(
                            strings = strings,
                            membershipState = membershipState,
                            paymentsState = paymentsState,
                            isVipActive = isVipActive,
                            isBusy = isBusy,
                            onSubmitPayment = { method, ref, name, mime, b64, note ->
                                viewModel.submitPayment(
                                    method = method,
                                    referenceCode = ref,
                                    receiptFileName = name,
                                    receiptMimeType = mime,
                                    receiptBase64 = b64,
                                    note = note
                                )
                            },
                            onCancelPayment = { viewModel.cancelPayment(it) }
                        )

                        BluePayTab.PROFILE -> ProfileScreen(
                            strings = strings,
                            profileState = profileState,
                            membershipState = membershipState,
                            isAdmin = viewModel.isAdmin,
                            isVipActive = isVipActive,
                            currentLanguage = effectiveLang,
                            onLanguageChange = onPersistLanguage,
                            onUpdateName = { viewModel.updateDisplayName(it) },
                            onUpdateNotifPrefs = { all, match, vip ->
                                viewModel.updateNotificationPrefs(all, match, vip)
                            },
                            onOpenAdmin = { showAdmin = true },
                            onOpenSupport = { showAiSheet = true },
                            onOpenLegal = { showLegalSheet = true },
                            onRequestDeletion = { viewModel.requestAccountDeletion() },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    if (showAiSheet) {
        AiSupportSheet(
            strings = strings,
            messagesState = supportMessagesState,
            streamingText = aiStreamingText,
            isLoading = aiLoading,
            errorMessage = aiError,
            onSendMessage = { viewModel.sendAiMessage(it, effectiveLang) },
            onCreateTicket = { subject, msg -> viewModel.submitTicket(subject, msg) },
            onDismiss = {
                viewModel.clearAiError()
                showAiSheet = false
            }
        )
    }

    if (showLegalSheet) {
        LegalPolicySheet(onDismiss = { showLegalSheet = false })
    }
}
