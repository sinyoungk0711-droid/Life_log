package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.dp
import com.example.core.ImageUtils
import com.example.data.model.AiActionState
import com.example.data.model.AiPhotoAnalysisResult
import com.example.data.model.AiPostPolishResult
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.UserProfile
import com.example.ui.components.AiBadgePill
import com.example.ui.components.Base64CoverImage
import com.example.ui.components.CloudSyncStatusPill
import com.example.ui.components.EditorialDivider
import com.example.ui.components.MoodChip
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostEditorScreen(
    existingPost: BlogPost?,
    initialPrompt: String?,
    resumeCloudDraft: Boolean,
    cloudDraftProfile: UserProfile?,
    photoAnalysisState: AiActionState<AiPhotoAnalysisResult>,
    polishState: AiActionState<AiPostPolishResult>,
    savePostState: AiActionState<String>,
    onAnalyzePhoto: (Bitmap, String) -> Unit,
    onResetPhotoAnalysis: () -> Unit,
    onPolishDraft: (String, String, String) -> Unit,
    onResetPolish: () -> Unit,
    onSyncCloudDraft: (
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        promptUsed: String?
    ) -> Unit,
    onSavePost: (
        editingPostId: String?,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        coverImageBase64: String?,
        promptUsed: String?
    ) -> Unit,
    onSaveCompleted: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val initialTitle = when {
        existingPost != null -> existingPost.title
        resumeCloudDraft && cloudDraftProfile != null -> cloudDraftProfile.activeDraftTitle.orEmpty()
        else -> ""
    }
    val initialContent = when {
        existingPost != null -> existingPost.content
        resumeCloudDraft && cloudDraftProfile != null -> cloudDraftProfile.activeDraftContent.orEmpty()
        else -> ""
    }
    val initialMood = when {
        existingPost != null -> existingPost.resolvedMood()
        resumeCloudDraft && cloudDraftProfile != null -> BlogMood.fromRaw(cloudDraftProfile.activeDraftMood)
        else -> BlogMood.CALM
    }
    val initialTags = when {
        existingPost != null -> existingPost.tags
        resumeCloudDraft && cloudDraftProfile != null -> cloudDraftProfile.activeDraftTags.orEmpty()
        else -> emptyList()
    }

    var title by remember(existingPost?.id, resumeCloudDraft) { mutableStateOf(initialTitle) }
    var content by remember(existingPost?.id, resumeCloudDraft) { mutableStateOf(initialContent) }
    var selectedMood by remember(existingPost?.id, resumeCloudDraft) { mutableStateOf(initialMood) }
    var tags by remember(existingPost?.id, resumeCloudDraft) { mutableStateOf(initialTags) }
    var tagInput by remember { mutableStateOf("") }
    var coverImageBase64 by remember(existingPost?.id) {
        mutableStateOf(existingPost?.coverImageBase64)
    }
    var analysisBitmap by remember(existingPost?.id) {
        mutableStateOf(ImageUtils.decodeBase64ToBitmap(existingPost?.coverImageBase64))
    }
    val activePrompt = existingPost?.promptUsed
        ?: (if (resumeCloudDraft) cloudDraftProfile?.activeDraftPrompt else null)
        ?: initialPrompt?.takeIf { it.isNotBlank() }

    LaunchedEffect(existingPost?.id, title, content, selectedMood, tags) {
        if (existingPost == null && (title.isNotBlank() || content.isNotBlank())) {
            delay(1200)
            onSyncCloudDraft(title, content, selectedMood, tags, activePrompt)
        }
    }

    var selectedTone by remember { mutableStateOf("매거진 에세이") }
    var showPolishSheet by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val processed = ImageUtils.processPickedImage(context, uri)
            if (processed != null) {
                analysisBitmap = processed.analysisBitmap
                coverImageBase64 = processed.compressedBase64
                onResetPhotoAnalysis()
            } else {
                validationError = "이미지를 불러오지 못했습니다. 다른 사진을 선택해 주세요."
            }
        }
    }

    LaunchedEffect(savePostState) {
        if (savePostState is AiActionState.Success) {
            onSaveCompleted(savePostState.data)
        }
    }

    val isSaving = savePostState is AiActionState.Loading

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "닫기"
                        )
                    }
                },
                title = {
                    Text(
                        text = if (existingPost == null) "새 매거진 기록" else "기록 수정",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                actions = {
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                validationError = "제목을 입력해 주세요."
                                return@Button
                            }
                            if (content.isBlank()) {
                                validationError = "본문 내용을 입력해 주세요."
                                return@Button
                            }
                            validationError = null
                            onSavePost(
                                existingPost?.id,
                                title,
                                content,
                                selectedMood,
                                tags,
                                coverImageBase64,
                                activePrompt
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("publish_post_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (existingPost == null) "발행" else "저장",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWideEditor = maxWidth >= 780.dp
            Column(
                modifier = Modifier
                    .widthIn(max = if (isWideEditor) 860.dp else 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (existingPost == null) {
                    CloudSyncStatusPill(
                        label = "모바일·PC 클라우드 초안 자동 동기화",
                        modifier = Modifier.testTag("editor_cloud_sync_pill")
                    )
                }
                if (!validationError.isNullOrBlank()) {
                    ErrorBanner(message = validationError.orEmpty())
                }
                if (savePostState is AiActionState.Error) {
                    ErrorBanner(message = savePostState.message)
                }

                if (!activePrompt.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "오늘의 글감",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activePrompt,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                // Photo Picker & AI Photo Analysis Section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "사진 & AI 스토리텔링",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row {
                                TextButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = "사진 선택",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (coverImageBase64 == null) "사진 추가" else "변경")
                                }
                                if (coverImageBase64 != null) {
                                    IconButton(
                                        onClick = {
                                            coverImageBase64 = null
                                            analysisBitmap = null
                                            onResetPhotoAnalysis()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "사진 제거"
                                        )
                                    }
                                }
                            }
                        }

                        if (!coverImageBase64.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Base64CoverImage(
                                base64 = coverImageBase64.orEmpty(),
                                contentDescription = "선택된 블로그 사진",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    val bmp = analysisBitmap
                                    if (bmp != null) {
                                        onAnalyzePhoto(bmp, title)
                                    }
                                },
                                enabled = photoAnalysisState !is AiActionState.Loading && analysisBitmap != null,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("analyze_photo_ai_button")
                            ) {
                                if (photoAnalysisState is AiActionState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("사진 속 이야기 읽는 중...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "AI 사진 분석 및 블로그 문구 생성",
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = photoAnalysisState is AiActionState.Error) {
                            if (photoAnalysisState is AiActionState.Error) {
                                Text(
                                    text = photoAnalysisState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = photoAnalysisState is AiActionState.Success) {
                            if (photoAnalysisState is AiActionState.Success) {
                                val res = photoAnalysisState.data
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        AiBadgePill(label = "사진 분석 제안")
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = res.suggestedTitle,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = res.storyDraft,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "캡션: ${res.captionLine}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                if (title.isBlank()) title = res.suggestedTitle
                                                content = if (content.isBlank()) {
                                                    "${res.storyDraft}\n\n— ${res.captionLine}"
                                                } else {
                                                    "$content\n\n${res.storyDraft}"
                                                }
                                                selectedMood = res.suggestedMood
                                                tags = (tags + res.suggestedTags)
                                                    .map { it.trim().removePrefix("#") }
                                                    .filter { it.isNotBlank() }
                                                    .distinct()
                                                    .take(10)
                                                onResetPhotoAnalysis()
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.testTag("apply_photo_ai_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("제목·본문·태그에 적용")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mood Selection
                Column {
                    Text(
                        text = "오늘의 감정 톤",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BlogMood.entries.forEach { mood ->
                            MoodChip(
                                mood = mood,
                                selected = selectedMood == mood,
                                onClick = { selectedMood = mood }
                            )
                        }
                    }
                }

                // Title & Body Fields
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("제목") },
                    placeholder = { Text("오늘의 기록을 대표하는 한 줄 제목") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_title_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 10000) content = it },
                    label = { Text("본문") },
                    placeholder = { Text("오늘 보고 느낀 순간들을 자유롭게 적어보세요...") },
                    minLines = 8,
                    maxLines = 18,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_content_input")
                )

                // AI Writing Coach Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        AiBadgePill(label = "AI 글쓰기 코치")
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("매거진 에세이", "담백한 일기", "따뜻한 산문").forEach { tone ->
                                FilterChip(
                                    selected = selectedTone == tone,
                                    onClick = { selectedTone = tone },
                                    label = { Text(tone, style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                showPolishSheet = true
                                onPolishDraft(title, content, selectedTone)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_polish_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("문장 다듬기 · 제목/해시태그 추천")
                        }
                    }
                }

                // Tags Section
                Column {
                    Text(
                        text = "해시태그 (${tags.size}/10)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { if (it.length <= 40) tagInput = it },
                            placeholder = { Text("태그 입력 후 추가") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val clean = tagInput.trim().removePrefix("#")
                                    if (clean.isNotBlank() && tags.size < 10 && !tags.contains(clean)) {
                                        tags = tags + clean
                                        tagInput = ""
                                    }
                                }
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                val clean = tagInput.trim().removePrefix("#")
                                if (clean.isNotBlank() && tags.size < 10 && !tags.contains(clean)) {
                                    tags = tags + clean
                                    tagInput = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("추가")
                        }
                    }
                    if (tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("#$tag", style = MaterialTheme.typography.labelMedium)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "태그 삭제",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { tags = tags - tag }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(36.dp))
            }
        }
    }

    if (showPolishSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showPolishSheet = false
                onResetPolish()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AiBadgePill(label = "AI 편집자 제안 ($selectedTone)")

                when (polishState) {
                    is AiActionState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 24.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "문장의 흐름을 다듬고 어울리는 제목을 고르고 있어요...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is AiActionState.Error -> {
                        ErrorBanner(message = polishState.message)
                    }

                    is AiActionState.Success -> {
                        val res = polishState.data
                        Text(
                            text = res.editorTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )

                        EditorialDivider()

                        Text("추천 제목 (눌러서 적용)", style = MaterialTheme.typography.titleSmall)
                        res.suggestedTitles.forEach { suggested ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { title = suggested },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = suggested,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        EditorialDivider()

                        Text("다듬은 본문", style = MaterialTheme.typography.titleSmall)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = res.polishedContent,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        Button(
                            onClick = {
                                content = res.polishedContent
                                tags = (tags + res.suggestedTags)
                                    .map { it.trim().removePrefix("#") }
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .take(10)
                                showPolishSheet = false
                                onResetPolish()
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_polish_button")
                        ) {
                            Text("다듬은 본문과 추천 태그 모두 적용")
                        }
                    }

                    is AiActionState.Idle -> Unit
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(12.dp)
        )
    }
}
