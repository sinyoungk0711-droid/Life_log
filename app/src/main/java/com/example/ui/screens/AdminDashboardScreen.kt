package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminMember
import com.example.data.model.AiActionState
import com.example.data.model.EditorialConfig
import com.example.data.model.UiState
import com.example.data.repository.BlogRepository
import com.example.ui.components.AiBadgePill
import com.example.ui.components.EditorialDivider
import com.example.ui.components.formatKoreanDateTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    currentUserId: String,
    currentUserEmail: String?,
    isCloudSignedIn: Boolean,
    isAdmin: Boolean,
    editorialConfigState: UiState<EditorialConfig?>,
    adminsState: UiState<List<AdminMember>>,
    adminActionState: AiActionState<String>,
    onSaveEditorialConfig: (
        noticeActive: Boolean,
        noticeTitle: String,
        noticeBody: String,
        defaultPromptPool: List<String>,
        agentPersonaNote: String
    ) -> Unit,
    onAddAdminMember: (targetUid: String, email: String, note: String) -> Unit,
    onRemoveAdminMember: (targetUid: String) -> Unit,
    onResetActionState: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

    var initializedFromConfig by remember { mutableStateOf(false) }
    var noticeActive by remember { mutableStateOf(false) }
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }
    var agentPersonaNote by remember { mutableStateOf("") }
    val promptPool = remember { mutableStateListOf<String>() }
    var newPromptInput by remember { mutableStateOf("") }

    var newAdminUid by remember { mutableStateOf("") }
    var newAdminEmail by remember { mutableStateOf("") }
    var newAdminNote by remember { mutableStateOf("") }

    val loadedConfig = (editorialConfigState as? UiState.Success)?.data
    LaunchedEffect(editorialConfigState) {
        if (editorialConfigState is UiState.Success && !initializedFromConfig) {
            val cfg = editorialConfigState.data
            if (cfg != null) {
                noticeActive = cfg.noticeActive
                noticeTitle = cfg.noticeTitle
                noticeBody = cfg.noticeBody
                agentPersonaNote = cfg.agentPersonaNote
                promptPool.clear()
                promptPool.addAll(cfg.defaultPromptPool)
            }
            initializedFromConfig = true
        }
    }

    LaunchedEffect(adminActionState) {
        when (adminActionState) {
            is AiActionState.Success -> {
                if (adminActionState.data.contains("관리자를 추가")) {
                    newAdminUid = ""
                    newAdminEmail = ""
                    newAdminNote = ""
                }
                snackbarHostState.showSnackbar(adminActionState.data)
                onResetActionState()
            }

            is AiActionState.Error -> {
                snackbarHostState.showSnackbar(adminActionState.message)
                onResetActionState()
            }

            else -> Unit
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "에디토리얼 관리자 화면",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "뒤로 가기"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (!isAdmin) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_access_denied_card"),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "관리자 권한이 필요합니다",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "현재 계정(${currentUserEmail ?: currentUserId})은 에디토리얼 관리자 권한이 확인되지 않았습니다. 대표 운영자 계정에 UID 등록을 요청해 주세요.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = onBack,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("돌아가기")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                AiBadgePill(
                                    label = if (isCloudSignedIn) "ADMIN CONSOLE" else "LOCAL ADMIN MODE"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "서비스 공지 · 추천 글감 · AI 비서 톤을 실시간 관리합니다",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isCloudSignedIn) {
                                        "계정: ${currentUserEmail ?: "이메일 없음"}"
                                    } else {
                                        "비로그인 로컬 관리자 모드 (설정이 이 기기에 즉시 반영됩니다)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isCloudSignedIn) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "내 UID: $currentUserId",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(currentUserId))
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("현재 사용자 UID를 복사했습니다.")
                                                }
                                            },
                                            modifier = Modifier.testTag("admin_copy_self_uid_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "내 UID 복사",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (loadedConfig?.updatedAt != null) {
                                    Text(
                                        text = "마지막 설정 업데이트: ${formatKoreanDateTime(loadedConfig.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "1. 에디토리얼 공지 배너",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "켜두면 모든 사용자의 매거진 피드 상단에 배너가 노출됩니다.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = noticeActive,
                                        onCheckedChange = { noticeActive = it },
                                        modifier = Modifier.testTag("admin_notice_switch")
                                    )
                                }

                                OutlinedTextField(
                                    value = noticeTitle,
                                    onValueChange = { if (it.length <= 80) noticeTitle = it },
                                    label = { Text("공지 제목 (최대 80자)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_notice_title_input")
                                )

                                OutlinedTextField(
                                    value = noticeBody,
                                    onValueChange = { if (it.length <= 300) noticeBody = it },
                                    label = { Text("공지 본문 (최대 300자)") },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_notice_body_input")
                                )

                                EditorialDivider(modifier = Modifier.padding(vertical = 4.dp))

                                Text(
                                    text = "2. 공식 추천 글감 풀 (${promptPool.size}/12)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "오늘의 글감 AI 추천 및 피드 추천 질문에 참고되는 에디토리얼 테마입니다.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newPromptInput,
                                        onValueChange = { if (it.length <= 200) newPromptInput = it },
                                        label = { Text("새 추천 글감 추가") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_new_prompt_input")
                                    )
                                    Button(
                                        onClick = {
                                            val clean = newPromptInput.trim()
                                            if (clean.isNotBlank() && promptPool.size < 12 && !promptPool.contains(clean)) {
                                                promptPool.add(clean)
                                                newPromptInput = ""
                                            }
                                        },
                                        enabled = newPromptInput.isNotBlank() && promptPool.size < 12,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("admin_add_prompt_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = "글감 추가",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (promptPool.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        promptPool.forEachIndexed { idx, promptText ->
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = MaterialTheme.shapes.medium,
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "• $promptText",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = { promptPool.removeAt(idx) },
                                                        modifier = Modifier.testTag("admin_remove_prompt_$idx")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = "글감 삭제",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                EditorialDivider(modifier = Modifier.padding(vertical = 4.dp))

                                Text(
                                    text = "3. AI 비서 편집 가이드라인",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedTextField(
                                    value = agentPersonaNote,
                                    onValueChange = { if (it.length <= 400) agentPersonaNote = it },
                                    label = { Text("AI 비서 문체 및 질문 톤 지침 (최대 400자)") },
                                    placeholder = { Text("예: 계절감과 일상의 감각을 세심하게 짚어주는 담백한 문체로 질문해 주세요.") },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_persona_note_input")
                                )

                                val isSaving = adminActionState is AiActionState.Loading
                                Button(
                                    onClick = {
                                        onSaveEditorialConfig(
                                            noticeActive,
                                            noticeTitle,
                                            noticeBody,
                                            promptPool.toList(),
                                            agentPersonaNote
                                        )
                                    },
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("admin_save_config_button")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("설정 저장 중...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Save,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("에디토리얼 설정 저장하기")
                                    }
                                }
                            }
                        }
                    }

                    if (isCloudSignedIn) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "4. 관리자 권한 관리",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "기본 대표 운영자 (Bootstrap)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = BlogRepository.BOOTSTRAP_ADMIN_EMAIL,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }

                                    when (adminsState) {
                                        is UiState.Loading -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }

                                        is UiState.Error -> {
                                            Text(
                                                text = adminsState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }

                                        is UiState.Success -> {
                                            val members = adminsState.data
                                            if (members.isEmpty()) {
                                                Text(
                                                    text = "추가 등록된 보조 관리자가 아직 없습니다.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    members.forEach { member ->
                                                        Surface(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            shape = MaterialTheme.shapes.medium,
                                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = member.email.ifBlank { member.uid },
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        color = MaterialTheme.colorScheme.onSurface
                                                                    )
                                                                    Text(
                                                                        text = "UID: ${member.uid}",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    if (member.note.isNotBlank()) {
                                                                        Text(
                                                                            text = member.note,
                                                                            style = MaterialTheme.typography.bodySmall,
                                                                            color = MaterialTheme.colorScheme.tertiary
                                                                        )
                                                                    }
                                                                }
                                                                if (member.uid != currentUserId) {
                                                                    IconButton(
                                                                        onClick = { onRemoveAdminMember(member.uid) },
                                                                        modifier = Modifier.testTag("admin_remove_member_${member.uid}")
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                                            contentDescription = "${member.email} 관리자 해제",
                                                                            tint = MaterialTheme.colorScheme.error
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

                                    EditorialDivider(modifier = Modifier.padding(vertical = 4.dp))

                                    Text(
                                        text = "새 관리자 추가",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    OutlinedTextField(
                                        value = newAdminUid,
                                        onValueChange = { if (it.length <= 128) newAdminUid = it },
                                        label = { Text("대상 사용자 Firebase UID") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_add_uid_input")
                                    )
                                    OutlinedTextField(
                                        value = newAdminEmail,
                                        onValueChange = { if (it.length <= 120) newAdminEmail = it },
                                        label = { Text("이메일 주소") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_add_email_input")
                                    )
                                    OutlinedTextField(
                                        value = newAdminNote,
                                        onValueChange = { if (it.length <= 120) newAdminNote = it },
                                        label = { Text("역할 메모 (선택)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_add_note_input")
                                    )

                                    OutlinedButton(
                                        onClick = {
                                            onAddAdminMember(newAdminUid, newAdminEmail, newAdminNote)
                                        },
                                        enabled = newAdminUid.isNotBlank() &&
                                            newAdminEmail.contains("@") &&
                                            adminActionState !is AiActionState.Loading,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("admin_add_member_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PersonAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("관리자 권한 부여하기")
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }
}
