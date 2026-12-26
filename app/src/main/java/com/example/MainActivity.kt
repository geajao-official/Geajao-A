package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import com.example.data.model.GeajaoConstants
import com.example.data.model.SecretPanelMode
import com.example.data.model.UiState
import com.example.data.repository.GeajaoRepository
import com.example.notifications.GeajaoNotificationHelper
import com.example.ui.components.AppIconManager
import com.example.ui.components.AudioPreferences
import com.example.ui.components.CadetAvatarCircle
import com.example.ui.components.CadetRoleBadgePill
import com.example.ui.components.EarthArrivalOverlay
import com.example.ui.components.FirstTimeUserGuidePreferences
import com.example.ui.components.GeajaoAppIconEmblem
import com.example.ui.components.GeajaoStartupSplashOverlay
import com.example.ui.components.GeajaoUserGuideOverlay
import com.example.ui.components.InteractionSoundKind
import com.example.ui.components.MukhoshLogoEmblem
import com.example.ui.components.MukhoshLogoPreferences
import com.example.ui.components.OriginAwareMenuOverlay
import com.example.ui.components.StartupSoundEngine
import com.example.ui.components.VerificationStatusChip
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CadetIdVerificationGateScreen
import com.example.ui.screens.CallCommsScreen
import com.example.ui.screens.CommandCenterScreen
import com.example.ui.screens.DiscoveryFeedScreen
import com.example.ui.screens.EncryptedChatScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GeajaoAiBotScreen
import com.example.ui.screens.GeajaoSignInScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.signOutCadet
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.viewmodel.GeajaoViewModel
import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

import com.example.data.model.CustomStickerStore
import com.example.data.weather.RegionalWeatherService
import com.example.data.weather.WeatherCondition
import com.example.data.weather.WeatherPreferences
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.DistrictMapScreen
import com.example.ui.screens.ETournamentsScreen
import com.example.ui.theme.geajaoPrimaryBlueGradient

enum class GeajaoTab(val title: String, val icon: ImageVector, val testTag: String) {
    FEED("Feed", Icons.Default.DynamicFeed, "nav_tab_feed"),
    ETOURNAMENTS("E-Tournaments", Icons.Default.SportsEsports, "nav_tab_etournaments"),
    POST("Post", Icons.Default.Add, "nav_tab_post"),
    CHAT("Chat", Icons.Default.Lock, "nav_tab_chat"),
    FRIENDS("Friends", Icons.Default.Group, "nav_tab_friends"),
    MAP("Map", Icons.Default.LocationOn, "nav_tab_map"),
    CALLS("Calls", Icons.Default.Videocam, "nav_tab_calls"),
    ANALYTICS("Analytics", Icons.Default.Analytics, "nav_tab_analytics"),
    COMMAND("Command", Icons.Default.AdminPanelSettings, "nav_tab_command"),
    PROFILE("Profile", Icons.Default.Person, "nav_tab_profile")
}

class MainActivity : ComponentActivity() {
    private var pendingNavigateTab by mutableStateOf<String?>(null)
    private var pendingTargetChatId by mutableStateOf<String?>(null)
    private var pendingCallId by mutableStateOf<String?>(null)
    private var pendingAutoAcceptCall by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        ThemePreferences.init(this)
        extractNotificationDeepLink(intent)

