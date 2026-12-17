package com.arshfaris.xflox

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.arshfaris.xflox.ai.XaiSupportService
import com.arshfaris.xflox.config.configureAppCheck
import com.arshfaris.xflox.data.AuthHelper
import com.arshfaris.xflox.data.SupabaseSession
import com.arshfaris.xflox.data.SupabaseStorageService
import com.arshfaris.xflox.data.UserPreferencesStore
import com.arshfaris.xflox.data.XfloxRepository
import com.arshfaris.xflox.data.authStateFlow
import com.arshfaris.xflox.model.CallSession
import com.arshfaris.xflox.model.CaptureDestination
import com.arshfaris.xflox.rtc.AgoraCallManager
import com.arshfaris.xflox.security.ChatVaultStore
import com.arshfaris.xflox.ui.components.CosmicBackdrop
import com.arshfaris.xflox.ui.components.CurvedRotatingDock
import com.arshfaris.xflox.ui.components.DockTab
import com.arshfaris.xflox.ui.screens.AgoraCallOverlay
import com.arshfaris.xflox.ui.screens.AuthScreen
import com.arshfaris.xflox.ui.screens.ChatListScreen
import com.arshfaris.xflox.ui.screens.ChatScreen
import com.arshfaris.xflox.ui.screens.CreateScreen
import com.arshfaris.xflox.ui.screens.HomeScreen
import com.arshfaris.xflox.ui.screens.IncomingCallBanner
import com.arshfaris.xflox.ui.screens.ProfileSettingsScreen
import com.arshfaris.xflox.ui.screens.ReelsScreen
import com.arshfaris.xflox.ui.screens.SuspendedAccountScreen
import com.arshfaris.xflox.ui.theme.XfloxTheme
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mandatory App Check initialization BEFORE setContent or any Firebase AI Logic calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            XfloxTheme {
                XfloxAppRoot()
            }
        }
    }
}

