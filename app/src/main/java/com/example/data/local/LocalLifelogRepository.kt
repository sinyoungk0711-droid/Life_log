package com.example.data.local

import com.example.data.model.AdminMember
import com.example.data.model.AgentMessage
import com.example.data.model.AiPostFeedbackResult
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.EditorialConfig
import com.example.data.model.UserProfile
import com.example.data.model.WeeklyReport
import com.example.data.repository.LifelogStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalLifelogRepository(
    private val dao: LifelogDao
) : LifelogStore {

    override fun observeProfile(userId: String): Flow<UserProfile?> =
        dao.observeProfile(userId).map { it?.toDomain() }

    override suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        val existing = dao.getProfile(userId)
        val cleanName = displayName.trim().ifBlank { "라이프로그 작가" }.take(80)
        if (existing == null) {
            dao.upsertProfile(
                LocalProfileEntity(
                    userId = userId,
                    displayName = cleanName,
                    email = email?.trim()?.take(120),
                    lastSyncedDeviceLabel = "기기 내 로컬 저장",
                    lastSyncAtMs = now,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
        } else {
            dao.upsertProfile(
                existing.copy(
                    displayName = cleanName,
                    updatedAtMs = now
                )
            )
        }
    }

    override suspend fun saveDailyPromptCache(
        userId: String,
        prompt: String,
        dateStr: String
    ): Result<Unit> = runCatchingSafe {
        val cleanPrompt = prompt.trim().take(500)
        require(cleanPrompt.isNotEmpty()) { "글감이 비어 있습니다." }
        val now = System.currentTimeMillis()
        val existing = dao.getProfile(userId) ?: LocalProfileEntity(
            userId = userId,
            displayName = "라이프로그 작가",
            createdAtMs = now,
            updatedAtMs = now
        )
        dao.upsertProfile(
            existing.copy(
                dailyPromptCache = cleanPrompt,
                dailyPromptDate = dateStr.trim().take(20),
                updatedAtMs = now
            )
        )
    }

    override suspend fun saveCloudDraft(
        userId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        promptUsed: String?,
        sourceMode: String
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        val cleanMode = if (sourceMode == "PC") "PC" else "MOBILE"
        val deviceLabel = if (cleanMode == "PC") "PC 화면 모드 (로컬)" else "모바일 모드 (로컬)"
        val cleanTags = tags
            .map { it.trim().removePrefix("#").take(40) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        val existing = dao.getProfile(userId) ?: LocalProfileEntity(
            userId = userId,
            displayName = "라이프로그 작가",
            createdAtMs = now,
            updatedAtMs = now
        )
        dao.upsertProfile(
            existing.copy(
                activeDraftTitle = title.trim().take(120),
                activeDraftContent = content.trim().take(10000),
                activeDraftMood = mood.name,
                activeDraftTagsJson = encodeStringList(cleanTags),
                activeDraftPrompt = promptUsed?.trim()?.take(300)?.takeIf { it.isNotBlank() },
                activeDraftSourceMode = cleanMode,
                lastSyncedDeviceLabel = deviceLabel,
                lastSyncAtMs = now,
                updatedAtMs = now
            )
        )
    }

    override suspend fun clearCloudDraft(userId: String): Result<Unit> = runCatchingSafe {
        val existing = dao.getProfile(userId) ?: return@runCatchingSafe
        val now = System.currentTimeMillis()
        dao.upsertProfile(
            existing.copy(
                activeDraftTitle = null,
                activeDraftContent = null,
                activeDraftMood = null,
                activeDraftTagsJson = null,
                activeDraftPrompt = null,
                activeDraftSourceMode = null,
                lastSyncAtMs = now,
                updatedAtMs = now
            )
        )
    }

    override suspend fun updateLastViewedPost(
        userId: String,
        postId: String,
        sourceMode: String
    ): Result<Unit> = runCatchingSafe {
        val cleanPostId = postId.trim().take(128)
        require(cleanPostId.isNotBlank()) { "문서 ID가 비어 있습니다." }
        val now = System.currentTimeMillis()
        val deviceLabel = if (sourceMode == "PC") "PC 화면 모드 (로컬)" else "모바일 모드 (로컬)"
        val existing = dao.getProfile(userId) ?: LocalProfileEntity(
            userId = userId,
            displayName = "라이프로그 작가",
            createdAtMs = now,
            updatedAtMs = now
        )
        dao.upsertProfile(
            existing.copy(
                lastViewedPostId = cleanPostId,
                lastSyncedDeviceLabel = deviceLabel,
                lastSyncAtMs = now,
                updatedAtMs = now
            )
        )
    }

    override fun observePosts(userId: String): Flow<List<BlogPost>> =
        dao.observePosts(userId).map { list -> list.map { it.toDomain() } }

    override suspend fun createPost(
        userId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        coverImageBase64: String?,
        promptUsed: String?
    ): Result<String> = runCatchingSafe {
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(10000)
        require(cleanTitle.isNotBlank()) { "제목을 입력해 주세요." }
        require(cleanContent.isNotBlank()) { "본문을 입력해 주세요." }

        val cleanTags = tags
            .map { it.trim().removePrefix("#").take(40) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertPost(
            LocalBlogPostEntity(
                id = id,
                userId = userId,
                title = cleanTitle,
                content = cleanContent,
                mood = mood.name,
                tagsJson = encodeStringList(cleanTags),
                coverImageBase64 = coverImageBase64?.take(250_000)?.takeIf { it.isNotBlank() },
                promptUsed = promptUsed?.trim()?.take(300)?.takeIf { it.isNotBlank() },
                createdAtMs = now,
                updatedAtMs = now
            )
        )
        id
    }

    override suspend fun updatePost(
        userId: String,
        postId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        coverImageBase64: String?,
        promptUsed: String?
    ): Result<Unit> = runCatchingSafe {
        val existing = dao.getPost(userId, postId)
            ?: throw IllegalStateException("수정할 글을 찾을 수 없습니다.")
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(10000)
        require(cleanTitle.isNotBlank()) { "제목을 입력해 주세요." }
        require(cleanContent.isNotBlank()) { "본문을 입력해 주세요." }

        val cleanTags = tags
            .map { it.trim().removePrefix("#").take(40) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)

        dao.upsertPost(
            existing.copy(
                title = cleanTitle,
                content = cleanContent,
                mood = mood.name,
                tagsJson = encodeStringList(cleanTags),
                coverImageBase64 = coverImageBase64?.take(250_000)?.takeIf { it.isNotBlank() },
                promptUsed = promptUsed?.trim()?.take(300)?.takeIf { it.isNotBlank() },
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun attachAiFeedback(
        userId: String,
        postId: String,
        feedback: AiPostFeedbackResult
    ): Result<Unit> = runCatchingSafe {
        val existing = dao.getPost(userId, postId)
            ?: throw IllegalStateException("피드백을 연결할 글을 찾을 수 없습니다.")
        val cleanKeywords = feedback.keywords
            .map { it.trim().removePrefix("#").take(40) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)
        dao.upsertPost(
            existing.copy(
                aiEmpathyComment = feedback.empathyComment.trim().take(1500),
                aiReflectionQuestion = feedback.reflectionQuestion.trim().take(500),
                aiSummaryLine = feedback.summaryLine.trim().take(300),
                aiKeywordsJson = encodeStringList(cleanKeywords),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deletePost(userId: String, postId: String): Result<Unit> = runCatchingSafe {
        require(postId.isNotBlank()) { "삭제할 글이 없습니다." }
        dao.deletePost(userId, postId)
    }

    override fun observeWeeklyReports(userId: String): Flow<List<WeeklyReport>> =
        dao.observeWeeklyReports(userId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveWeeklyReport(userId: String, report: WeeklyReport): Result<Unit> =
        runCatchingSafe {
            val now = System.currentTimeMillis()
            dao.upsertWeeklyReport(
                LocalWeeklyReportEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    weekLabel = report.weekLabel.trim().ifBlank { "주간 라이프 리포트" }.take(60),
                    periodSummary = report.periodSummary.trim().ifBlank { "이번 주 기록 요약" }.take(3000),
                    dominantMood = report.dominantMood.trim().ifBlank { BlogMood.CALM.labelKo }.take(40),
                    topKeywordsJson = encodeStringList(
                        report.topKeywords.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(10)
                    ),
                    highlightsJson = encodeStringList(
                        report.highlights.map { it.trim().take(200) }.filter { it.isNotBlank() }.take(8)
                    ),
                    nextWeekPrompt = report.nextWeekPrompt.trim().ifBlank { "다음 주를 위한 작은 질문" }.take(500),
                    postCount = report.postCount.coerceIn(0L, 1000L),
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
        }

    override fun observeAgentMessages(userId: String): Flow<List<AgentMessage>> =
        dao.observeAgentMessages(userId).map { list -> list.map { it.toDomain() } }

    override suspend fun addAgentMessage(
        userId: String,
        role: String,
        text: String
    ): Result<Unit> = runCatchingSafe {
        val cleanText = text.trim().take(5000)
        require(cleanText.isNotBlank()) { "메시지가 비어 있습니다." }
        dao.insertAgentMessage(
            LocalAgentMessageEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                role = if (role == "assistant") "assistant" else "user",
                text = cleanText,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun clearAgentMessages(userId: String): Result<Unit> = runCatchingSafe {
        dao.clearAgentMessages(userId)
    }

    override fun observeEditorialConfig(): Flow<EditorialConfig?> =
        dao.observeEditorialConfig().map { it?.toDomain() }

    override suspend fun saveEditorialConfig(
        userId: String,
        noticeActive: Boolean,
        noticeTitle: String,
        noticeBody: String,
        defaultPromptPool: List<String>,
        agentPersonaNote: String
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        val existing = dao.getEditorialConfig()
        val cleanPool = defaultPromptPool
            .map { it.trim().take(200) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
        dao.upsertEditorialConfig(
            LocalEditorialConfigEntity(
                id = "editorial",
                noticeActive = noticeActive,
                noticeTitle = noticeTitle.trim().take(80),
                noticeBody = noticeBody.trim().take(300),
                defaultPromptPoolJson = encodeStringList(cleanPool),
                agentPersonaNote = agentPersonaNote.trim().take(400),
                updatedBy = userId,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        )
    }

    // Local guest mode enables device-local editorial management immediately without sign-in.
    override fun observeAdminAccess(
        userId: String,
        email: String?,
        emailVerified: Boolean
    ): Flow<Boolean> = flowOf(true)

    override fun observeAdmins(): Flow<List<AdminMember>> = flowOf(emptyList())

    override suspend fun addAdminMember(
        addedByUid: String,
        targetUid: String,
        email: String,
        note: String
    ): Result<Unit> = Result.failure(
        IllegalStateException("팀 관리자 위임은 Google 계정 로그인 후 사용할 수 있습니다.")
    )

    override suspend fun removeAdminMember(
        addedByUid: String,
        targetUid: String
    ): Result<Unit> = Result.failure(
        IllegalStateException("팀 관리자 관리는 Google 계정 로그인 후 사용할 수 있습니다.")
    )

    private inline fun <T> runCatchingSafe(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        const val LOCAL_GUEST_USER_ID = "local_guest"
    }
}
