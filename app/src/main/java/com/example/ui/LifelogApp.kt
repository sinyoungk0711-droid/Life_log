package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.DisplayModePreferences
import com.example.core.DisplayViewMode
import com.example.data.local.LifelogDatabase
import com.example.data.local.LocalLifelogRepository
import com.example.data.model.UiState
import com.example.data.repository.AiBlogAgentRepository
import com.example.data.repository.BlogRepository
import com.example.data.repository.LifelogStore
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AgentChatScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.PcWorkspaceScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.PostEditorScreen
import com.example.ui.screens.ReportsProfileScreen
import com.example.ui.screens.UserGuideScreen
import com.example.ui.viewmodel.AgentViewModel
import com.example.ui.viewmodel.BlogViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

const val ROUTE_FEED = "feed"
const val ROUTE_AGENT = "agent"
const val ROUTE_REPORTS = "reports"
const val ROUTE_EDITOR = "editor"
const val ROUTE_DETAIL = "detail"
const val ROUTE_GUIDE = "guide"
const val ROUTE_ADMIN = "admin"

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    FEED(ROUTE_FEED, "매거진", Icons.Filled.Book, Icons.Outlined.Book, "nav_feed"),
    AGENT(ROUTE_AGENT, "AI 비서", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_agent"),
    REPORTS(ROUTE_REPORTS, "리포트", Icons.Filled.Insights, Icons.Outlined.Insights, "nav_reports")
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var showOptionalSignIn by rememberSaveable { mutableStateOf(false) }

    val user = currentUser
    if (user == null && showOptionalSignIn) {
        BackHandler { showOptionalSignIn = false }
        AuthScreen(
            onAuthSuccess = { showOptionalSignIn = false },
            onContinueWithoutLogin = { showOptionalSignIn = false }
        )
    } else {
        val isCloudSignedIn = user != null
        val currentUserId = user?.uid ?: LocalLifelogRepository.LOCAL_GUEST_USER_ID
        val displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: "라이프로그 작가"
        val email = user?.email
        val emailVerified = user?.isEmailVerified ?: false

        key(currentUserId) {
            LifelogMainShell(
                currentUserId = currentUserId,
                displayName = displayName,
                email = email,
                emailVerified = emailVerified,
                isCloudSignedIn = isCloudSignedIn,
                onOpenSignIn = { showOptionalSignIn = true }
            )
        }
    }
}

