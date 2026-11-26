package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalPreferencesAndDownloads
import com.example.data.model.UiState
import com.example.data.model.Video
import com.example.data.repository.UtvRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.UtvBrandLogo
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.CreateAndLiveScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.UtvCrimson
import com.example.ui.theme.UtvTheme
import com.example.viewmodel.UtvViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val localPrefs = remember(context) { LocalPreferencesAndDownloads(context.applicationContext) }
            val darkMode by localPrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = true)

            UtvTheme(darkTheme = darkMode) {
                AppContent(localPrefs = localPrefs)
            }
        }
    }
}

private data class NavTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val utvTabs = listOf(
    NavTab(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(R.string.nav_shorts, Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircleOutline, "nav_shorts"),
    NavTab(R.string.nav_create, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_create"),
    NavTab(R.string.nav_subscriptions, Icons.Rounded.Subscriptions, Icons.Outlined.Subscriptions, "nav_channels"),
    NavTab(R.string.nav_library, Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_library")
)

@Composable
private fun AppContent(localPrefs: LocalPreferencesAndDownloads) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            UtvAuthenticatedShell(
                user = user,
                localPrefs = localPrefs
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UtvAuthenticatedShell(
    user: FirebaseUser,
    localPrefs: LocalPreferencesAndDownloads
) {
    val uid = user.uid
    val email = user.email ?: "user@utv.app"
    val displayName = user.displayName ?: email.substringBefore("@")

    val viewModel: UtvViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                UtvViewModel(
                    repository = UtvRepository(db),
                    localPrefs = localPrefs,
                    currentUserId = uid,
                    currentUserEmail = email,
                    currentUserName = displayName,
                    firebaseUser = user
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val publicConfig by viewModel.publicConfig.collectAsStateWithLifecycle()
    val myChannel by viewModel.myChannel.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val videosState by viewModel.publicVideosState.collectAsStateWithLifecycle()
    val filteredVideos by viewModel.filteredVideos.collectAsStateWithLifecycle()
    val shortsVideos by viewModel.shortsVideos.collectAsStateWithLifecycle()
    val myVideos by viewModel.myVideos.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val offlineDownloads by viewModel.offlineDownloads.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val watchLater by viewModel.watchLater.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val myQuotaRequests by viewModel.myQuotaRequests.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeComments.collectAsStateWithLifecycle()

    // Admin states
    val adminSecurity by viewModel.adminSecurity.collectAsStateWithLifecycle()
    val adminUnlocked by viewModel.adminConsoleUnlocked.collectAsStateWithLifecycle()
    val adminVideos by viewModel.adminAllVideos.collectAsStateWithLifecycle()
    val adminQuotaRequests by viewModel.adminAllQuotaRequests.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminAllUsers.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminAllActivityLogs.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activePlayerVideo by remember { mutableStateOf<Video?>(null) }
    var showAdminScreen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Full-screen Admin Console Overlay
    if (showAdminScreen && viewModel.isAdmin) {
        AdminDashboardScreen(
            adminEmail = email,
            adminSecurity = adminSecurity,
            unlocked = adminUnlocked,
            publicConfig = publicConfig,
            websiteHtml = viewModel.buildSeoWebsiteHtml(publicConfig),
            videosState = adminVideos,
            channels = allChannels,
            users = adminUsers,
            quotaRequests = adminQuotaRequests,
            activityLogs = adminLogs,
            onBack = { showAdminScreen = false },
            onSetupOrUnlockAdmin = { em, mob, pin ->
                if (adminSecurity == null) viewModel.setupAndUnlockAdmin(em, mob, pin)
                else viewModel.unlockAdminWithPin(em, mob, pin)
            },
            onSetVideoStatus = viewModel::adminSetVideoStatus,
            onDeleteVideo = viewModel::adminDeleteVideo,
            onSetChannelVerified = viewModel::adminSetChannelVerified,
            onSetChannelBlocked = viewModel::adminSetChannelBlocked,
            onSetChannelQuota = viewModel::adminSetChannelQuota,
            onResolveQuotaRequest = viewModel::adminResolveQuotaRequest,
            onSavePublicConfig = viewModel::adminSavePublicConfig,
            onSeedSamples = viewModel::adminSeedSamples
        )
        return
    }

    // Full-screen Video Player Overlay
    val currentVideo = activePlayerVideo
    if (currentVideo != null) {
        val allPublic = (videosState as? UiState.Success)?.data ?: emptyList()
        val liveUpdatedVideo = allPublic.firstOrNull { it.id == currentVideo.id }
            ?: myVideos.firstOrNull { it.id == currentVideo.id }
            ?: currentVideo
        val videoChannel = allChannels.firstOrNull { it.id == liveUpdatedVideo.channelId }
        val isLiked = likedVideos.any { it.targetId == liveUpdatedVideo.id }
        val isSubbed = subscriptions.any { it.targetId == liveUpdatedVideo.channelId }
        val isSaved = watchLater.any { it.targetId == liveUpdatedVideo.id }
        val offlineItem = offlineDownloads.firstOrNull { it.videoId == liveUpdatedVideo.id }

        VideoPlayerScreen(
            video = liveUpdatedVideo,
            channel = videoChannel,
            comments = activeComments,
            isLiked = isLiked,
            isSubscribed = isSubbed,
            isSavedWatchLater = isSaved,
            offlineItem = offlineItem,
            downloadPercent = downloadProgress[liveUpdatedVideo.id],
            isOwner = liveUpdatedVideo.authorId == uid,
            onBack = {
                viewModel.closeVideo()
                activePlayerVideo = null
            },
            onToggleLike = { viewModel.toggleLike(liveUpdatedVideo) },
            onToggleSubscribe = {
                viewModel.toggleSubscribe(liveUpdatedVideo.channelId, liveUpdatedVideo.channelName)
            },
            onToggleWatchLater = { viewModel.toggleWatchLater(liveUpdatedVideo) },
            onDownloadOffline = { viewModel.downloadOffline(liveUpdatedVideo) },
            onDeleteOffline = { viewModel.deleteOfflineDownload(liveUpdatedVideo.id) },
            onPostComment = { text, isLiveChat ->
                viewModel.postComment(liveUpdatedVideo.id, text, isLiveChat)
            },
            onEndLiveStream = {
                viewModel.endLiveStream(liveUpdatedVideo.id)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (selectedTab != 1) {
                    TopAppBar(
                        title = { UtvBrandLogo() },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleDarkMode(!darkMode) },
                                modifier = Modifier.testTag("topbar_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "ডার্ক/লাইট মোড"
                                )
                            }
                            if (viewModel.isAdmin) {
                                IconButton(
                                    onClick = { showAdminScreen = true },
                                    modifier = Modifier.testTag("topbar_admin_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "এডমিন প্যানেল",
                                        tint = UtvCrimson
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        utvTabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        utvTabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            videosState = videosState,
                            filteredVideos = filteredVideos,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            publicConfig = publicConfig,
                            offlineDownloads = offlineDownloads,
                            isAdmin = viewModel.isAdmin,
                            onSelectCategory = viewModel::selectCategory,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onOpenVideo = { video ->
                                viewModel.openVideo(video)
                                activePlayerVideo = video
                            },
                            onNavigateToCreate = { selectedTab = 2 },
                            onSeedSamples = viewModel::adminSeedSamples
                        )

                        1 -> ShortsScreen(
                            shorts = shortsVideos,
                            likedVideos = likedVideos,
                            subscriptions = subscriptions,
                            offlineDownloads = offlineDownloads,
                            onToggleLike = viewModel::toggleLike,
                            onToggleSubscribe = viewModel::toggleSubscribe,
                            onDownloadOffline = viewModel::downloadOffline,
                            onOpenFullPlayer = { video ->
                                viewModel.openVideo(video)
                                activePlayerVideo = video
                            }
                        )

                        2 -> CreateAndLiveScreen(
                            myChannel = myChannel,
                            userEmail = email,
                            publicConfig = publicConfig,
                            myQuotaRequests = myQuotaRequests,
                            isAdmin = viewModel.isAdmin,
                            onNavigateToChannelSetup = { selectedTab = 3 },
                            onUploadOrGoLive = { title, desc, cat, url, thumb, palette, duration, isShort, isLive ->
                                viewModel.uploadVideoOrStartLive(
                                    title = title,
                                    description = desc,
                                    category = cat,
                                    videoUrl = url,
                                    thumbnailUrl = thumb,
                                    thumbnailPalette = palette,
                                    durationLabel = duration,
                                    isShort = isShort,
                                    isLive = isLive,
                                    onUploaded = {
                                        selectedTab = if (isLive) 0 else 3
                                    }
                                )
                            },
                            onSubmitQuotaRequest = { phone, count, reason ->
                                viewModel.submitQuotaRequest(phone, count, reason) {}
                            }
                        )

                        3 -> ChannelsScreen(
                            myChannel = myChannel,
                            myVideos = myVideos,
                            allChannels = allChannels,
                            subscriptions = subscriptions,
                            offlineDownloads = offlineDownloads,
                            userEmail = email,
                            onCreateChannel = { n, h, d, c, b ->
                                viewModel.createChannel(n, h, d, c, b)
                            },
                            onUpdateChannel = { n, h, d, c, b ->
                                viewModel.updateChannel(n, h, d, c, b)
                            },
                            onOpenVideo = { video ->
                                viewModel.openVideo(video)
                                activePlayerVideo = video
                            },
                            onToggleSubscribe = viewModel::toggleSubscribe
                        )

                        4 -> LibraryScreen(
                            userEmail = email,
                            userName = displayName,
                            isAdmin = viewModel.isAdmin,
                            darkMode = darkMode,
                            offlineDownloads = offlineDownloads,
                            watchHistory = watchHistory,
                            watchLater = watchLater,
                            allVideos = (videosState as? UiState.Success)?.data ?: emptyList(),
                            publicConfig = publicConfig,
                            websiteHtml = viewModel.buildSeoWebsiteHtml(publicConfig),
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onPlayOfflineItem = { off ->
                                val offlineVideo = Video(
                                    id = off.videoId,
                                    channelName = off.channelName,
                                    title = off.title,
                                    category = off.category,
                                    durationLabel = off.durationLabel,
                                    videoUrl = ""
                                )
                                activePlayerVideo = offlineVideo
                            },
                            onDeleteOfflineItem = viewModel::deleteOfflineDownload,
                            onOpenVideoById = { vidId ->
                                val found = ((videosState as? UiState.Success)?.data ?: emptyList())
                                    .firstOrNull { it.id == vidId }
                                if (found != null) {
                                    viewModel.openVideo(found)
                                    activePlayerVideo = found
                                }
                            },
                            onOpenAdminPanel = { showAdminScreen = true },
                            onSignOut = { signOut(credentialManager, scope) }
                        )
                    }
                }
            }
        }
    }
}
