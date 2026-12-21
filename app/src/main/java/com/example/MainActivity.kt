package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.InterestStatus
import com.example.data.SangamRepository
import com.example.data.UiState
import com.example.data.buildChatId
import com.example.data.signOut
import com.example.ui.SangamViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.MyProfileScreen
import com.example.ui.screens.ProfileDetailScreen
import com.example.ui.screens.ProfileEditorScreen
import com.example.ui.theme.SangamTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SangamTheme {
                AppContent()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    MATCHES("Matches", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_matches"),
    CHATS("Chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class EditProfile(val isOnboarding: Boolean) : OverlayRoute
    data class ProfileDetail(val targetUid: String) : OverlayRoute
    data class Chat(val chatId: String) : OverlayRoute
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            SangamAppShell(
                currentUserId = user.uid,
                currentUserEmail = user.email.orEmpty(),
                defaultDisplayName = user.displayName.orEmpty()
            )
        }
    }
}

@Composable
private fun SangamAppShell(
    currentUserId: String,
    currentUserEmail: String,
    defaultDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SangamViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SangamViewModel(
                    repository = SangamRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val allProfilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val filteredProfilesState by viewModel.filteredProfilesState.collectAsStateWithLifecycle()
    val interestsState by viewModel.interestsState.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.DISCOVER) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var dismissedInitialOnboarding by remember { mutableStateOf(false) }

    val myProfile = (myProfileState as? UiState.Success)?.data
    val allProfiles = (allProfilesState as? UiState.Success)?.data.orEmpty()
    val interests = (interestsState as? UiState.Success)?.data.orEmpty()
    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val shortlistedUids = (accountState as? UiState.Success)?.data?.shortlistedUids.orEmpty()

    val pendingReceivedCount = interests.count {
        it.toUid == currentUserId && it.parsedStatus == InterestStatus.PENDING
    }

    // Guide brand-new users directly into profile creation once their profile query resolves empty
    val showOnboarding = myProfileState is UiState.Success &&
        myProfile == null &&
        !dismissedInitialOnboarding &&
        overlay == OverlayRoute.None

    val openChatById: (String) -> Unit = { chatId ->
        viewModel.openChat(chatId)
        overlay = OverlayRoute.Chat(chatId)
    }

    val openChatForUser: (String) -> Unit = { partnerUid ->
        val expectedId = buildChatId(currentUserId, partnerUid)
        val existingChat = chats.firstOrNull { it.id == expectedId }
        if (existingChat != null) {
            openChatById(existingChat.id)
        } else {
            currentTab = MainTab.CHATS
            overlay = OverlayRoute.None
        }
    }

    // Sync active chat ID with ViewModel
    LaunchedEffect(overlay) {
        val route = overlay
        if (route is OverlayRoute.Chat) {
            viewModel.openChat(route.chatId)
        } else {
            viewModel.openChat(null)
        }
    }

    when {
        myProfileState is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        showOnboarding -> {
            ProfileEditorScreen(
                initialProfile = null,
                defaultDisplayName = defaultDisplayName,
                isExisting = false,
                isSaving = isSaving,
                onSave = { profile ->
                    viewModel.saveProfile(profile, isExisting = false) {
                        dismissedInitialOnboarding = true
                        currentTab = MainTab.DISCOVER
                    }
                },
                onCancel = { dismissedInitialOnboarding = true }
            )
        }
        overlay is OverlayRoute.EditProfile -> {
            val isOnboarding = (overlay as OverlayRoute.EditProfile).isOnboarding
            ProfileEditorScreen(
                initialProfile = myProfile,
                defaultDisplayName = defaultDisplayName,
                isExisting = myProfile != null && !isOnboarding,
                isSaving = isSaving,
                onSave = { profile ->
                    viewModel.saveProfile(profile, isExisting = myProfile != null) {
                        dismissedInitialOnboarding = true
                        overlay = OverlayRoute.None
                    }
                },
                onCancel = { overlay = OverlayRoute.None }
            )
        }
        overlay is OverlayRoute.ProfileDetail -> {
            val targetUid = (overlay as OverlayRoute.ProfileDetail).targetUid
            val target = allProfiles.firstOrNull { it.userId == targetUid }
            if (target == null) {
                overlay = OverlayRoute.None
            } else {
                val sent = interests.firstOrNull { it.fromUid == currentUserId && it.toUid == targetUid }
                val received = interests.firstOrNull { it.fromUid == targetUid && it.toUid == currentUserId }
                ProfileDetailScreen(
                    myUid = currentUserId,
                    myProfile = myProfile,
                    profile = target,
                    sentInterest = sent,
                    receivedInterest = received,
                    isShortlisted = shortlistedUids.contains(targetUid),
                    onBack = { overlay = OverlayRoute.None },
                    onSendInterest = { note -> viewModel.sendInterest(target, note) },
                    onAcceptInterest = { req ->
                        viewModel.respondToInterest(req, accept = true) { chatId ->
                            openChatById(chatId)
                        }
                    },
                    onDeclineInterest = { req ->
                        viewModel.respondToInterest(req, accept = false)
                    },
                    onWithdrawInterest = { id -> viewModel.withdrawInterest(id) },
                    onToggleShortlist = { viewModel.toggleShortlist(targetUid) },
                    onOpenChat = { openChatForUser(targetUid) }
                )
            }
        }
        overlay is OverlayRoute.Chat -> {
            val chatId = (overlay as OverlayRoute.Chat).chatId
            val chatThread = chats.firstOrNull { it.id == chatId }
            if (chatThread == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val partnerUid = chatThread.partnerUid(currentUserId)
                val partnerProfile = allProfiles.firstOrNull { it.userId == partnerUid }
                ChatScreen(
                    myUid = currentUserId,
                    chat = chatThread,
                    partnerProfile = partnerProfile,
                    messagesState = activeMessagesState,
                    onBack = { overlay = OverlayRoute.None },
                    onOpenPartnerProfile = {
                        if (partnerProfile != null) {
                            overlay = OverlayRoute.ProfileDetail(partnerUid)
                        }
                    },
                    onSendMessage = { text -> viewModel.sendMessage(chatThread, text) }
                )
            }
        }
        else -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.statusBars,
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag(tab.tag),
                                        icon = {
                                            if (tab == MainTab.MATCHES && pendingReceivedCount > 0) {
                                                BadgedBox(badge = {
                                                    Badge { Text("$pendingReceivedCount") }
                                                }) {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        },
                                        label = { Text(tab.label) }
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
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag(tab.tag),
                                        icon = {
                                            if (tab == MainTab.MATCHES && pendingReceivedCount > 0) {
                                                BadgedBox(badge = {
                                                    Badge { Text("$pendingReceivedCount") }
                                                }) {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        when (currentTab) {
                            MainTab.DISCOVER -> DiscoverScreen(
                                myUid = currentUserId,
                                myProfile = myProfile,
                                profilesState = filteredProfilesState,
                                interests = interests,
                                shortlistedUids = shortlistedUids,
                                filter = filter,
                                onSearchChange = viewModel::updateSearchQuery,
                                onApplyFilter = viewModel::updateFilter,
                                onResetFilters = viewModel::resetFilters,
                                onProfileClick = { overlay = OverlayRoute.ProfileDetail(it.userId) },
                                onSendInterest = { viewModel.sendInterest(it) },
                                onToggleShortlist = viewModel::toggleShortlist,
                                onOpenChatForUser = openChatForUser,
                                onCreateProfileClick = {
                                    overlay = OverlayRoute.EditProfile(isOnboarding = myProfile == null)
                                }
                            )
                            MainTab.MATCHES -> MatchesScreen(
                                myUid = currentUserId,
                                profiles = allProfiles,
                                interestsState = interestsState,
                                shortlistedUids = shortlistedUids,
                                onAcceptInterest = { req ->
                                    viewModel.respondToInterest(req, accept = true) { chatId ->
                                        openChatById(chatId)
                                    }
                                },
                                onDeclineInterest = { req ->
                                    viewModel.respondToInterest(req, accept = false)
                                },
                                onWithdrawInterest = viewModel::withdrawInterest,
                                onOpenProfile = { uid -> overlay = OverlayRoute.ProfileDetail(uid) },
                                onOpenChatForUser = openChatForUser,
                                onToggleShortlist = viewModel::toggleShortlist,
                                onExploreClick = { currentTab = MainTab.DISCOVER }
                            )
                            MainTab.CHATS -> ChatsListScreen(
                                myUid = currentUserId,
                                profiles = allProfiles,
                                chatsState = chatsState,
                                onOpenChat = { chat -> openChatById(chat.id) },
                                onExploreClick = { currentTab = MainTab.DISCOVER }
                            )
                            MainTab.PROFILE -> MyProfileScreen(
                                email = currentUserEmail,
                                myProfile = myProfile,
                                onEditProfile = {
                                    overlay = OverlayRoute.EditProfile(isOnboarding = myProfile == null)
                                },
                                onToggleVisibility = viewModel::toggleVisibility,
                                onDeleteProfile = {
                                    viewModel.deleteProfile {
                                        dismissedInitialOnboarding = true
                                    }
                                },
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
