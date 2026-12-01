package com.example.data.repository

import com.example.data.model.AdminMember
import com.example.data.model.AgentMessage
import com.example.data.model.AiPostFeedbackResult
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.EditorialConfig
import com.example.data.model.UserProfile
import com.example.data.model.WeeklyReport
import kotlinx.coroutines.flow.Flow

interface LifelogStore {
    fun observeProfile(userId: String): Flow<UserProfile?>

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit>

    suspend fun saveDailyPromptCache(
        userId: String,
        prompt: String,
        dateStr: String
    ): Result<Unit>

    suspend fun saveCloudDraft(
        userId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        promptUsed: String?,
        sourceMode: String
    ): Result<Unit>

    suspend fun clearCloudDraft(userId: String): Result<Unit>

    suspend fun updateLastViewedPost(
        userId: String,
        postId: String,
        sourceMode: String
    ): Result<Unit>

    fun observePosts(userId: String): Flow<List<BlogPost>>

    suspend fun createPost(
        userId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        coverImageBase64: String? = null,
        promptUsed: String? = null
    ): Result<String>

    suspend fun updatePost(
        userId: String,
        postId: String,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        coverImageBase64: String?,
        promptUsed: String?
    ): Result<Unit>

    suspend fun attachAiFeedback(
        userId: String,
        postId: String,
        feedback: AiPostFeedbackResult
    ): Result<Unit>

    suspend fun deletePost(userId: String, postId: String): Result<Unit>

    fun observeWeeklyReports(userId: String): Flow<List<WeeklyReport>>

    suspend fun saveWeeklyReport(userId: String, report: WeeklyReport): Result<Unit>

    fun observeAgentMessages(userId: String): Flow<List<AgentMessage>>

    suspend fun addAgentMessage(userId: String, role: String, text: String): Result<Unit>

    suspend fun clearAgentMessages(userId: String): Result<Unit>

    fun observeEditorialConfig(): Flow<EditorialConfig?>

    suspend fun saveEditorialConfig(
        userId: String,
        noticeActive: Boolean,
        noticeTitle: String,
        noticeBody: String,
        defaultPromptPool: List<String>,
        agentPersonaNote: String
    ): Result<Unit>

    fun observeAdminAccess(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean>

    fun observeAdmins(): Flow<List<AdminMember>>

    suspend fun addAdminMember(
        addedByUid: String,
        targetUid: String,
        email: String,
        note: String
    ): Result<Unit>

    suspend fun removeAdminMember(addedByUid: String, targetUid: String): Result<Unit>
}