@Composable
private fun LifelogMainShell(
    currentUserId: String,
    displayName: String,
    email: String?,
    emailVerified: Boolean,
    isCloudSignedIn: Boolean,
    onOpenSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val displayModePrefs = remember(context) { DisplayModePreferences(context) }
    val displayMode by displayModePrefs.displayModeFlow
        .collectAsStateWithLifecycle(initialValue = DisplayViewMode.AUTO)
    val snackbarHostState = remember { SnackbarHostState() }

    val blogViewModel: BlogViewModel = viewModel(
        key = "blog_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val store: LifelogStore = if (isCloudSignedIn) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    BlogRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    LocalLifelogRepository(LifelogDatabase.getInstance(app).lifelogDao())
                }
                BlogViewModel(
                    blogRepository = store,
                    aiRepository = AiBlogAgentRepository(),
                    currentUserId = currentUserId,
                    displayName = displayName,
                    email = email,
                    emailVerified = emailVerified
                )
            }
        }
    )

    val agentViewModel: AgentViewModel = viewModel(
        key = "agent_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val store: LifelogStore = if (isCloudSignedIn) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    BlogRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    LocalLifelogRepository(LifelogDatabase.getInstance(app).lifelogDao())
                }
                AgentViewModel(
                    blogRepository = store,
                    aiRepository = AiBlogAgentRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val profileState by blogViewModel.profileState.collectAsStateWithLifecycle()
    val postsState by blogViewModel.postsState.collectAsStateWithLifecycle()
    val filteredPostsState by blogViewModel.filteredPostsState.collectAsStateWithLifecycle()
    val dailyPromptState by blogViewModel.dailyPromptState.collectAsStateWithLifecycle()
    val searchQuery by blogViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedMoodFilter by blogViewModel.selectedMoodFilter.collectAsStateWithLifecycle()
    val photoAnalysisState by blogViewModel.photoAnalysisState.collectAsStateWithLifecycle()
    val polishState by blogViewModel.polishState.collectAsStateWithLifecycle()
    val savePostState by blogViewModel.savePostState.collectAsStateWithLifecycle()
    val feedbackLoadingPostIds by blogViewModel.feedbackLoadingPostIds.collectAsStateWithLifecycle()
    val feedbackError by blogViewModel.feedbackError.collectAsStateWithLifecycle()
    val weeklyReportsState by blogViewModel.weeklyReportsState.collectAsStateWithLifecycle()
    val weeklyReportGenState by blogViewModel.weeklyReportGenState.collectAsStateWithLifecycle()
    val isAdmin by blogViewModel.isAdmin.collectAsStateWithLifecycle()
    val editorialConfigState by blogViewModel.editorialConfigState.collectAsStateWithLifecycle()
    val adminsState by blogViewModel.adminsState.collectAsStateWithLifecycle()
    val adminActionState by blogViewModel.adminActionState.collectAsStateWithLifecycle()

    val agentMessagesState by agentViewModel.messagesState.collectAsStateWithLifecycle()
    val streamingReply by agentViewModel.streamingReply.collectAsStateWithLifecycle()
    val isSending by agentViewModel.isSending.collectAsStateWithLifecycle()
    val agentError by agentViewModel.errorMessage.collectAsStateWithLifecycle()

    var pendingAgentQuestion by remember { mutableStateOf<String?>(null) }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val userProfile = (profileState as? UiState.Success)?.data
    val editorialConfig = (editorialConfigState as? UiState.Success)?.data
    val isTopLevelTab = currentRoute in MainTab.entries.map { it.route }

    fun navigateToEditor(
        postId: String? = null,
        prompt: String? = null,
        resumeDraft: Boolean = false
    ) {
        blogViewModel.resetSavePostState()
        blogViewModel.resetPhotoAnalysisState()
        blogViewModel.resetPolishState()
        val encodedPostId = Uri.encode(postId.orEmpty())
        val encodedPrompt = Uri.encode(prompt.orEmpty())
        navController.navigate(
            "$ROUTE_EDITOR?postId=$encodedPostId&prompt=$encodedPrompt&resumeDraft=$resumeDraft"
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun updateDisplayMode(mode: DisplayViewMode) {
        scope.launch {
            displayModePrefs.setDisplayMode(mode)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isPcActive = displayMode == DisplayViewMode.PC ||
            (displayMode == DisplayViewMode.AUTO && maxWidth >= 840.dp)
        val useRail = !isPcActive && maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                if (currentRoute == ROUTE_FEED && !isPcActive) {
                    FloatingActionButton(
                        onClick = { navigateToEditor() },
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("feed_fab_new_post")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "새 블로그 글 작성"
                        )
                    }
                }
            },
            bottomBar = {
                if (isTopLevelTab && !isPcActive && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(tab.label, style = MaterialTheme.typography.labelMedium)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.tertiary,
                                    indicatorColor = MaterialTheme.colorScheme.tertiaryContainer
                                ),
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
                if (isTopLevelTab && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        MainTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(tab.label, style = MaterialTheme.typography.labelMedium)
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val renderPcWorkspace: @Composable (String) -> Unit = { route ->
                        PcWorkspaceScreen(
                            currentUserId = currentUserId,
                            displayName = displayName,
                            email = email,
                            isCloudSignedIn = isCloudSignedIn,
                            isAdmin = isAdmin,
                            userProfile = userProfile,
                            postsState = filteredPostsState,
                            allPosts = allPosts,
                            dailyPromptState = dailyPromptState,
                            editorialConfig = editorialConfig,
                            searchQuery = searchQuery,
                            selectedMoodFilter = selectedMoodFilter,
                            feedbackLoadingPostIds = feedbackLoadingPostIds,
                            feedbackError = feedbackError,
                            agentMessagesState = agentMessagesState,
                            streamingReply = streamingReply,
                            isSendingAgent = isSending,
                            agentError = agentError,
                            weeklyReportsState = weeklyReportsState,
                            reportGenState = weeklyReportGenState,
                            currentDisplayMode = displayMode,
                            onChangeDisplayMode = ::updateDisplayMode,
                            onSearchQueryChange = blogViewModel::updateSearchQuery,
                            onMoodFilterClick = blogViewModel::selectMoodFilter,
                            onClearFilters = blogViewModel::clearFilters,
                            onRefreshDailyPrompt = blogViewModel::refreshDailyPrompt,
                            onWriteNewPost = { prompt, resumeDraft ->
                                navigateToEditor(prompt = prompt, resumeDraft = resumeDraft)
                            },
                            onEditPost = { postId -> navigateToEditor(postId = postId) },
                            onDeletePost = { id ->
                                blogViewModel.deletePost(
                                    postId = id,
                                    onSuccess = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("기록을 삭제했습니다.")
                                        }
                                    },
                                    onError = { err ->
                                        scope.launch { snackbarHostState.showSnackbar(err) }
                                    }
                                )
                            },
                            onRegenerateFeedback = { target ->
                                blogViewModel.clearFeedbackError()
                                blogViewModel.regeneratePostFeedback(target)
                            },
                            onPostSelectedForSync = { postId ->
                                blogViewModel.recordPostViewed(postId, isPcMode = true)
                            },
                            onDiscardCloudDraft = blogViewModel::clearCloudDraft,
                            onSendAgentMessage = { message, posts ->
                                agentViewModel.sendMessage(
                                    userText = message,
                                    recentPosts = posts,
                                    editorialPersonaNote = editorialConfig?.agentPersonaNote
                                )
                            },
                            onClearAgentHistory = agentViewModel::clearHistory,
                            onDismissAgentError = agentViewModel::dismissError,
                            onGenerateWeeklyReport = {
                                blogViewModel.resetWeeklyReportGenState()
                                blogViewModel.generateWeeklyReport()
                            },
                            onOpenGuide = { navController.navigate(ROUTE_GUIDE) },
                            onOpenAdmin = {
                                blogViewModel.resetAdminActionState()
                                navController.navigate(ROUTE_ADMIN)
                            },
                            onCopyUid = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("내 사용자 UID를 복사했습니다.")
                                }
                            },
                            onOpenSignIn = onOpenSignIn,
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                            initialRoute = route
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FEED
                    ) {
                        composable(ROUTE_FEED) {
                            if (isPcActive) {
                                renderPcWorkspace(ROUTE_FEED)
                            } else {
                                FeedScreen(
                                    displayName = displayName,
                                    userProfile = userProfile,
                                    postsState = filteredPostsState,
                                    dailyPromptState = dailyPromptState,
                                    editorialConfig = editorialConfig,
                                    searchQuery = searchQuery,
                                    selectedMoodFilter = selectedMoodFilter,
                                    feedbackLoadingPostIds = feedbackLoadingPostIds,
                                    onSearchQueryChange = blogViewModel::updateSearchQuery,
                                    onMoodFilterClick = blogViewModel::selectMoodFilter,
                                    onClearFilters = blogViewModel::clearFilters,
                                    onRefreshDailyPrompt = blogViewModel::refreshDailyPrompt,
                                    onWriteWithPrompt = { prompt -> navigateToEditor(prompt = prompt) },
                                    onPostClick = { postId ->
                                        blogViewModel.recordPostViewed(postId, isPcMode = false)
                                        navController.navigate("$ROUTE_DETAIL/$postId")
                                    },
                                    onOpenGuide = {
                                        navController.navigate(ROUTE_GUIDE)
                                    },
                                    onSwitchToPcMode = {
                                        updateDisplayMode(DisplayViewMode.PC)
                                    },
                                    onResumeCloudDraft = {
                                        navigateToEditor(resumeDraft = true)
                                    },
                                    onDiscardCloudDraft = blogViewModel::clearCloudDraft
                                )
                            }
                        }

                        composable(ROUTE_AGENT) {
                            if (isPcActive) {
                                renderPcWorkspace(ROUTE_AGENT)
                            } else {
                                AgentChatScreen(
                                    messagesState = agentMessagesState,
                                    streamingReply = streamingReply,
                                    isSending = isSending,
                                    errorMessage = agentError,
                                    recentPosts = allPosts,
                                    initialQuestion = pendingAgentQuestion,
                                    onInitialQuestionConsumed = { pendingAgentQuestion = null },
                                    onSendMessage = { message, posts ->
                                        agentViewModel.sendMessage(
                                            userText = message,
                                            recentPosts = posts,
                                            editorialPersonaNote = editorialConfig?.agentPersonaNote
                                        )
                                    },
                                    onClearHistory = agentViewModel::clearHistory,
                                    onDismissError = agentViewModel::dismissError
                                )
                            }
                        }

                        composable(ROUTE_REPORTS) {
                            if (isPcActive) {
                                renderPcWorkspace(ROUTE_REPORTS)
                            } else {
                                ReportsProfileScreen(
                                    currentUserId = currentUserId,
                                    displayName = displayName,
                                    email = email,
                                    isCloudSignedIn = isCloudSignedIn,
                                    isAdmin = isAdmin,
                                    totalPostsCount = allPosts.size,
                                    weeklyReportsState = weeklyReportsState,
                                    reportGenState = weeklyReportGenState,
                                    currentDisplayMode = displayMode,
                                    lastSyncedDeviceLabel = userProfile?.lastSyncedDeviceLabel,
                                    lastSyncAt = userProfile?.lastSyncAt,
                                    onChangeDisplayMode = ::updateDisplayMode,
                                    onGenerateWeeklyReport = {
                                        blogViewModel.resetWeeklyReportGenState()
                                        blogViewModel.generateWeeklyReport()
                                    },
                                    onWriteWithPrompt = { prompt -> navigateToEditor(prompt = prompt) },
                                    onOpenGuide = {
                                        navController.navigate(ROUTE_GUIDE)
                                    },
                                    onOpenAdmin = {
                                        blogViewModel.resetAdminActionState()
                                        navController.navigate(ROUTE_ADMIN)
                                    },
                                    onCopyUid = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("내 사용자 UID를 복사했습니다.")
                                        }
                                    },
                                    onOpenSignIn = onOpenSignIn,
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    }
                                )
                            }
                        }

                        composable(ROUTE_GUIDE) {
                            UserGuideScreen(
                                isAdmin = isAdmin,
                                onBack = { navController.popBackStack() },
                                onStartWriting = { navigateToEditor() },
                                onOpenAgent = {
                                    navController.popBackStack()
                                    navigateToTab(ROUTE_AGENT)
                                }
                            )
                        }

                        composable(ROUTE_ADMIN) {
                            AdminDashboardScreen(
                                currentUserId = currentUserId,
                                currentUserEmail = email,
                                isCloudSignedIn = isCloudSignedIn,
                                isAdmin = isAdmin,
                                editorialConfigState = editorialConfigState,
                                adminsState = adminsState,
                                adminActionState = adminActionState,
                                onSaveEditorialConfig = blogViewModel::saveEditorialConfig,
                                onAddAdminMember = blogViewModel::addAdminMember,
                                onRemoveAdminMember = blogViewModel::removeAdminMember,
                                onResetActionState = blogViewModel::resetAdminActionState,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "$ROUTE_EDITOR?postId={postId}&prompt={prompt}&resumeDraft={resumeDraft}",
                            arguments = listOf(
                                navArgument("postId") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                },
                                navArgument("prompt") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                },
                                navArgument("resumeDraft") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { entry ->
                            val postIdArg = entry.arguments?.getString("postId").orEmpty()
                            val promptArg = entry.arguments?.getString("prompt").orEmpty()
                            val resumeDraftArg = entry.arguments?.getBoolean("resumeDraft") ?: false
                            val existingPost = if (postIdArg.isNotBlank()) {
                                allPosts.firstOrNull { it.id == postIdArg }
                            } else null

                            PostEditorScreen(
                                existingPost = existingPost,
                                initialPrompt = promptArg.takeIf { it.isNotBlank() },
                                resumeCloudDraft = resumeDraftArg,
                                cloudDraftProfile = userProfile,
                                photoAnalysisState = photoAnalysisState,
                                polishState = polishState,
                                savePostState = savePostState,
                                onAnalyzePhoto = blogViewModel::analyzePhoto,
                                onResetPhotoAnalysis = blogViewModel::resetPhotoAnalysisState,
                                onPolishDraft = blogViewModel::polishDraft,
                                onResetPolish = blogViewModel::resetPolishState,
                                onSyncCloudDraft = { draftTitle, draftContent, draftMood, draftTags, draftPrompt ->
                                    blogViewModel.syncCloudDraft(
                                        title = draftTitle,
                                        content = draftContent,
                                        mood = draftMood,
                                        tags = draftTags,
                                        promptUsed = draftPrompt,
                                        isPcMode = isPcActive
                                    )
                                },
                                onSavePost = blogViewModel::savePost,
                                onSaveCompleted = { savedPostId ->
                                    blogViewModel.resetSavePostState()
                                    if (isPcActive) {
                                        blogViewModel.recordPostViewed(savedPostId, isPcMode = true)
                                        navController.popBackStack()
                                    } else {
                                        navController.navigate("$ROUTE_DETAIL/$savedPostId") {
                                            popUpTo(ROUTE_FEED) { inclusive = false }
                                        }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "$ROUTE_DETAIL/{postId}",
                            arguments = listOf(navArgument("postId") { type = NavType.StringType })
                        ) { entry ->
                            val postId = entry.arguments?.getString("postId").orEmpty()
                            val post = allPosts.firstOrNull { it.id == postId }

                            PostDetailScreen(
                                post = post,
                                isFeedbackLoading = feedbackLoadingPostIds.contains(postId),
                                feedbackError = feedbackError,
                                onBack = { navController.popBackStack() },
                                onEdit = { id -> navigateToEditor(postId = id) },
                                onDelete = { id ->
                                    blogViewModel.deletePost(
                                        postId = id,
                                        onSuccess = {
                                            navController.popBackStack()
                                            scope.launch {
                                                snackbarHostState.showSnackbar("기록을 삭제했습니다.")
                                            }
                                        },
                                        onError = { err ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar(err)
                                            }
                                        }
                                    )
                                },
                                onRegenerateFeedback = { target ->
                                    blogViewModel.clearFeedbackError()
                                    blogViewModel.regeneratePostFeedback(target)
                                },
                                onAskAgentAboutPost = { target ->
                                    pendingAgentQuestion = "방금 쓴 '${target.title}' 글에 대해 더 깊이 이야기해 보고 싶어요. 어떤 점을 다음 글로 이어가면 좋을까요?"
                                    navigateToTab(ROUTE_AGENT)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