@Composable
fun XfloxAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by Firebase.auth
        .authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var supabaseSession by remember { mutableStateOf<SupabaseSession?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            AuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    val sbSession = supabaseSession

    if (user == null && sbSession == null) {
        AuthScreen(
            onGoogleAuthSuccess = {},
            onSupabaseAuthSuccess = { session ->
                supabaseSession = session
            }
        )
    } else {
        val sessionId = user?.uid ?: sbSession!!.userId
        val initialDisplayName = user?.displayName ?: sbSession?.fullName.orEmpty()
        val initialUsername = sbSession?.username.orEmpty()
        val initialEmail = user?.email ?: sbSession?.email.orEmpty()

        key(sessionId) {
            AuthenticatedXfloxShell(
                sessionUserId = sessionId,
                firebaseUser = user,
                initialDisplayName = initialDisplayName,
                initialUsername = initialUsername,
                initialEmail = initialEmail,
                onSignOut = {
                    supabaseSession = null
                    if (Firebase.auth.currentUser != null) {
                        AuthHelper.signOut(credentialManager = credentialManager, scope = scope)
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedXfloxShell(
    sessionUserId: String,
    firebaseUser: FirebaseUser?,
    initialDisplayName: String,
    initialUsername: String,
    initialEmail: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: XfloxViewModel = viewModel(
        key = sessionUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                XfloxViewModel(
                    repository = XfloxRepository(app),
                    storageService = SupabaseStorageService(app),
                    preferencesStore = UserPreferencesStore(app),
                    chatVaultStore = ChatVaultStore(app),
                    xaiSupportService = XaiSupportService(),
                    agoraCallManager = AgoraCallManager(app),
                    currentUserId = sessionUserId,
                    firebaseUser = firebaseUser,
                    initialDisplayName = initialDisplayName,
                    initialUsername = initialUsername,
                    initialEmail = initialEmail
                )
            }
        }
    )

    val currentUserProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val isAdminUser by viewModel.isAdminUser.collectAsStateWithLifecycle()

    // Lock out suspended accounts with direct Help & Support escalation
    if (currentUserProfile.isSuspended && !isAdminUser) {
        SuspendedAccountScreen(
            viewModel = viewModel,
            onSignOut = onSignOut
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: DockTab.HOME.route

    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val incomingCall by viewModel.incomingCall.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    var pendingAcceptCall by remember { mutableStateOf<CallSession?>(null) }
    val acceptCallPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val call = pendingAcceptCall
        pendingAcceptCall = null
        val audioOk = grants[Manifest.permission.RECORD_AUDIO] == true
        val camOk = call == null || !call.videoCall || grants[Manifest.permission.CAMERA] == true
        if (call != null && audioOk && camOk) {
            viewModel.acceptIncomingCall(call)
        } else if (call != null) {
            viewModel.declineIncomingCall(call)
            viewModel.postStatusMessage("Microphone/Camera permission required to join call")
        }
    }

    fun navigateToDockTab(tab: DockTab) {
        viewModel.closeActiveChat()
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openChatRoute(peerUid: String) {
        navController.navigate("chat/$peerUid") {
            launchSingleTop = true
        }
    }

    val selectedTab = when {
        currentRoute.startsWith("chat/") -> DockTab.CHAT
        else -> DockTab.entries.firstOrNull { it.route == currentRoute } ?: DockTab.HOME
    }

    // Strict Auto-Hide: Curved Rotating Dock appears ONLY on Profile / Settings screen
    val showCurvedDock = activeCall == null && currentRoute == DockTab.PROFILE.route

    CosmicBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = DockTab.HOME.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(DockTab.HOME.route) {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenChat = { peerUid -> openChatRoute(peerUid) },
                        onOpenChatTab = { navigateToDockTab(DockTab.CHAT) },
                        onOpenReels = { navigateToDockTab(DockTab.REELS) },
                        onOpenProfile = { navigateToDockTab(DockTab.PROFILE) }
                    )
                }

                composable(DockTab.REELS.route) {
                    ReelsScreen(
                        viewModel = viewModel,
                        onBackHome = { navigateToDockTab(DockTab.HOME) },
                        onOpenCreate = { navigateToDockTab(DockTab.CREATE) },
                        onOpenProfile = { navigateToDockTab(DockTab.PROFILE) }
                    )
                }

                composable(DockTab.CREATE.route) {
                    CreateScreen(
                        viewModel = viewModel,
                        onPublished = { dest ->
                            when (dest) {
                                CaptureDestination.REELS -> navigateToDockTab(DockTab.REELS)
                                CaptureDestination.FEED, CaptureDestination.STORY -> navigateToDockTab(DockTab.HOME)
                            }
                        },
                        onOpenProfile = { navigateToDockTab(DockTab.PROFILE) }
                    )
                }

                composable(DockTab.CHAT.route) {
                    ChatListScreen(
                        viewModel = viewModel,
                        onOpenChat = { peerUid -> openChatRoute(peerUid) },
                        onBackHome = { navigateToDockTab(DockTab.HOME) },
                        onOpenProfile = { navigateToDockTab(DockTab.PROFILE) }
                    )
                }

                composable(
                    route = "chat/{peerUid}",
                    arguments = listOf(navArgument("peerUid") { type = NavType.StringType })
                ) { entry ->
                    val peerUid = entry.arguments?.getString("peerUid").orEmpty()
                    ChatScreen(
                        peerUid = peerUid,
                        viewModel = viewModel,
                        onBack = {
                            viewModel.closeActiveChat()
                            navController.popBackStack()
                        }
                    )
                }

                composable(DockTab.PROFILE.route) {
                    ProfileSettingsScreen(
                        viewModel = viewModel,
                        onSignOut = onSignOut
                    )
                }
            }

            // Curved Rotating Navigation Wheel Dock (Smart Auto-Hide)
            CurvedRotatingDock(
                visible = showCurvedDock,
                selectedTab = selectedTab,
                onSelectTab = { tab -> navigateToDockTab(tab) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Incoming Agora Call Banner
            val ringing = incomingCall
            if (ringing != null && activeCall == null) {
                IncomingCallBanner(
                    call = ringing,
                    onAccept = {
                        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
                        if (ringing.videoCall) needed.add(Manifest.permission.CAMERA)
                        val granted = needed.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }
                        if (granted) {
                            viewModel.acceptIncomingCall(ringing)
                        } else {
                            pendingAcceptCall = ringing
                            acceptCallPermissionLauncher.launch(needed.toTypedArray())
                        }
                    },
                    onDecline = { viewModel.declineIncomingCall(ringing) },
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            // Active Agora Call Full-Screen Overlay
            val call = activeCall
            if (call != null) {
                AgoraCallOverlay(
                    call = call,
                    myUid = sessionUserId,
                    callManager = viewModel.agoraCallManager,
                    onEndCall = { viewModel.endActiveCall() }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showCurvedDock) 156.dp else 16.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}
