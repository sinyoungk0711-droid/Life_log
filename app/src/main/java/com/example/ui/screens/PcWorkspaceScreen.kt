package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DisplayViewMode
import com.example.data.model.AgentMessage
import com.example.data.model.AiActionState
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.EditorialConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WeeklyReport
import com.example.ui.components.AiBadgePill
import com.example.ui.components.Base64CoverImage
import com.example.ui.components.CloudDraftHandoffBanner
import com.example.ui.components.CloudSyncStatusPill
import com.example.ui.components.EditorialDivider
import com.example.ui.components.MoodChip
import com.example.ui.components.TagFlowRow
import com.example.ui.components.formatKoreanDate
import com.example.ui.components.formatKoreanDateTime

private enum class PcWorkspaceSection(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    ARCHIVE("매거진 스튜디오", Icons.Outlined.Book, "pc_nav_archive"),
    AGENT("AI 편집 비서", Icons.Outlined.AutoAwesome, "pc_nav_agent"),
    REPORTS("리포트 · 연동", Icons.Outlined.Insights, "pc_nav_reports")
}

private enum class CompactPcTab(val label: String, val testTag: String) {
    LIST("아카이브", "pc_compact_list"),
    READER("리더 보기", "pc_compact_reader"),
    AGENT("AI 비서", "pc_compact_agent"),
    REPORTS("리포트·연동", "pc_compact_reports")
}

