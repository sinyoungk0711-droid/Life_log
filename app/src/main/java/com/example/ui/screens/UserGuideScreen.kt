package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.AiBadgePill
import com.example.ui.components.EditorialDivider

private data class GuideSection(
    val id: String,
    val badge: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val steps: List<String>,
    val tip: String
)

private val lifelogGuideSections = listOf(
    GuideSection(
        id = "sync_auth",
        badge = "STEP 01",
        title = "로그인 없이 바로 시작 & 선택적 클라우드 연동",
        summary = "앱을 열자마자 로그인 없이 모든 AI 기능과 블로그 기록을 기기 내에 안전하게 저장할 수 있습니다.",
        icon = Icons.Outlined.CloudDone,
        steps = listOf(
            "별도 로그인 절차 없이 바로 글을 작성하고 사진 AI 분석, 문체 다듬기, AI 비서 대화, 주간 리포트를 이용할 수 있습니다.",
            "비로그인 상태에서는 모든 블로그 글과 초안, 리포트가 기기 내 로컬 데이터베이스에 안전하게 보관됩니다.",
            "여러 기기 간 동기화나 클라우드 백업이 필요할 때만 리포트 탭 또는 PC 화면 좌측 하단의 'Google 연결' 버튼으로 계정을 연결하세요."
        ),
        tip = "지금은 로컬 모드로 가볍게 시작하고, 필요할 때 언제든 Google 계정을 연결할 수 있습니다."
    ),
    GuideSection(
        id = "write_photo",
        badge = "STEP 02",
        title = "매거진 기록 작성 & 사진 AI 분석",
        summary = "사진 한 장과 짧은 메모만으로도 감성적인 블로그 초안을 만들 수 있습니다.",
        icon = Icons.Outlined.PhotoCamera,
        steps = listOf(
            "매거진 탭 우측 상단의 '기록하기' 또는 하단 + 버튼을 눌러 에디터를 엽니다.",
            "'사진 첨부하기'를 누르면 별도의 저장소 권한 요청 없이 안전하게 사진을 고를 수 있습니다.",
            "원한다면 간단한 메모를 입력한 뒤 '사진으로 AI 초안 만들기'를 눌러 제목·본문·기분·해시태그를 자동 채우기 하세요."
        ),
        tip = "AI가 작성한 초안은 저장 전에 자유롭게 수정하거나 본인만의 문장으로 덧입힐 수 있습니다."
    ),
    GuideSection(
        id = "polish_ai",
        badge = "STEP 03",
        title = "AI 문체 다듬기 & 제목·해시태그 추천",
        summary = "원문의 진심은 유지하면서 원하는 매거진 톤으로 문장을 정돈합니다.",
        icon = Icons.Outlined.EditNote,
        steps = listOf(
            "에디터에 초안을 적은 뒤 '차분한 수필', '감각적 매거진', '솔직한 일기' 중 원하는 스타일을 선택하세요.",
            "'AI 다듬기' 버튼을 누르면 가독성이 정돈된 본문, 서로 다른 매력의 제목 3가지, 해시태그 5개를 제안합니다.",
            "마음에 드는 제목이나 다듬어진 본문을 탭해 한 번에 에디터에 적용할 수 있습니다."
        ),
        tip = "짧은 메모 2~3줄만 적어도 AI가 문맥에 맞는 자연스러운 호흡으로 정리해 줍니다."
    ),
    GuideSection(
        id = "empathy_feedback",
        badge = "STEP 04",
        title = "개인화된 공감 & 회고 피드백",
        summary = "글을 저장할 때마다 최근 기록의 흐름까지 읽고 따뜻한 편집자 노트를 남깁니다.",
        icon = Icons.Outlined.AutoAwesome,
        steps = listOf(
            "글을 저장하면 상세 화면 하단에 AI 비서의 '한 줄 요약', '공감 코멘트', '성찰 질문', '핵심 키워드'가 자동으로 생성됩니다.",
            "글 내용을 수정했다면 상세 화면에서 '피드백 다시 받기'를 눌러 새로운 시각의 코멘트를 받아보세요.",
            "'AI 비서와 이어서 대화하기'를 누르면 해당 글의 맥락이 대화창으로 바로 연결됩니다."
        ),
        tip = "글이 쌓일수록 AI 비서가 이전 기록의 감정 변화를 함께 기억해 더 깊이 공감합니다."
    ),
    GuideSection(
        id = "agent_weekly",
        badge = "STEP 05",
        title = "AI 편집 비서 대화 & 주간 라이프 리포트",
        summary = "오늘의 글감 추천부터 한 주를 엮는 매거진 리포트 발행까지 한 번에 경험하세요.",
        icon = Icons.Outlined.Insights,
        steps = listOf(
            "매거진 상단 '오늘의 글감' 카드의 질문을 눌러 바로 글쓰기를 시작하거나 새로고침으로 새 질문을 받아보세요.",
            "'AI 비서' 탭에서는 글감 브레인스토밍, 감정 회고, 블로그 구성 상담을 실시간 스트리밍으로 나눌 수 있습니다.",
            "'리포트' 탭의 '이번 주 AI 라이프 리포트 발행하기'를 누르면 최근 기록을 분석해 주된 무드, 하이라이트, 다음 주 글감을 정리해 줍니다."
        ),
        tip = "주 1회 이상 글을 작성하고 리포트를 발행하면 나만의 라이프 아카이브 매거진이 완성됩니다."
    ),
    GuideSection(
        id = "pc_mobile_sync",
        badge = "STEP 06",
        title = "PC 화면 모드 & 모바일 이어쓰기",
        summary = "태블릿·데스크톱이나 PC 화면 모드에서 목록과 본문을 나란히 보고, 작성 중인 초안을 모바일과 이어 쓸 수 있습니다.",
        icon = Icons.Outlined.Computer,
        steps = listOf(
            "매거진 상단의 PC 아이콘 또는 리포트 탭의 '화면 모드'에서 자동(반응형)·모바일·PC 화면 모드를 언제든 전환할 수 있습니다.",
            "모바일이나 PC 모드에서 새 글을 작성하면 초안이 자동 저장되어 다른 화면 모드에서도 '이어서 작성하기'로 바로 열 수 있습니다.",
            "Google 계정을 연결하면 다른 기기(모바일·태블릿·PC) 간에도 글과 초안, 읽던 위치가 실시간으로 연동됩니다."
        ),
        tip = "작성 중인 초안을 PC 화면 모드에서 넓게 펼쳐 다듬고 다듬기 기능을 함께 활용해 보세요."
    ),
    GuideSection(
        id = "admin_console",
        badge = "ADMIN",
        title = "에디토리얼 관리자 콘솔 안내",
        summary = "공지 배너, 추천 글감 풀, AI 비서 편집 톤 가이드라인을 직접 설정할 수 있습니다.",
        icon = Icons.Outlined.AdminPanelSettings,
        steps = listOf(
            "리포트 탭 또는 PC 화면 좌측 메뉴의 '에디토리얼 관리자 화면'에서 매거진 운영 설정을 관리할 수 있습니다.",
            "공지 배너를 활성화하면 매거진 피드 상단에 에디토리얼 공지가 표시됩니다.",
            "추천 글감 풀과 AI 비서 편집 가이드라인을 저장하면 오늘의 글감과 AI 대화 톤에 즉시 반영됩니다."
        ),
        tip = "비로그인 로컬 모드에서도 내 기기의 공지·추천 글감·AI 톤 설정을 자유롭게 커스터마이징할 수 있습니다."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserGuideScreen(
    isAdmin: Boolean,
    onBack: () -> Unit,
    onStartWriting: () -> Unit,
    onOpenAgent: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedIds by remember { mutableStateOf(setOf("sync_auth", "write_photo")) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "라이프로그 사용 설명서",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("guide_back_button")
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            AiBadgePill(label = "USER MANUAL")
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "당신의 일상을 한 권의 매거진으로",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "라이프로그는 가벼운 기록을 AI 편집 비서와 함께 다듬고 회고하는 개인 블로그 서비스입니다. 아래 단계별 가이드를 눌러 자세한 활용법을 확인해 보세요.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onStartWriting,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("guide_start_writing_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EditNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("새 글 작성")
                                }
                                OutlinedButton(
                                    onClick = onOpenAgent,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("guide_open_agent_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Chat,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI 비서 열기")
                                }
                            }
                        }
                    }
                }

                itemsIndexed(lifelogGuideSections, key = { _, item -> item.id }) { index, section ->
                    val isExpanded = expandedIds.contains(section.id)
                    GuideAccordionCard(
                        section = section,
                        expanded = isExpanded,
                        onToggle = {
                            expandedIds = if (isExpanded) {
                                expandedIds - section.id
                            } else {
                                expandedIds + section.id
                            }
                        },
                        index = index
                    )
                }

                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }
}

@Composable
private fun GuideAccordionCard(
    section: GuideSection,
    expanded: Boolean,
    onToggle: () -> Unit,
    index: Int
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_section_${section.id}")
            .clickable(onClick = onToggle),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (expanded) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = section.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "${index + 1}. ${section.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = section.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    EditorialDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    section.steps.forEachIndexed { stepIdx, stepText ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${stepIdx + 1}.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.width(22.dp)
                            )
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = "TIP · ${section.tip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
