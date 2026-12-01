package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AdminMember
import com.example.data.model.AgentMessage
import com.example.data.model.AiPostFeedbackResult
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.EditorialConfig
import com.example.data.model.UserProfile
import com.example.data.model.WeeklyReport
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BlogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : LifelogStore {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireMatchedUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Google 로그인이 필요합니다.")
        check(uid == expectedUserId) { "사용자 세션이 변경되었습니다. 다시 시도해 주세요." }
        return uid
    }

    override fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        requireMatchedUserId(userId)
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, userId, OperationType.GET, docRef.path)
                }
        )
    }

    override suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireMatchedUserId(userId)
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            val cleanName = displayName.trim().ifBlank { "라이프로그 작가" }.take(80)
            val cleanEmail = email?.trim()?.take(120)?.takeIf { it.isNotBlank() }

            if (!snapshot.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to userId,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail != null) payload["email"] = cleanEmail
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail != null) updates["email"] = cleanEmail
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveDailyPromptCache(
        userId: String,
        prompt: String,
        dateStr: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireMatchedUserId(userId)
            val cleanPrompt = prompt.trim().take(500)
            val cleanDate = dateStr.trim().take(20)
            require(cleanPrompt.isNotEmpty()) { "글감이 비어 있습니다." }
            db.collection("users").document(userId).update(
                mapOf(
                    "dailyPromptCache" to cleanPrompt,
                    "dailyPromptDate" to cleanDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveCloudDraft(
        userId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        promptUsed: String?,
        sourceMode: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireMatchedUserId(userId)
            val cleanTitle = title.trim().take(120)
            val cleanContent = content.trim().take(10000)
            val cleanTags = tags
                .map { it.trim().removePrefix("#").take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)
            val cleanSourceMode = if (sourceMode == "PC") "PC" else "MOBILE"
            val deviceLabel = if (cleanSourceMode == "PC") "PC 워크스페이스" else "모바일 앱"
            val cleanPrompt = promptUsed?.trim()?.take(300)?.takeIf { it.isNotBlank() }

            val updates = mapOf(
                "activeDraftTitle" to cleanTitle,
                "activeDraftContent" to cleanContent,
                "activeDraftMood" to mood.name,
                "activeDraftTags" to cleanTags,
                "activeDraftPrompt" to (cleanPrompt ?: FieldValue.delete()),
                "activeDraftSourceMode" to cleanSourceMode,
                "lastSyncedDeviceLabel" to deviceLabel,
                "lastSyncAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearCloudDraft(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireMatchedUserId(userId)
            db.collection("users").document(userId).update(
                mapOf(
                    "activeDraftTitle" to FieldValue.delete(),
                    "activeDraftContent" to FieldValue.delete(),
                    "activeDraftMood" to FieldValue.delete(),
                    "activeDraftTags" to FieldValue.delete(),
                    "activeDraftPrompt" to FieldValue.delete(),
                    "activeDraftSourceMode" to FieldValue.delete(),
                    "lastSyncAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateLastViewedPost(
        userId: String,
        postId: String,
        sourceMode: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireMatchedUserId(userId)
            val cleanPostId = postId.trim().take(128)
            require(cleanPostId.isNotBlank()) { "문서 ID가 비어 있습니다." }
            val deviceLabel = if (sourceMode == "PC") "PC 워크스페이스" else "모바일 앱"
            db.collection("users").document(userId).update(
                mapOf(
                    "lastViewedPostId" to cleanPostId,
                    "lastSyncedDeviceLabel" to deviceLabel,
                    "lastSyncAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observePosts(userId: String): Flow<List<BlogPost>> = flow {
        requireMatchedUserId(userId)
        val path = "users/$userId/posts"
        emitAll(
            db.collection("users").document(userId).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BlogPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, userId, OperationType.LIST, path)
                }
        )
    }

    fun observePost(userId: String, postId: String): Flow<BlogPost?> = flow {
        requireMatchedUserId(userId)
        val docRef = db.collection("users").document(userId).collection("posts").document(postId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BlogPost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, userId, OperationType.GET, docRef.path)
                }
        )
    }

    override suspend fun createPost(
        userId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        coverImageBase64: String?,
        promptUsed: String?
    ): Result<String> {
        var path = "users/$userId/posts"
        return try {
            requireMatchedUserId(userId)
            val cleanTitle = title.trim().take(120)
            val cleanContent = content.trim().take(10000)
            require(cleanTitle.isNotBlank()) { "제목을 입력해 주세요." }
            require(cleanContent.isNotBlank()) { "본문을 입력해 주세요." }

            val cleanTags = tags
                .map { it.trim().removePrefix("#").take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)

            val docRef = db.collection("users").document(userId).collection("posts").document()
            path = docRef.path

            val payload = buildMap<String, Any> {
                put("userId", userId)
                put("title", cleanTitle)
                put("content", cleanContent)
                put("mood", mood.name)
                put("tags", cleanTags)
                coverImageBase64?.take(250_000)?.takeIf { it.isNotBlank() }?.let {
                    put("coverImageBase64", it)
                }
                promptUsed?.trim()?.take(300)?.takeIf { it.isNotBlank() }?.let {
                    put("promptUsed", it)
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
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
    ): Result<Unit> {
        val path = "users/$userId/posts/$postId"
        return try {
            requireMatchedUserId(userId)
            require(postId.isNotBlank()) { "문서 ID가 유효하지 않습니다." }
            val cleanTitle = title.trim().take(120)
            val cleanContent = content.trim().take(10000)
            require(cleanTitle.isNotBlank()) { "제목을 입력해 주세요." }
            require(cleanContent.isNotBlank()) { "본문을 입력해 주세요." }

            val cleanTags = tags
                .map { it.trim().removePrefix("#").take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)

            val docRef = db.collection("users").document(userId).collection("posts").document(postId)
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "content" to cleanContent,
                "mood" to mood.name,
                "tags" to cleanTags,
                "coverImageBase64" to (coverImageBase64?.take(250_000)?.takeIf { it.isNotBlank() }
                    ?: FieldValue.delete()),
                "promptUsed" to (promptUsed?.trim()?.take(300)?.takeIf { it.isNotBlank() }
                    ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun attachAiFeedback(
        userId: String,
        postId: String,
        feedback: AiPostFeedbackResult
    ): Result<Unit> {
        val path = "users/$userId/posts/$postId"
        return try {
            requireMatchedUserId(userId)
            require(postId.isNotBlank()) { "문서 ID가 유효하지 않습니다." }

            val cleanKeywords = feedback.keywords
                .map { it.trim().removePrefix("#").take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(8)

            val docRef = db.collection("users").document(userId).collection("posts").document(postId)
            docRef.update(
                mapOf(
                    "aiEmpathyComment" to feedback.empathyComment.trim().take(1500),
                    "aiReflectionQuestion" to feedback.reflectionQuestion.trim().take(500),
                    "aiSummaryLine" to feedback.summaryLine.trim().take(300),
                    "aiKeywords" to cleanKeywords,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deletePost(userId: String, postId: String): Result<Unit> {
        val path = "users/$userId/posts/$postId"
        return try {
            requireMatchedUserId(userId)
            require(postId.isNotBlank()) { "삭제할 글이 없습니다." }
            db.collection("users").document(userId).collection("posts").document(postId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeWeeklyReports(userId: String): Flow<List<WeeklyReport>> = flow {
        requireMatchedUserId(userId)
        val path = "users/$userId/weeklyReports"
        emitAll(
            db.collection("users").document(userId).collection("weeklyReports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WeeklyReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, userId, OperationType.LIST, path)
                }
        )
    }

    override suspend fun saveWeeklyReport(userId: String, report: WeeklyReport): Result<Unit> {
        var path = "users/$userId/weeklyReports"
        return try {
            requireMatchedUserId(userId)
            val docRef = db.collection("users").document(userId).collection("weeklyReports").document()
            path = docRef.path

            val payload = mapOf(
                "userId" to userId,
                "weekLabel" to report.weekLabel.trim().ifBlank { "주간 라이프 리포트" }.take(60),
                "periodSummary" to report.periodSummary.trim().ifBlank { "이번 주 기록 요약" }.take(3000),
                "dominantMood" to report.dominantMood.trim().ifBlank { BlogMood.CALM.labelKo }.take(40),
                "topKeywords" to report.topKeywords.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(10),
                "highlights" to report.highlights.map { it.trim().take(200) }.filter { it.isNotBlank() }.take(8),
                "nextWeekPrompt" to report.nextWeekPrompt.trim().ifBlank { "다음 주를 위한 작은 질문" }.take(500),
                "postCount" to report.postCount.coerceIn(0L, 1000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override fun observeAgentMessages(userId: String): Flow<List<AgentMessage>> = flow {
        requireMatchedUserId(userId)
        val path = "users/$userId/agentMessages"
        emitAll(
            db.collection("users").document(userId).collection("agentMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AgentMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, userId, OperationType.LIST, path)
                }
        )
    }

    override suspend fun addAgentMessage(userId: String, role: String, text: String): Result<Unit> {
        var path = "users/$userId/agentMessages"
        return try {
            requireMatchedUserId(userId)
            val cleanRole = if (role == "assistant") "assistant" else "user"
            val cleanText = text.trim().take(5000)
            require(cleanText.isNotBlank()) { "메시지가 비어 있습니다." }

            val docRef = db.collection("users").document(userId).collection("agentMessages").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to userId,
                "role" to cleanRole,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearAgentMessages(userId: String): Result<Unit> {
        val path = "users/$userId/agentMessages"
        return try {
            requireMatchedUserId(userId)
            val snapshot = db.collection("users").document(userId).collection("agentMessages")
                .get()
                .await()
            val batch = db.batch()
            snapshot.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeEditorialConfig(): Flow<EditorialConfig?> = flow {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Google 로그인이 필요합니다.")
        val docRef = db.collection("appConfig").document("editorial")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            EditorialConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, uid, OperationType.GET, docRef.path)
                }
        )
    }

    override suspend fun saveEditorialConfig(
        userId: String,
        noticeActive: Boolean,
        noticeTitle: String,
        noticeBody: String,
        defaultPromptPool: List<String>,
        agentPersonaNote: String
    ): Result<Unit> {
        val path = "appConfig/editorial"
        return try {
            requireMatchedUserId(userId)
            val docRef = db.collection("appConfig").document("editorial")
            val existingSnap = docRef.get().await()
            val cleanTitle = noticeTitle.trim().take(80)
            val cleanBody = noticeBody.trim().take(300)
            val cleanPool = defaultPromptPool
                .map { it.trim().take(200) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(12)
            val cleanPersona = agentPersonaNote.trim().take(400)

            if (!existingSnap.exists()) {
                docRef.set(
                    mapOf(
                        "noticeActive" to noticeActive,
                        "noticeTitle" to cleanTitle,
                        "noticeBody" to cleanBody,
                        "defaultPromptPool" to cleanPool,
                        "agentPersonaNote" to cleanPersona,
                        "updatedBy" to userId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "noticeActive" to noticeActive,
                        "noticeTitle" to cleanTitle,
                        "noticeBody" to cleanBody,
                        "defaultPromptPool" to cleanPool,
                        "agentPersonaNote" to cleanPersona,
                        "updatedBy" to userId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeAdminAccess(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean> = flow {
        requireMatchedUserId(userId)
        val isBootstrapAdmin = emailVerified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
        if (isBootstrapAdmin) {
            emit(true)
            return@flow
        }
        val docRef = db.collection("admins").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    rethrowIfPureCancellation(error, userId, OperationType.GET, docRef.path)
                }
        )
    }

    override fun observeAdmins(): Flow<List<AdminMember>> = flow {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Google 로그인이 필요합니다.")
        val path = "admins"
        emitAll(
            db.collection("admins")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowIfPureCancellation(error, uid, OperationType.LIST, path)
                }
        )
    }

    override suspend fun addAdminMember(
        addedByUid: String,
        targetUid: String,
        email: String,
        note: String
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "admins/$cleanUid"
        return try {
            requireMatchedUserId(addedByUid)
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "유효한 Firebase UID 형식이 아닙니다."
            }
            val cleanEmail = email.trim().take(120)
            require(cleanEmail.length >= 3 && cleanEmail.contains("@")) {
                "올바른 이메일 주소를 입력해 주세요."
            }
            val cleanNote = note.trim().take(120)

            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "uid" to cleanUid,
                    "email" to cleanEmail,
                    "note" to cleanNote,
                    "addedBy" to addedByUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun removeAdminMember(addedByUid: String, targetUid: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "admins/$cleanUid"
        return try {
            requireMatchedUserId(addedByUid)
            require(cleanUid.isNotBlank() && cleanUid != addedByUid) {
                "본인 관리자 권한은 해제할 수 없습니다."
            }
            db.collection("admins").document(cleanUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun rethrowIfPureCancellation(
        error: Throwable,
        userId: String,
        operationType: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "sinyoung.k0711@gmail.com"
    }
}