@Composable
fun PcWorkspaceScreen(
    currentUserId: String,
    displayName: String,
    email: String?,
    isCloudSignedIn: Boolean,
    isAdmin: Boolean,
    userProfile: UserProfile?,
    postsState: UiState<List<BlogPost>>,
    allPosts: List<BlogPost>,
    dailyPromptState: AiActionState<String>,
    editorialConfig: EditorialConfig?,
    searchQuery: String,
    selectedMoodFilter: BlogMood?,
    feedbackLoadingPostIds: Set<String>,
    feedbackError: String?,
    agentMessagesState: UiState<List<AgentMessage>>,
    streamingReply: String?,
    isSendingAgent: Boolean,
    agentError: String?,
    weeklyReportsState: UiState<List<WeeklyReport>>,
    reportGenState: AiActionState<Unit>,
    currentDisplayMode: DisplayViewMode,
    onChangeDisplayMode: (DisplayViewMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onMoodFilterClick: (BlogMood) -> Unit,
    onClearFilters: () -> Unit,
    onRefreshDailyPrompt: () -> Unit,
    onWriteNewPost: (prompt: String?, resumeDraft: Boolean) -> Unit,
    onEditPost: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onRegenerateFeedback: (BlogPost) -> Unit,
    onPostSelectedForSync: (String) -> Unit,
    onDiscardCloudDraft: () -> Unit,
    onSendAgentMessage: (String, List<BlogPost>) -> Unit,
    onClearAgentHistory: () -> Unit,
    onDismissAgentError: () -> Unit,
    onGenerateWeeklyReport: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAdmin: () -> Unit,
    onCopyUid: (String) -> Unit,
    onOpenSignIn: () -> Unit,
    onSignOut: () -> Unit,
    initialRoute: String = "feed",
    modifier: Modifier = Modifier
) {
    var activeSection by rememberSaveable(initialRoute) {
        mutableStateOf(
            when (initialRoute) {
                "agent" -> PcWorkspaceSection.AGENT
                "reports" -> PcWorkspaceSection.REPORTS
                else -> PcWorkspaceSection.ARCHIVE
            }
        )
    }
    var compactTab by rememberSaveable(initialRoute) {
        mutableStateOf(
            when (initialRoute) {
                "agent" -> CompactPcTab.AGENT
                "reports" -> CompactPcTab.REPORTS
                else -> CompactPcTab.LIST
            }
        )
    }
    var selectedPostId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteCandidateId by remember { mutableStateOf<String?>(null) }
    var pendingAgentQuestion by remember { mutableStateOf<String?>(null) }
    var noticeDismissed by remember(editorialConfig?.noticeTitle, editorialConfig?.noticeBody) {
        mutableStateOf(false)
    }

    LaunchedEffect(allPosts, userProfile?.lastViewedPostId) {
        val currentValid = selectedPostId != null && allPosts.any { it.id == selectedPostId }
        if (!currentValid) {
            selectedPostId = allPosts.firstOrNull { it.id == userProfile?.lastViewedPostId }?.id
                ?: allPosts.firstOrNull()?.id
        }
    }

    val selectedPost = allPosts.firstOrNull { it.id == selectedPostId }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideDesktop = maxWidth >= 840.dp
        val isSplitSupported = maxWidth >= 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            PcDesktopTopToolbar(
                displayName = displayName,
                totalPostsCount = allPosts.size,
                lastSyncedDeviceLabel = userProfile?.lastSyncedDeviceLabel,
                isCloudSignedIn = isCloudSignedIn,
                isAdmin = isAdmin,
                isWide = isSplitSupported,
                onSwitchToMobile = { onChangeDisplayMode(DisplayViewMode.MOBILE) },
                onOpenGuide = onOpenGuide,
                onOpenAdmin = onOpenAdmin,
                onNewPost = { onWriteNewPost(null, false) }
            )
            EditorialDivider()

            if (isWideDesktop) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    PcLeftSidebar(
                        displayName = displayName,
                        email = email,
                        isCloudSignedIn = isCloudSignedIn,
                        isAdmin = isAdmin,
                        userProfile = userProfile,
                        totalPostsCount = allPosts.size,
                        activeSection = activeSection,
                        currentDisplayMode = currentDisplayMode,
                        onSelectSection = { activeSection = it },
                        onChangeDisplayMode = onChangeDisplayMode,
                        onOpenGuide = onOpenGuide,
                        onOpenAdmin = onOpenAdmin,
                        onOpenSignIn = onOpenSignIn,
                        onSignOut = onSignOut
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (activeSection) {
                            PcWorkspaceSection.ARCHIVE -> {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    PcArchiveListPane(
                                        postsState = postsState,
                                        selectedPostId = selectedPostId,
                                        dailyPromptState = dailyPromptState,
                                        editorialConfig = editorialConfig,
                                        noticeDismissed = noticeDismissed,
                                        userProfile = userProfile,
                                        searchQuery = searchQuery,
                                        selectedMoodFilter = selectedMoodFilter,
                                        onDismissNotice = { noticeDismissed = true },
                                        onSearchQueryChange = onSearchQueryChange,
                                        onMoodFilterClick = onMoodFilterClick,
                                        onClearFilters = onClearFilters,
                                        onRefreshDailyPrompt = onRefreshDailyPrompt,
                                        onWriteWithPrompt = { onWriteNewPost(it, false) },
                                        onResumeCloudDraft = { onWriteNewPost(null, true) },
                                        onDiscardCloudDraft = onDiscardCloudDraft,
                                        onSelectPost = { postId ->
                                            selectedPostId = postId
                                            onPostSelectedForSync(postId)
                                        },
                                        modifier = Modifier
                                            .weight(0.43f)
                                            .fillMaxHeight()
                                    )
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    PcReaderDetailPane(
                                        post = selectedPost,
                                        isFeedbackLoading = selectedPost != null &&
                                            feedbackLoadingPostIds.contains(selectedPost.id),
                                        feedbackError = feedbackError,
                                        onEdit = onEditPost,
                                        onRequestDelete = { deleteCandidateId = it },
                                        onRegenerateFeedback = onRegenerateFeedback,
                                        onAskAgent = { post ->
                                            pendingAgentQuestion =
                                                "PC 화면에서 '${post.title}' 글을 보다가 질문해요. 이 글의 감정과 이어서 쓰기 좋은 다음 주제를 제안해 줄래요?"
                                            activeSection = PcWorkspaceSection.AGENT
                                        },
                                        onNewPost = { onWriteNewPost(null, false) },
                                        modifier = Modifier
                                            .weight(0.57f)
                                            .fillMaxHeight()
                                    )
                                }
                            }

                            PcWorkspaceSection.AGENT -> {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    PcAgentContextSidebar(
                                        recentPosts = allPosts,
                                        onPickPostContext = { post ->
                                            pendingAgentQuestion =
                                                "'${post.title}' 기록을 바탕으로 다음 글감이나 회고 포인트를 짚어주세요."
                                        },
                                        modifier = Modifier
                                            .width(260.dp)
                                            .fillMaxHeight()
                                    )
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    AgentChatScreen(
                                        messagesState = agentMessagesState,
                                        streamingReply = streamingReply,
                                        isSending = isSendingAgent,
                                        errorMessage = agentError,
                                        recentPosts = allPosts,
                                        initialQuestion = pendingAgentQuestion,
                                        onInitialQuestionConsumed = { pendingAgentQuestion = null },
                                        onSendMessage = onSendAgentMessage,
                                        onClearHistory = onClearAgentHistory,
                                        onDismissError = onDismissAgentError,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }

                            PcWorkspaceSection.REPORTS -> {
                                ReportsProfileScreen(
                                    currentUserId = currentUserId,
                                    displayName = displayName,
                                    email = email,
                                    isCloudSignedIn = isCloudSignedIn,
                                    isAdmin = isAdmin,
                                    totalPostsCount = allPosts.size,
                                    weeklyReportsState = weeklyReportsState,
                                    reportGenState = reportGenState,
                                    currentDisplayMode = currentDisplayMode,
                                    lastSyncedDeviceLabel = userProfile?.lastSyncedDeviceLabel,
                                    lastSyncAt = userProfile?.lastSyncAt,
                                    onChangeDisplayMode = onChangeDisplayMode,
                                    onGenerateWeeklyReport = onGenerateWeeklyReport,
                                    onWriteWithPrompt = { onWriteNewPost(it, false) },
                                    onOpenGuide = onOpenGuide,
                                    onOpenAdmin = onOpenAdmin,
                                    onCopyUid = onCopyUid,
                                    onOpenSignIn = onOpenSignIn,
                                    onSignOut = onSignOut,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact or medium window while in PC 화면 모드
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = if (isSplitSupported) {
                        listOf(CompactPcTab.LIST, CompactPcTab.AGENT, CompactPcTab.REPORTS)
                    } else {
                        CompactPcTab.entries
                    }
                    tabs.forEach { tab ->
                        FilterChip(
                            selected = compactTab == tab,
                            onClick = { compactTab = tab },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                EditorialDivider()

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (isSplitSupported && compactTab == CompactPcTab.LIST) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            PcArchiveListPane(
                                postsState = postsState,
                                selectedPostId = selectedPostId,
                                dailyPromptState = dailyPromptState,
                                editorialConfig = editorialConfig,
                                noticeDismissed = noticeDismissed,
                                userProfile = userProfile,
                                searchQuery = searchQuery,
                                selectedMoodFilter = selectedMoodFilter,
                                onDismissNotice = { noticeDismissed = true },
                                onSearchQueryChange = onSearchQueryChange,
                                onMoodFilterClick = onMoodFilterClick,
                                onClearFilters = onClearFilters,
                                onRefreshDailyPrompt = onRefreshDailyPrompt,
                                onWriteWithPrompt = { onWriteNewPost(it, false) },
                                onResumeCloudDraft = { onWriteNewPost(null, true) },
                                onDiscardCloudDraft = onDiscardCloudDraft,
                                onSelectPost = { postId ->
                                    selectedPostId = postId
                                    onPostSelectedForSync(postId)
                                },
                                modifier = Modifier
                                    .weight(0.45f)
                                    .fillMaxHeight()
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            PcReaderDetailPane(
                                post = selectedPost,
                                isFeedbackLoading = selectedPost != null &&
                                    feedbackLoadingPostIds.contains(selectedPost.id),
                                feedbackError = feedbackError,
                                onEdit = onEditPost,
                                onRequestDelete = { deleteCandidateId = it },
                                onRegenerateFeedback = onRegenerateFeedback,
                                onAskAgent = { post ->
                                    pendingAgentQuestion =
                                        "PC 화면에서 '${post.title}' 글을 보다가 질문해요. 다음 글감을 추천해 줄래요?"
                                    compactTab = CompactPcTab.AGENT
                                },
                                onNewPost = { onWriteNewPost(null, false) },
                                modifier = Modifier
                                    .weight(0.55f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        when (compactTab) {
                            CompactPcTab.LIST -> {
                                PcArchiveListPane(
                                    postsState = postsState,
                                    selectedPostId = selectedPostId,
                                    dailyPromptState = dailyPromptState,
                                    editorialConfig = editorialConfig,
                                    noticeDismissed = noticeDismissed,
                                    userProfile = userProfile,
                                    searchQuery = searchQuery,
                                    selectedMoodFilter = selectedMoodFilter,
                                    onDismissNotice = { noticeDismissed = true },
                                    onSearchQueryChange = onSearchQueryChange,
                                    onMoodFilterClick = onMoodFilterClick,
                                    onClearFilters = onClearFilters,
                                    onRefreshDailyPrompt = onRefreshDailyPrompt,
                                    onWriteWithPrompt = { onWriteNewPost(it, false) },
                                    onResumeCloudDraft = { onWriteNewPost(null, true) },
                                    onDiscardCloudDraft = onDiscardCloudDraft,
                                    onSelectPost = { postId ->
                                        selectedPostId = postId
                                        onPostSelectedForSync(postId)
                                        compactTab = CompactPcTab.READER
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            CompactPcTab.READER -> {
                                PcReaderDetailPane(
                                    post = selectedPost,
                                    isFeedbackLoading = selectedPost != null &&
                                        feedbackLoadingPostIds.contains(selectedPost.id),
                                    feedbackError = feedbackError,
                                    onEdit = onEditPost,
                                    onRequestDelete = { deleteCandidateId = it },
                                    onRegenerateFeedback = onRegenerateFeedback,
                                    onAskAgent = { post ->
                                        pendingAgentQuestion =
                                            "PC 화면에서 '${post.title}' 글을 보다가 질문해요. 다음 글감을 추천해 줄래요?"
                                        compactTab = CompactPcTab.AGENT
                                    },
                                    onNewPost = { onWriteNewPost(null, false) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            CompactPcTab.AGENT -> {
                                AgentChatScreen(
                                    messagesState = agentMessagesState,
                                    streamingReply = streamingReply,
                                    isSending = isSendingAgent,
                                    errorMessage = agentError,
                                    recentPosts = allPosts,
                                    initialQuestion = pendingAgentQuestion,
                                    onInitialQuestionConsumed = { pendingAgentQuestion = null },
                                    onSendMessage = onSendAgentMessage,
                                    onClearHistory = onClearAgentHistory,
                                    onDismissError = onDismissAgentError,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            CompactPcTab.REPORTS -> {
                                ReportsProfileScreen(
                                    currentUserId = currentUserId,
                                    displayName = displayName,
                                    email = email,
                                    isCloudSignedIn = isCloudSignedIn,
                                    isAdmin = isAdmin,
                                    totalPostsCount = allPosts.size,
                                    weeklyReportsState = weeklyReportsState,
                                    reportGenState = reportGenState,
                                    currentDisplayMode = currentDisplayMode,
                                    lastSyncedDeviceLabel = userProfile?.lastSyncedDeviceLabel,
                                    lastSyncAt = userProfile?.lastSyncAt,
                                    onChangeDisplayMode = onChangeDisplayMode,
                                    onGenerateWeeklyReport = onGenerateWeeklyReport,
                                    onWriteWithPrompt = { onWriteNewPost(it, false) },
                                    onOpenGuide = onOpenGuide,
                                    onOpenAdmin = onOpenAdmin,
                                    onCopyUid = onCopyUid,
                                    onOpenSignIn = onOpenSignIn,
                                    onSignOut = onSignOut,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val targetDeleteId = deleteCandidateId
    if (targetDeleteId != null) {
        DeletePostConfirmationDialog(
            onDismiss = { deleteCandidateId = null },
            onConfirm = {
                deleteCandidateId = null
                onDeletePost(targetDeleteId)
            }
        )
    }
}

@Composable
private fun PcDesktopTopToolbar(
    displayName: String,
    totalPostsCount: Int,
    lastSyncedDeviceLabel: String?,
    isCloudSignedIn: Boolean,
    isAdmin: Boolean,
    isWide: Boolean,
    onSwitchToMobile: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAdmin: () -> Unit,
    onNewPost: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Computer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isWide) "라이프로그 · PC 스튜디오 ($displayName)" else "라이프로그 PC",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!lastSyncedDeviceLabel.isNullOrBlank()) {
                        Text(
                            text = "최근 연동: $lastSyncedDeviceLabel · 총 ${totalPostsCount}편",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isWide) {
                    Spacer(modifier = Modifier.width(12.dp))
                    CloudSyncStatusPill(
                        label = if (isCloudSignedIn) "모바일 실시간 연동 중" else "로컬 스튜디오"
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("pc_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = "사용 설명서"
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier.testTag("pc_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = "관리자 화면",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSwitchToMobile,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("pc_switch_mobile_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Smartphone,
                        contentDescription = "모바일 화면 모드로 전환",
                        modifier = Modifier.size(16.dp)
                    )
                    if (isWide) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("모바일 모드", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Button(
                    onClick = onNewPost,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("pc_new_post_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "새 글 작성",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("새 기록", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PcLeftSidebar(
    displayName: String,
    email: String?,
    isCloudSignedIn: Boolean,
    isAdmin: Boolean,
    userProfile: UserProfile?,
    totalPostsCount: Int,
    activeSection: PcWorkspaceSection,
    currentDisplayMode: DisplayViewMode,
    onSelectSection: (PcWorkspaceSection) -> Unit,
    onChangeDisplayMode: (DisplayViewMode) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(228.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!email.isNullOrBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isCloudSignedIn) "동기화됨 · ${totalPostsCount}편" else "로컬 저장 모드 · ${totalPostsCount}편",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (userProfile?.lastSyncAt != null) {
                    Text(
                        text = formatKoreanDateTime(userProfile.lastSyncAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        PcWorkspaceSection.entries.forEach { section ->
            val selected = activeSection == section
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(section.testTag)
                    .clickable { onSelectSection(section) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        EditorialDivider(modifier = Modifier.padding(vertical = 4.dp))

        TextButton(
            onClick = onOpenGuide,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("사용 설명서", modifier = Modifier.weight(1f))
        }

        if (isAdmin) {
            TextButton(
                onClick = onOpenAdmin,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("관리자 콘솔", modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "화면 표시 모드",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DisplayViewMode.entries.forEach { mode ->
                val selected = currentDisplayMode == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onChangeDisplayMode(mode) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = when (mode) {
                            DisplayViewMode.AUTO -> "자동"
                            DisplayViewMode.MOBILE -> "모바일"
                            DisplayViewMode.PC -> "PC"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        maxLines = 1
                    )
                }
            }
        }

        if (isCloudSignedIn) {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("로그아웃", style = MaterialTheme.typography.labelMedium)
            }
        } else {
            OutlinedButton(
                onClick = onOpenSignIn,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pc_connect_google_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Google 계정 연결", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun PcArchiveListPane(
    postsState: UiState<List<BlogPost>>,
    selectedPostId: String?,
    dailyPromptState: AiActionState<String>,
    editorialConfig: EditorialConfig?,
    noticeDismissed: Boolean,
    userProfile: UserProfile?,
    searchQuery: String,
    selectedMoodFilter: BlogMood?,
    onDismissNotice: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onMoodFilterClick: (BlogMood) -> Unit,
    onClearFilters: () -> Unit,
    onRefreshDailyPrompt: () -> Unit,
    onWriteWithPrompt: (String?) -> Unit,
    onResumeCloudDraft: () -> Unit,
    onDiscardCloudDraft: () -> Unit,
    onSelectPost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (editorialConfig?.noticeActive == true &&
            editorialConfig.noticeTitle.isNotBlank() &&
            !noticeDismissed
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "공지 · ${editorialConfig.noticeTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            if (editorialConfig.noticeBody.isNotBlank()) {
                                Text(
                                    text = editorialConfig.noticeBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        IconButton(onClick = onDismissNotice) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "공지 닫기",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (userProfile != null && userProfile.hasActiveCloudDraft()) {
            item {
                CloudDraftHandoffBanner(
                    profile = userProfile,
                    onResumeDraft = onResumeCloudDraft,
                    onDiscardDraft = onDiscardCloudDraft
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AiBadgePill(label = "오늘의 글감")
                        IconButton(
                            onClick = onRefreshDailyPrompt,
                            enabled = dailyPromptState !is AiActionState.Loading
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "글감 새로고침",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    when (dailyPromptState) {
                        is AiActionState.Success -> {
                            Text(
                                text = "“${dailyPromptState.data}”",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { onWriteWithPrompt(dailyPromptState.data) }) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("이 글감으로 쓰기")
                            }
                        }

                        is AiActionState.Loading -> {
                            Text(
                                text = "맞춤 글감을 고르고 있어요...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        else -> {
                            Text(
                                text = "새 글감을 받아 일상을 기록해 보세요.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("기록 검색", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "검색",
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "검색어 지우기",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BlogMood.entries.forEach { mood ->
                    MoodChip(
                        mood = mood,
                        selected = selectedMoodFilter == mood,
                        onClick = { onMoodFilterClick(mood) }
                    )
                }
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = postsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                val list = postsState.data
                if (list.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "표시할 기록이 없습니다",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                if (searchQuery.isNotBlank() || selectedMoodFilter != null) {
                                    TextButton(onClick = onClearFilters) { Text("필터 초기화") }
                                } else {
                                    TextButton(onClick = { onWriteWithPrompt(null) }) {
                                        Text("첫 기록 작성하기")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(list, key = { it.id }) { post ->
                        val isSelected = post.id == selectedPostId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pc_post_item_${post.id}")
                                .clickable { onSelectPost(post.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatKoreanDate(post.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = post.resolvedMood().labelKo,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = post.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = post.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!post.coverImageBase64.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Base64CoverImage(
                                        base64 = post.coverImageBase64,
                                        contentDescription = post.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                }
                                if (post.tags.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TagFlowRow(tags = post.tags.take(3))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PcReaderDetailPane(
    post: BlogPost?,
    isFeedbackLoading: Boolean,
    feedbackError: String?,
    onEdit: (String) -> Unit,
    onRequestDelete: (String) -> Unit,
    onRegenerateFeedback: (BlogPost) -> Unit,
    onAskAgent: (BlogPost) -> Unit,
    onNewPost: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (post == null) {
        Box(
            modifier = modifier.padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.Book,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "읽거나 수정할 아티클을 선택하세요",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "모바일에서 작성한 글과 사진, AI 피드백이 이곳에 실시간 동기화됩니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onNewPost, shape = RoundedCornerShape(50)) {
                    Text("새 기록 작성하기")
                }
            }
        }
    } else {
        PostDetailArticlePane(
            post = post,
            isFeedbackLoading = isFeedbackLoading,
            feedbackError = feedbackError,
            showInlineActions = true,
            onEdit = onEdit,
            onRequestDelete = { onRequestDelete(post.id) },
            onRegenerateFeedback = onRegenerateFeedback,
            onAskAgentAboutPost = onAskAgent,
            modifier = modifier
        )
    }
}

@Composable
private fun PcAgentContextSidebar(
    recentPosts: List<BlogPost>,
    onPickPostContext: (BlogPost) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp)
    ) {
        AiBadgePill(label = "글감 컨텍스트")
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "최근 글을 누르면 AI 비서에게 해당 글과 이어지는 대화를 바로 요청할 수 있어요.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recentPosts.take(10), key = { it.id }) { post ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickPostContext(post) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${post.resolvedMood().labelKo} · ${formatKoreanDate(post.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