        enableEdgeToEdge()
        setContent {
            val isDarkMode by ThemePreferences.isDarkModeFlow.collectAsStateWithLifecycle()
            val isWeatherEnabled by WeatherPreferences.isWeatherEffectsEnabled.collectAsStateWithLifecycle()
            val liveWeather by WeatherPreferences.currentWeather.collectAsStateWithLifecycle()
            val overrideWeather by WeatherPreferences.overrideCondition.collectAsStateWithLifecycle()
            val activeWeatherCondition = overrideWeather ?: liveWeather?.condition ?: WeatherCondition.CLEAR_CALM

            MyApplicationTheme(
                darkTheme = isDarkMode,
                weatherCondition = activeWeatherCondition,
                weatherThemeEnabled = isWeatherEnabled
            ) {
                GeajaoRootContainer(
                    pendingNavigateTab = pendingNavigateTab,
                    pendingTargetChatId = pendingTargetChatId,
                    pendingCallId = pendingCallId,
                    pendingAutoAcceptCall = pendingAutoAcceptCall,
                    onConsumeDeepLink = {
                        pendingNavigateTab = null
                        pendingTargetChatId = null
                        pendingCallId = null
                        pendingAutoAcceptCall = false
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        extractNotificationDeepLink(intent)
    }

    private fun extractNotificationDeepLink(intent: Intent?) {
        val navTab = intent?.getStringExtra(GeajaoNotificationHelper.EXTRA_NAVIGATE_TAB)
        val chatId = intent?.getStringExtra(GeajaoNotificationHelper.EXTRA_TARGET_CHAT_ID)
        val callId = intent?.getStringExtra(GeajaoNotificationHelper.EXTRA_CALL_ID)
        val autoAccept = intent?.getBooleanExtra(GeajaoNotificationHelper.EXTRA_AUTO_ACCEPT_CALL, false) ?: false
        val notifTag = intent?.getStringExtra(GeajaoNotificationHelper.EXTRA_NOTIFICATION_TAG)
        val notifId = intent?.getIntExtra(GeajaoNotificationHelper.EXTRA_NOTIFICATION_ID, -1) ?: -1
        if (notifId > 0 && !notifTag.isNullOrBlank()) {
            androidx.core.app.NotificationManagerCompat.from(this).cancel(notifTag, notifId)
        }
        if (navTab == GeajaoNotificationHelper.TAB_TARGET_FRIENDS) {
            GeajaoNotificationHelper.cancelAllFriendNotifications(this)
        }
        if (!navTab.isNullOrBlank()) {
            pendingNavigateTab = navTab
            pendingTargetChatId = chatId
            pendingCallId = callId
            pendingAutoAcceptCall = autoAccept
        }
    }
}

@Composable
fun GeajaoRootContainer(
    pendingNavigateTab: String? = null,
    pendingTargetChatId: String? = null,
    pendingCallId: String? = null,
    pendingAutoAcceptCall: Boolean = false,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val rootAuthScope = rememberCoroutineScope()
    var showUserGuideOverlay by rememberSaveable {
        mutableStateOf(false)
    }
    var showStartupSplash by rememberSaveable {
        mutableStateOf(true)
    }
    var showEarthArrival by rememberSaveable {
        mutableStateOf(false)
    }
    var wasSignedOut by rememberSaveable {
        mutableStateOf(false)
    }
    // Render the lightweight splash immediately on Frame 1 so SurfaceSyncGroup commits in <30ms,
    // then initialize secondary stores and mount the Auth/Firestore shell behind it.
    var isContentMounted by remember { mutableStateOf(!showStartupSplash) }
    var currentUserId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos { }
        kotlinx.coroutines.delay(90L)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            WeatherPreferences.init(context)
            AudioPreferences.init(context)
            MukhoshLogoPreferences.init(context)
            CustomStickerStore.init(context)
            GeajaoNotificationHelper.ensureNotificationChannels(context)
        }
        currentUserId = Firebase.auth.currentUser?.uid
        isContentMounted = true
    }

    DisposableEffect(isContentMounted) {
        if (!isContentMounted) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUserId = auth.currentUser?.uid
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (showStartupSplash) Color.Black else MaterialTheme.colorScheme.background)
    ) {
        if (isContentMounted) {
            val uid = currentUserId
        if (uid == null) {
            LaunchedEffect(Unit) {
                wasSignedOut = true
            }
            GeajaoSignInScreen(
                onAuthSuccess = {
                    currentUserId = Firebase.auth.currentUser?.uid
                    if (currentUserId != null) {
                        wasSignedOut = false
                        showEarthArrival = true
                    }
                },
                onOpenUserGuide = {
                    showUserGuideOverlay = true
                },
                externalScope = rootAuthScope
            )
        } else {
            LaunchedEffect(uid) {
                if (wasSignedOut) {
                    wasSignedOut = false
                    showEarthArrival = true
                }
            }
            val dbId = context.getString(R.string.firestore_database_id)
            val firestore = remember(dbId) {
                FirebaseFirestore.getInstance(Firebase.app, dbId)
            }
            val repository = remember(firestore) {
                GeajaoRepository(db = firestore, auth = Firebase.auth)
            }
            val vm: GeajaoViewModel = viewModel(
                key = "geajao_vm_$uid",
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return GeajaoViewModel(repository = repository, currentUserId = uid) as T
                    }
                }
            )
            GeajaoAuthenticatedShell(
                viewModel = vm,
                onSignedOut = { currentUserId = null },
                authScope = rootAuthScope,
                pendingNavigateTab = pendingNavigateTab,
                pendingTargetChatId = pendingTargetChatId,
                pendingCallId = pendingCallId,
                pendingAutoAcceptCall = pendingAutoAcceptCall,
                onConsumeDeepLink = onConsumeDeepLink,
                onOpenUserGuide = { showUserGuideOverlay = true }
            )
        }
        }

        if (showUserGuideOverlay) {
            GeajaoUserGuideOverlay(
                onDismiss = {
                    FirstTimeUserGuidePreferences.markFirstTimeGuideCompleted(context)
                    showUserGuideOverlay = false
                }
            )
        }

        EarthArrivalOverlay(
            visible = showEarthArrival && !showStartupSplash && currentUserId != null,
            onFinished = { showEarthArrival = false }
        )

        GeajaoStartupSplashOverlay(
            visible = showStartupSplash,
            onFinished = { showStartupSplash = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeajaoAuthenticatedShell(
    viewModel: GeajaoViewModel,
    onSignedOut: () -> Unit,
    authScope: kotlinx.coroutines.CoroutineScope = rememberCoroutineScope(),
    pendingNavigateTab: String? = null,
    pendingTargetChatId: String? = null,
    pendingCallId: String? = null,
    pendingAutoAcceptCall: Boolean = false,
    onConsumeDeepLink: () -> Unit = {},
    onOpenUserGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = authScope
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val allCadetsState by viewModel.allCadets.collectAsStateWithLifecycle()
    val friendshipsState by viewModel.friendships.collectAsStateWithLifecycle()
    val feedPostsState by viewModel.feedPosts.collectAsStateWithLifecycle()
    val chatRoomsState by viewModel.chatRooms.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val activeChatRoomFallback by viewModel.activeChatRoomFallback.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val callSessionsState by viewModel.callSessions.collectAsStateWithLifecycle()
    val activeCallId by viewModel.activeCallId.collectAsStateWithLifecycle()
    val isStartingCall by viewModel.isStartingCall.collectAsStateWithLifecycle()
    val selectedFeedTab by viewModel.selectedFeedTab.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isModerator by viewModel.isModerator.collectAsStateWithLifecycle()
    val secretPanelMode by viewModel.secretPanelMode.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val nowEpochMs by viewModel.nowEpochMs.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isGeajaoAiOpen by viewModel.isGeajaoAiOpen.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val publicGifResults by viewModel.publicGifResults.collectAsStateWithLifecycle()
    val incomingPushNotifications by viewModel.incomingPushNotifications.collectAsStateWithLifecycle()
    val adminQueueNotifications by viewModel.adminQueueNotifications.collectAsStateWithLifecycle()
    val activeCommentPostId by viewModel.activeCommentPostId.collectAsStateWithLifecycle()
    val activePostComments by viewModel.activePostComments.collectAsStateWithLifecycle()
    val customStickers by viewModel.customStickers.collectAsStateWithLifecycle()
    val isGameModUnlocked by viewModel.isGameModUnlocked.collectAsStateWithLifecycle()
    val isGameModerator by viewModel.isGameModerator.collectAsStateWithLifecycle()
    val tournamentRegistrations by viewModel.tournamentRegistrations.collectAsStateWithLifecycle()
    val tournamentStandings by viewModel.tournamentStandings.collectAsStateWithLifecycle()
    val tournamentFixtures by viewModel.tournamentFixtures.collectAsStateWithLifecycle()
    val tournamentAwards by viewModel.tournamentAwards.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(GeajaoTab.FEED) }
    var showVerificationGateModal by rememberSaveable { mutableStateOf(false) }
    var showSecretPasscodeDialog by rememberSaveable { mutableStateOf(false) }
    var iconTapCount by remember { mutableIntStateOf(0) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission result handled; FCM token sync proceeds regardless
    }

    // Request POST_NOTIFICATIONS runtime permission on Android 13+ and sync FCM registration token
    LaunchedEffect(viewModel.currentUserId) {
        GeajaoNotificationHelper.ensureNotificationChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !GeajaoNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val fcmToken = GeajaoNotificationHelper.fetchCurrentFcmToken(context, viewModel.currentUserId)
        if (!fcmToken.isNullOrBlank()) {
            viewModel.syncFcmToken(fcmToken)
        }
    }

    // Keep admin topic subscription in sync for background FCM push alerts
    LaunchedEffect(isAdmin, isModerator, secretPanelMode) {
        GeajaoNotificationHelper.updateAdminTopicSubscription(
            isAdmin || isModerator || secretPanelMode != SecretPanelMode.LOCKED
        )
    }

    // Track delivered push event IDs in-memory so tab switches never re-post the same notification
    val handledPushIds = remember { mutableSetOf<String>() }

    // Clear tab-scoped notifications immediately when opening their destination tab
    LaunchedEffect(currentTab) {
        when (currentTab) {
            GeajaoTab.FRIENDS -> GeajaoNotificationHelper.cancelAllFriendNotifications(context)
            GeajaoTab.COMMAND -> GeajaoNotificationHelper.cancelAllAdminNotifications(context)
            GeajaoTab.CALLS -> GeajaoNotificationHelper.cancelAllCallNotifications(context)
            else -> Unit
        }
    }

    // Deliver real-time system notifications for messages, friend requests, admin alerts & incoming calls
    LaunchedEffect(incomingPushNotifications, activeChatId, currentTab) {
        val nowMs = System.currentTimeMillis()
        incomingPushNotifications.forEach { event ->
            if (event.id.isNotBlank() && !com.example.notifications.AlertStore.firstTime(context, event.id)) {
                return@forEach
            }
            val isViewingSameChat = currentTab == GeajaoTab.CHAT &&
                !isGeajaoAiOpen &&
                activeChatId != null &&
                activeChatId == event.targetId
            val isViewingFriends = currentTab == GeajaoTab.FRIENDS &&
                (event.type == "FRIEND_REQUEST" || event.type == "FRIEND_ACCEPTED")
            val isViewingCalls = currentTab == GeajaoTab.CALLS && event.type == "INCOMING_CALL"
            if (!isViewingSameChat && !isViewingFriends && !isViewingCalls) {
                when (event.type) {
                    "FRIEND_REQUEST", "FRIEND_ACCEPTED" -> {
                        GeajaoNotificationHelper.showFriendRequestNotification(
                            context = context,
                            requesterName = event.senderName,
                            friendshipId = event.targetId.ifBlank { event.id },
                            isAccepted = event.type == "FRIEND_ACCEPTED"
                        )
                    }
                    "INCOMING_CALL" -> {
                        val callId = event.targetId.ifBlank { event.id }
                        val createdMs = event.createdAt?.toDate()?.time ?: nowMs
                        val isFresh = (nowMs - createdMs) <= 5 * 60_000L
                        val isDeclined = GeajaoNotificationHelper.isCallDismissedOrDeclined(context, callId)
                        if (isFresh && !isDeclined) {
                            val isVideo = event.title.contains("Video", ignoreCase = true) ||
                                event.body.contains("VIDEO", ignoreCase = true)
                            GeajaoNotificationHelper.showIncomingCallNotification(
                                context = context,
                                callId = callId,
                                callerName = event.senderName,
                                callerBadge = event.senderBadge,
                                callType = if (isVideo) "VIDEO" else "VOICE"
                            )
                        } else {
                            GeajaoNotificationHelper.cancelIncomingCallNotification(context, callId)
                        }
                    }
                    else -> {
                        GeajaoNotificationHelper.showPrivateMessageNotification(
                            context = context,
                            senderName = event.senderName,
                            senderBadge = event.senderBadge,
                            messagePreview = event.body,
                            chatId = event.targetId,
                            notificationIdSeed = event.id.ifBlank { event.targetId }
                        )
                    }
                }
            }
            viewModel.markPushNotificationDelivered(event.id)
        }
    }

    LaunchedEffect(Unit) { com.example.notifications.GeajaoAlertService.start(context) }

    // Deliver real-time notifications for Admin/Mod verification & detail-change requests
    LaunchedEffect(adminQueueNotifications, currentTab) {
        adminQueueNotifications.forEach { event ->
            if (event.id.isNotBlank() && !com.example.notifications.AlertStore.firstTime(context, event.id)) {
                return@forEach
            }
            if (currentTab != GeajaoTab.COMMAND) {
                GeajaoNotificationHelper.showAdminRequestNotification(
                    context = context,
                    title = event.title,
                    body = event.body,
                    requestId = event.targetId.ifBlank { event.id }
                )
            }
            viewModel.markPushNotificationDelivered(event.id)
        }
    }

    // Trigger/cancel incoming call notifications live from fresh Firestore callSessions only
    LaunchedEffect(callSessionsState, activeCallId, currentTab) {
        val sessions = (callSessionsState as? UiState.Success)?.data ?: emptyList()
        val nowMs = System.currentTimeMillis()
        sessions.forEach { session ->
            val isIncomingToMe = session.calleeId == viewModel.currentUserId
            val isDeclined = GeajaoNotificationHelper.isCallDismissedOrDeclined(context, session.id)
            val isFreshRinging = session.status == "RINGING" && session.isActiveAndFresh(nowMs)
            when {
                isIncomingToMe && isFreshRinging && !isDeclined && currentTab != GeajaoTab.CALLS -> {
                    if (com.example.notifications.AlertStore.firstTime(context, "call_" + session.id)) GeajaoNotificationHelper.showIncomingCallNotification(
                        context = context,
                        callId = session.id,
                        callerName = session.callerName,
                        callerBadge = session.callerBadge,
                        callType = session.callType
                    )
                }
                session.isTerminal || session.status == "CONNECTED" || isDeclined || (!isFreshRinging && session.id != activeCallId) -> {
                    GeajaoNotificationHelper.cancelIncomingCallNotification(context, session.id)
                }
            }
        }
    }

    // Handle deep-link navigation when user taps a push notification in the status bar
    LaunchedEffect(pendingNavigateTab, pendingTargetChatId, pendingCallId, pendingAutoAcceptCall) {
        when (pendingNavigateTab) {
            GeajaoNotificationHelper.TAB_TARGET_CHAT -> {
                viewModel.setGeajaoAiOpen(false)
                currentTab = GeajaoTab.CHAT
                if (!pendingTargetChatId.isNullOrBlank()) {
                    viewModel.openChatRoom(pendingTargetChatId)
                }
                onConsumeDeepLink()
            }
            GeajaoNotificationHelper.TAB_TARGET_FRIENDS -> {
                GeajaoNotificationHelper.cancelAllFriendNotifications(context)
                currentTab = GeajaoTab.FRIENDS
                onConsumeDeepLink()
            }
            GeajaoNotificationHelper.TAB_TARGET_COMMAND -> {
                GeajaoNotificationHelper.cancelAllAdminNotifications(context)
                currentTab = GeajaoTab.COMMAND
                onConsumeDeepLink()
            }
            GeajaoNotificationHelper.TAB_TARGET_CALLS -> {
                viewModel.setGeajaoAiOpen(false)
                currentTab = GeajaoTab.CALLS
                GeajaoNotificationHelper.cancelAllCallNotifications(context)
                if (!pendingCallId.isNullOrBlank()) {
                    viewModel.selectCallSession(pendingCallId)
                    GeajaoNotificationHelper.cancelIncomingCallNotification(context, pendingCallId)
                    if (pendingAutoAcceptCall) {
                        val match = (callSessionsState as? UiState.Success)?.data?.firstOrNull { it.id == pendingCallId }
                        if (match != null && match.status == "RINGING" && match.isActiveAndFresh()) {
                            viewModel.updateCallState(match, newStatus = "CONNECTED")
                        }
                    }
                }
                onConsumeDeepLink()
            }
        }
    }

    val isSecretPanelUnlocked = secretPanelMode != SecretPanelMode.LOCKED

    LaunchedEffect(isSecretPanelUnlocked) {
        if (!isSecretPanelUnlocked && currentTab == GeajaoTab.COMMAND) {
            currentTab = GeajaoTab.FEED
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (showSecretPasscodeDialog) {
        SecretCommandPasscodeDialog(
            onDismiss = { showSecretPasscodeDialog = false },
            onSubmitPasscode = { passcode ->
                viewModel.unlockSecretPanelWithPasscode(passcode) {
                    showSecretPasscodeDialog = false
                    showVerificationGateModal = false
                    currentTab = GeajaoTab.COMMAND
                }
            }
        )
    }

    val currentProfile = (profileState as? UiState.Success)?.data

    // Fetch live regional weather based on saved district or device coordinates
    LaunchedEffect(
        currentProfile?.currentDistrict,
        currentProfile?.latitude,
        currentProfile?.longitude
    ) {
        val (region, lat, lon) = RegionalWeatherService.resolveCoordinatesForRegion(
            context = context,
            savedDistrictName = currentProfile?.currentDistrict.orEmpty(),
            savedLat = currentProfile?.latitude,
            savedLon = currentProfile?.longitude
        )
        RegionalWeatherService.fetchRegionalWeatherIfNeeded(
            context = context,
            regionName = region,
            latitude = lat,
            longitude = lon,
            forceRefresh = false
        )
    }

    val hasAdminAuthority = isAdmin || currentProfile?.hasAdminBadge == true || secretPanelMode == SecretPanelMode.ADMIN
    val hasModOrAdminAuthority = hasAdminAuthority || isModerator || currentProfile?.hasModeratorBadge == true || secretPanelMode == SecretPanelMode.MODERATOR
    val bestPlayerUids = remember(tournamentAwards) {
        tournamentAwards.mapNotNull { it.playerId.takeIf { id -> id.isNotBlank() } }.toSet()
    }
    val isCurrentUserBestPlayer = remember(bestPlayerUids, viewModel.currentUserId, tournamentAwards, currentProfile?.displayName) {
        bestPlayerUids.contains(viewModel.currentUserId) ||
            (!currentProfile?.displayName.isNullOrBlank() &&
                tournamentAwards.any { it.playerName.equals(currentProfile?.displayName, ignoreCase = true) })
    }
    val effectiveUserBadges = remember(currentProfile, hasAdminAuthority, isModerator, secretPanelMode, isCurrentUserBestPlayer) {
        buildList {
            if (hasAdminAuthority) add(GeajaoConstants.BADGE_ADMIN)
            if (isModerator ||
                currentProfile?.badges?.contains(GeajaoConstants.BADGE_MODERATOR) == true ||
                currentProfile?.primaryBadge == GeajaoConstants.BADGE_MODERATOR ||
                secretPanelMode == SecretPanelMode.MODERATOR
            ) {
                add(GeajaoConstants.BADGE_MODERATOR)
            }
            if (isCurrentUserBestPlayer) {
                add(GeajaoConstants.BADGE_BEST_PLAYER)
            }
            addAll(currentProfile?.allEffectiveBadges ?: listOf(GeajaoConstants.BADGE_CADET))
        }.distinct()
    }

    // Strict ID Card Verification Gate:
    // Without publishing an ID Card and being approved, the user MUST remain on the Verifying Page
    // (unless they explicitly unlocked the Moderator/Admin Panel via the 6-click passcode in this session).
    val hasPublishedIdCard = currentProfile != null && currentProfile.idCardImageBase64.isNotBlank()
    val isVerifiedWithIdCard = hasPublishedIdCard && currentProfile?.isApproved == true

    LaunchedEffect(isVerifiedWithIdCard, isSecretPanelUnlocked) {
        if (!isVerifiedWithIdCard && isSecretPanelUnlocked) {
            currentTab = GeajaoTab.COMMAND
        }
    }

    if ((!isVerifiedWithIdCard && !isSecretPanelUnlocked) || showVerificationGateModal) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showVerificationGateModal && (isVerifiedWithIdCard || isSecretPanelUnlocked)) {
                    BackHandler { showVerificationGateModal = false }
                }
                CadetIdVerificationGateScreen(
                    existingProfile = currentProfile,
                    selectedAppIconKey = appConfig.selectedIconKey,
                    customIconBase64 = appConfig.customIconBase64,
                    mukhoshLogoBase64 = appConfig.mukhoshLogoBase64,
                    onUploadMukhoshLogo = { encodedLogo ->
                        viewModel.uploadMukhoshLogo(encodedLogo)
                    },
                    onSubmitProfile = { name, number, batch, college, bio, idCardBase64, note, cadetStatus ->
                        viewModel.submitProfileAndIdCard(
                            displayName = name,
                            cadetNumber = number,
                            batchYear = batch,
                            cadetCollege = college,
                            bio = bio,
                            idCardImageBase64 = idCardBase64,
                            idCardNote = note,
                            cadetStatusBadge = cadetStatus
                        )
                        if (isVerifiedWithIdCard) {
                            showVerificationGateModal = false
                        }
                    },
                    onOpenSecretPasscodePrompt = {
                        showSecretPasscodeDialog = true
                    },
                    onSignOut = {
                        signOutCadet(
                            credentialManager = credentialManager,
                            onSignOutComplete = onSignedOut,
                            scope = scope
                        )
                    },
                    onOpenUserGuide = onOpenUserGuide
                )
            }
        }
        return
    }

    val pendingReviewCount = ((allCadetsState as? UiState.Success)?.data ?: emptyList())
        .count { it.verificationStatus == GeajaoConstants.STATUS_PENDING || it.hasPendingDetailChange }

    val incomingFriendRequestCount = ((friendshipsState as? UiState.Success)?.data ?: emptyList())
        .count { !it.isAccepted && it.receiverId == viewModel.currentUserId }

    val bottomBarTabs = remember {
        listOf(
            GeajaoTab.FEED,
            GeajaoTab.ETOURNAMENTS,
            GeajaoTab.POST,
            GeajaoTab.CHAT,
            GeajaoTab.FRIENDS
        )
    }

    val visibleTabs = remember(isVerifiedWithIdCard, isSecretPanelUnlocked) {
        if (!isVerifiedWithIdCard && isSecretPanelUnlocked) {
            listOf(GeajaoTab.COMMAND)
        } else {
            GeajaoTab.entries.filter { tab ->
                tab != GeajaoTab.COMMAND || isSecretPanelUnlocked
            }
        }
    }

    BackHandler(enabled = isVerifiedWithIdCard && currentTab != GeajaoTab.FEED) {
        currentTab = GeajaoTab.FEED
    }

    var showOverflowMenu by remember { mutableStateOf(false) }
    val isDarkModeGlobal by ThemePreferences.isDarkModeFlow.collectAsStateWithLifecycle()

    BackHandler(enabled = showOverflowMenu) {
        showOverflowMenu = false
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedScreen = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Clicking the App Icon 6 times opens the Auth Passcode Dialog
                            GeajaoAppIconEmblem(
                                iconKey = appConfig.selectedIconKey,
                                customIconBase64 = appConfig.customIconBase64,
                                size = 36.dp,
                                modifier = Modifier
                                    .clickable {
                                        iconTapCount += 1
                                        if (iconTapCount >= GeajaoConstants.ICON_SECRET_TAP_THRESHOLD) {
                                            iconTapCount = 0
                                            showSecretPasscodeDialog = true
                                        }
                                    }
                                    .testTag("top_bar_emblem_6_tap_trigger")
                            )
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "GEAJAO",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isExpandedScreen) {
                                        CadetRoleBadgePill(
                                            badge = currentProfile?.primaryBadge ?: GeajaoConstants.BADGE_CADET,
                                            additionalBadges = effectiveUserBadges
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                            IconButton(
                                onClick = {
                                    viewModel.setGeajaoAiOpen(false)
                                    currentTab = GeajaoTab.PROFILE
                                },
                                modifier = Modifier.testTag("top_bar_profile_button")
                            ) {
                                CadetAvatarCircle(
                                    displayName = currentProfile?.displayName?.ifBlank { "Cadet" } ?: "Cadet",
                                    badge = currentProfile?.primaryBadge ?: GeajaoConstants.BADGE_CADET,
                                    size = 32.dp,
                                    avatarBase64 = currentProfile?.avatarImageBase64.orEmpty()
                                )
                            }
                            IconButton(
                                onClick = { showOverflowMenu = !showOverflowMenu },
                                modifier = Modifier.testTag("top_bar_more_menu_button")
                            ) {
                                if (isSecretPanelUnlocked && pendingReviewCount > 0) {
                                    BadgedBox(badge = { Badge { Text("$pendingReviewCount") } }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                                    }
                                } else {
                                    Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                                }
                            }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!isExpandedScreen && isVerifiedWithIdCard) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        bottomBarTabs.forEach { tab ->
                            val isCenterPost = tab == GeajaoTab.POST
                            val badgeCount = if (tab == GeajaoTab.FRIENDS) incomingFriendRequestCount else 0
                            val shortLabel = when (tab) {
                                GeajaoTab.ETOURNAMENTS -> "Tourney"
                                GeajaoTab.POST -> "Post"
                                else -> tab.title
                            }
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = {
                                    StartupSoundEngine.playInteraction(InteractionSoundKind.TAB)
                                    viewModel.setGeajaoAiOpen(false)
                                    if (tab == GeajaoTab.FRIENDS) {
                                        GeajaoNotificationHelper.cancelAllFriendNotifications(context)
                                    }
                                    currentTab = tab
                                },
                                icon = {
                                    if (isCenterPost) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(geajaoPrimaryBlueGradient())
                                                .padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Create Post",
                                                tint = Color.White
                                            )
                                        }
                                    } else if (badgeCount > 0) {
                                        BadgedBox(
                                            badge = { Badge { Text("$badgeCount") } }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.title)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.title)
                                    }
                                },
                                label = {
                                    Text(
                                        text = shortLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedScreen) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        visibleTabs.forEach { tab ->
                            val tabLabel = if (tab == GeajaoTab.COMMAND) {
                                if (secretPanelMode == SecretPanelMode.MODERATOR) "Mod Panel" else "Admin Panel"
                            } else {
                                tab.title
                            }
                            val badgeCount = when (tab) {
                                GeajaoTab.COMMAND -> pendingReviewCount
                                GeajaoTab.FRIENDS -> incomingFriendRequestCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = {
                                    StartupSoundEngine.playInteraction(InteractionSoundKind.TAB)
                                    currentTab = tab
                                },
                                icon = {
                                    if (badgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text("$badgeCount") }
                                            }
                                        ) {
                                            Icon(tab.icon, contentDescription = tabLabel)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tabLabel)
                                    }
                                },
                                label = { Text(tabLabel) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (isGeajaoAiOpen && currentTab != GeajaoTab.CHAT) {
                        GeajaoAiBotScreen(
                            messages = aiMessages,
                            aiState = aiState,
                            onSendPrompt = { viewModel.sendMessageToGeajaoAi(it) },
                            onClearHistory = { viewModel.clearGeajaoAiHistory() },
                            onBack = { viewModel.setGeajaoAiOpen(false) },
                            showBackButton = true
                        )
                    } else {
                        when (currentTab) {
                            GeajaoTab.FEED -> DiscoveryFeedScreen(
                                currentUserId = viewModel.currentUserId,
                                currentProfile = currentProfile,
                                effectiveUserBadges = effectiveUserBadges,
                                bestPlayerUids = bestPlayerUids,
                                canModeratePosts = hasModOrAdminAuthority,
                                allCadetsState = allCadetsState,
                                friendshipsState = friendshipsState,
                                feedPostsState = feedPostsState,
                                activeCommentPostId = activeCommentPostId,
                                activePostComments = activePostComments,
                                selectedFeedTab = selectedFeedTab,
                                onSelectFeedTab = { viewModel.selectFeedTab(it) },
                                onOpenCreatePost = { currentTab = GeajaoTab.POST },
                                onToggleSalute = { post -> viewModel.toggleSalute(post) },
                                onDeletePost = { post -> viewModel.deleteFeedPost(post) },
                                onOpenComments = { postId -> viewModel.openCommentsForPost(postId) },
                                onAddComment = { post, text -> viewModel.addCommentToPost(post, text) },
                                onDeleteComment = { post, commentId -> viewModel.deleteCommentFromPost(post, commentId) },
                                onSharePostInternally = { post, clg, intake, status, note ->
                                    viewModel.sharePostInternally(post, clg, intake, status, note)
                                },
                                onRecordExternalShare = { post -> viewModel.recordEngagement(post, false) },
                                onAcceptFriendRequest = { friendship ->
                                    GeajaoNotificationHelper.cancelFriendNotification(context, friendship.id)
                                    viewModel.acceptFriendRequest(friendship)
                                },
                                onRemoveOrDeclineFriend = { friendship ->
                                    GeajaoNotificationHelper.cancelFriendNotification(context, friendship.id)
                                    viewModel.removeOrDeclineFriend(friendship)
                                },
                                onOpenFriendsPage = { currentTab = GeajaoTab.FRIENDS }
                            )

                            GeajaoTab.POST -> CreatePostScreen(
                                currentProfile = currentProfile,
                                effectiveUserBadges = effectiveUserBadges,
                                allCadets = (allCadetsState as? UiState.Success)?.data ?: emptyList(),
                                onPublishPost = { content, category, college, intake, status ->
                                    viewModel.publishFeedPost(
                                        content = content,
                                        mediaImageBase64 = "",
                                        category = category,
                                        targetCollege = college,
                                        targetIntake = intake,
                                        targetCadetStatus = status,
                                        onSuccess = { currentTab = GeajaoTab.FEED }
                                    )
                                },
                                onCancel = { currentTab = GeajaoTab.FEED }
                            )

                            GeajaoTab.ETOURNAMENTS -> ETournamentsScreen(
                                currentUserId = viewModel.currentUserId,
                                currentProfile = currentProfile,
                                allCadets = (allCadetsState as? UiState.Success)?.data ?: emptyList(),
                                isGameModUnlocked = isGameModUnlocked || isGameModerator || hasAdminAuthority,
                                registrations = tournamentRegistrations,
                                standings = tournamentStandings,
                                fixtures = tournamentFixtures,
                                awards = tournamentAwards,
                                onUnlockGameMod = { pin, onResult -> viewModel.unlockGameModWithPin(pin, onResult) },
                                onLockGameMod = { viewModel.lockGameModPanel() },
                                onRegisterPlayer = { gameId, name, ign, uid, clg, intake ->
                                    viewModel.registerForTournament(gameId, name, ign, uid, clg, intake)
                                },
                                onDeleteRegistration = { viewModel.deleteTournamentRegistration(it) },
                                onResignPlayer = { regId, gameId -> viewModel.resignFromTournament(regId, gameId) },
                                onUpsertStanding = { id, gameId, playerId, name, ign, clg, mp, w, l, d ->
                                    viewModel.upsertTournamentStanding(id, gameId, playerId, name, ign, clg, mp, w, l, d)
                                },
                                onDeleteStanding = { viewModel.deleteTournamentStanding(it) },
                                onUpsertFixture = { id, gameId, round, pA, cA, pB, cB, sA, sB, sched, st ->
                                    viewModel.upsertTournamentFixture(id, gameId, round, pA, cA, pB, cB, sA, sB, sched, st)
                                },
                                onDeleteFixture = { viewModel.deleteTournamentFixture(it) },
                                onUpsertAward = { scope, period, name, pid, clg, note ->
                                    viewModel.upsertTournamentAward(scope, period, name, pid, clg, note)
                                }
                            )

                            GeajaoTab.FRIENDS -> FriendsScreen(
                                currentUserId = viewModel.currentUserId,
                                allCadetsState = allCadetsState,
                                friendshipsState = friendshipsState,
                                onSendFriendRequest = { cadet -> viewModel.sendFriendRequest(cadet) },
                                onAcceptFriendRequest = { friendship ->
                                    GeajaoNotificationHelper.cancelFriendNotification(context, friendship.id)
                                    viewModel.acceptFriendRequest(friendship)
                                },
                                onRemoveOrDeclineFriend = { friendship ->
                                    GeajaoNotificationHelper.cancelFriendNotification(context, friendship.id)
                                    viewModel.removeOrDeclineFriend(friendship)
                                },
                                onStartChatWithCadet = { cadet ->
                                    viewModel.setGeajaoAiOpen(false)
                                    viewModel.startOrOpenDirectChat(cadet)
                                    currentTab = GeajaoTab.CHAT
                                },
                                onStartCallWithCadet = { cadet, callType ->
                                    viewModel.initiateVoiceOrVideoCall(cadet, callType)
                                    currentTab = GeajaoTab.CALLS
                                }
                            )

                            GeajaoTab.MAP -> DistrictMapScreen(
                                currentUserId = viewModel.currentUserId,
                                currentProfile = currentProfile,
                                allCadetsState = allCadetsState,
                                onUpdateMyLocation = { district, lat, lon, isShared ->
                                    viewModel.updateMyDistrictLocation(district, lat, lon, isShared)
                                },
                                onStartChatWithCadet = { cadet ->
                                    viewModel.setGeajaoAiOpen(false)
                                    viewModel.startOrOpenDirectChat(cadet)
                                    currentTab = GeajaoTab.CHAT
                                },
                                onSendFriendRequest = { cadet -> viewModel.sendFriendRequest(cadet) }
                            )

                            GeajaoTab.CHAT -> EncryptedChatScreen(
                                currentUserId = viewModel.currentUserId,
                                allCadetsState = allCadetsState,
                                friendshipsState = friendshipsState,
                                chatRoomsState = chatRoomsState,
                                activeChatId = activeChatId,
                                fallbackActiveRoom = activeChatRoomFallback,
                                activeMessagesState = activeMessagesState,
                                nowEpochMs = nowEpochMs,
                                isGeajaoAiOpen = isGeajaoAiOpen,
                                aiMessages = aiMessages,
                                aiState = aiState,
                                publicGifResultsState = publicGifResults,
                                customStickers = customStickers,
                                onAddCustomSticker = { emoji, title, subtitle, img ->
                                    viewModel.addCustomSticker(emoji, title, subtitle, img)
                                },
                                onStartCallWithCadet = { cadet, callType ->
                                    viewModel.initiateVoiceOrVideoCall(cadet, callType)
                                    currentTab = GeajaoTab.CALLS
                                },
                                onToggleGeajaoAi = { viewModel.setGeajaoAiOpen(it) },
                                onSendAiPrompt = { viewModel.sendMessageToGeajaoAi(it) },
                                onClearAiHistory = { viewModel.clearGeajaoAiHistory() },
                                onSearchPublicGifs = { viewModel.searchPublicGifs(it) },
                                onSelectChatRoom = { viewModel.openChatRoom(it) },
                                onStartChatWithCadet = { cadet, ttl ->
                                    viewModel.setGeajaoAiOpen(false)
                                    viewModel.startOrOpenDirectChat(cadet, ttl)
                                },
                                onSendFriendRequest = { cadet -> viewModel.sendFriendRequest(cadet) },
                                onAcceptFriendRequest = { friendship ->
                                    GeajaoNotificationHelper.cancelFriendNotification(context, friendship.id)
                                    viewModel.acceptFriendRequest(friendship)
                                },
                                onRemoveOrDeclineFriend = { friendship ->
                                    GeajaoNotificationHelper.cancelFriendNotification(context, friendship.id)
                                    viewModel.removeOrDeclineFriend(friendship)
                                },
                                onSetDisappearingTimer = { chatId, ttl -> viewModel.setDisappearingTimer(chatId, ttl) },
                                onSendEncryptedMessage = { room, text, mediaType, mediaBase64 ->
                                    viewModel.sendEncryptedChatMessage(room, text, mediaType, mediaBase64)
                                },
                                onDeleteMessage = { chatId, msgId -> viewModel.deleteEncryptedMessage(chatId, msgId) }
                            )

                            GeajaoTab.CALLS -> CallCommsScreen(
                                currentUserId = viewModel.currentUserId,
                                allCadetsState = allCadetsState,
                                callSessionsState = callSessionsState,
                                activeCallId = activeCallId,
                                isStartingCall = isStartingCall,
                                onInitiateCall = { cadet, callType ->
                                    viewModel.initiateVoiceOrVideoCall(cadet, callType)
                                },
                                onSelectCallSession = { viewModel.selectCallSession(it) },
                                onUpdateCallState = { call, status, callerMuted, calleeMuted, videoEnabled ->
                                    viewModel.updateCallState(
                                        callSession = call,
                                        newStatus = status,
                                        isCallerMuted = callerMuted,
                                        isCalleeMuted = calleeMuted,
                                        isVideoEnabled = videoEnabled
                                    )
                                }
                            )

                            GeajaoTab.ANALYTICS -> AnalyticsScreen(
                                currentUserId = viewModel.currentUserId,
                                allCadetsState = allCadetsState,
                                feedPostsState = feedPostsState
                            )

                            GeajaoTab.COMMAND -> CommandCenterScreen(
                                allCadetsState = allCadetsState,
                                feedPosts = (feedPostsState as? UiState.Success)?.data ?: emptyList(),
                                secretPanelMode = secretPanelMode,
                                hasAdminAuthority = hasAdminAuthority,
                                hasModOrAdminAuthority = hasModOrAdminAuthority,
                                selectedAppIconKey = appConfig.selectedIconKey,
                                customIconBase64 = appConfig.customIconBase64,
                                mukhoshLogoBase64 = appConfig.mukhoshLogoBase64,
                                onReviewCadetAndAssignBadges = { targetUid, approve, primaryBadge, badges, note, forceAdmin ->
                                    viewModel.reviewCadetAndAssignBadges(
                                        targetUserId = targetUid,
                                        approve = approve,
                                        primaryBadge = primaryBadge,
                                        badges = badges,
                                        reviewerNote = note,
                                        forceAdminAuthority = forceAdmin
                                    )
                                },
                                onReviewProfileChange = { targetUid, approve, note ->
                                    viewModel.reviewPendingProfileChange(
                                        targetUserId = targetUid,
                                        approve = approve,
                                        reviewerNote = note
                                    )
                                },
                                onDeletePost = { post -> viewModel.deleteFeedPost(post) },
                                onSelectAppIcon = { iconKey ->
                                    viewModel.selectAppIconAsAdmin(iconKey) { updatedKey ->
                                        AppIconManager.applyDeviceLauncherIconAlias(context, updatedKey)
                                    }
                                },
                                onUploadCustomGalleryAppIcon = { encodedBase64 ->
                                    viewModel.uploadCustomGalleryAppIconAsAdmin(encodedBase64)
                                },
                                onUploadMukhoshLogo = { encodedLogo ->
                                    viewModel.uploadMukhoshLogo(encodedLogo)
                                },
                                onLockSecretCommandTab = {
                                    viewModel.lockSecretCommandTab()
                                    currentTab = GeajaoTab.FEED
                                }
                            )

                        GeajaoTab.PROFILE -> ProfileScreen(
                            profile = currentProfile,
                            effectiveUserBadges = effectiveUserBadges,
                            mukhoshLogoBase64 = appConfig.mukhoshLogoBase64,
                            onUploadMukhoshLogo = { encodedLogo ->
                                viewModel.uploadMukhoshLogo(encodedLogo)
                            },
                            onOpenDistrictMap = {
                                currentTab = GeajaoTab.MAP
                            },
                            onSaveProfile = { name, number, batch, college, bio, idCardBase64, note, cadetStatus ->
                                viewModel.submitProfileAndIdCard(
                                    displayName = name,
                                    cadetNumber = number,
                                    batchYear = batch,
                                    cadetCollege = college,
                                    bio = bio,
                                    idCardImageBase64 = idCardBase64,
                                    idCardNote = note,
                                    cadetStatusBadge = cadetStatus
                                )
                            },
                            onUploadAvatar = { base64 ->
                                viewModel.uploadProfileAvatar(base64)
                            },
                            onSignOut = {
                                signOutCadet(
                                    credentialManager = credentialManager,
                                    onSignOutComplete = onSignedOut,
                                    scope = scope
                                )
                            },
                            onOpenUserGuide = onOpenUserGuide
                        )
                        }
                    }

                    run {
                        OriginAwareMenuOverlay(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            if (isVerifiedWithIdCard) {
                                val campusContext = androidx.compose.ui.platform.LocalContext.current
                                DropdownMenuItem(
                                    text = { Text("District Map", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.setGeajaoAiOpen(false)
                                        currentTab = GeajaoTab.MAP
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Video & Voice Calls", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.Videocam, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.setGeajaoAiOpen(false)
                                        currentTab = GeajaoTab.CALLS
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Campus", maxLines = 1) },
                                    leadingIcon = { Text("🏫") },
                                    onClick = {
                                        showOverflowMenu = false
                                        campusContext.startActivity(
                                            android.content.Intent(campusContext, CampusActivity::class.java)
                                        )
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Profile & Settings", maxLines = 1) },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    currentTab = GeajaoTab.PROFILE
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Geajao.AI Assistant", maxLines = 1) },
                                leadingIcon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.setGeajaoAiOpen(true)
                                    if (isVerifiedWithIdCard) currentTab = GeajaoTab.CHAT
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isDarkModeGlobal) "Switch to Light Mode" else "Switch to Dark Mode",
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isDarkModeGlobal) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    ThemePreferences.toggleDarkMode(context)
                                    StartupSoundEngine.playInteraction(InteractionSoundKind.TOGGLE_ON)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Audio & Sound Settings", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    StartupSoundEngine.playInteraction(InteractionSoundKind.CLICK)
                                    currentTab = GeajaoTab.PROFILE
                                }
                            )
                            if (isSecretPanelUnlocked) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (pendingReviewCount > 0) "Admin / Mod Panel ($pendingReviewCount)" else "Admin / Mod Panel",
                                            maxLines = 1
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        currentTab = GeajaoTab.COMMAND
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("User Guide & Contact", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenUserGuide()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretCommandPasscodeDialog(
    onDismiss: () -> Unit,
    onSubmitPasscode: (String) -> Unit
) {
    var passcodeInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.AdminPanelSettings,
                contentDescription = "Auth Passcode",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Auth Passcode",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter your Moderator or Admin Auth Passcode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passcodeInput,
                    onValueChange = { passcodeInput = it },
                    label = { Text("Auth Passcode") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("secret_command_passcode_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitPasscode(passcodeInput) },
                enabled = passcodeInput.isNotBlank(),
                modifier = Modifier.testTag("unlock_secret_command_confirm_button")
            ) {
                Text("Unlock Panel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
