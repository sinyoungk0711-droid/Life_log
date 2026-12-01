package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AgentMessage
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.EditorialConfig
import com.example.data.model.UserProfile
import com.example.data.model.WeeklyReport
import com.google.firebase.Timestamp
import org.json.JSONArray
import java.util.Date

@Entity(tableName = "local_profiles")
data class LocalProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val email: String? = null,
    val dailyPromptCache: String? = null,
    val dailyPromptDate: String? = null,
    val activeDraftTitle: String? = null,
    val activeDraftContent: String? = null,
    val activeDraftMood: String? = null,
    val activeDraftTagsJson: String? = null,
    val activeDraftPrompt: String? = null,
    val activeDraftSourceMode: String? = null,
    val lastViewedPostId: String? = null,
    val lastSyncedDeviceLabel: String? = null,
    val lastSyncAtMs: Long? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_posts")
data class LocalBlogPostEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val content: String,
    val mood: String,
    val tagsJson: String,
    val coverImageBase64: String? = null,
    val promptUsed: String? = null,
    val aiEmpathyComment: String? = null,
    val aiReflectionQuestion: String? = null,
    val aiSummaryLine: String? = null,
    val aiKeywordsJson: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_weekly_reports")
data class LocalWeeklyReportEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val weekLabel: String,
    val periodSummary: String,
    val dominantMood: String,
    val topKeywordsJson: String,
    val highlightsJson: String,
    val nextWeekPrompt: String,
    val postCount: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "local_agent_messages")
data class LocalAgentMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val role: String,
    val text: String,
    val createdAtMs: Long
)

@Entity(tableName = "local_editorial_config")
data class LocalEditorialConfigEntity(
    @PrimaryKey val id: String = "editorial",
    val noticeActive: Boolean,
    val noticeTitle: String,
    val noticeBody: String,
    val defaultPromptPoolJson: String,
    val agentPersonaNote: String,
    val updatedBy: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

internal fun encodeStringList(items: List<String>): String {
    val array = JSONArray()
    items.forEach { array.put(it) }
    return array.toString()
}

internal fun decodeStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

internal fun Long?.toFirebaseTimestamp(): Timestamp? =
    this?.let { Timestamp(Date(it)) }

internal fun LocalProfileEntity.toDomain(): UserProfile = UserProfile(
    id = userId,
    userId = userId,
    displayName = displayName,
    email = email,
    dailyPromptCache = dailyPromptCache,
    dailyPromptDate = dailyPromptDate,
    activeDraftTitle = activeDraftTitle,
    activeDraftContent = activeDraftContent,
    activeDraftMood = activeDraftMood,
    activeDraftTags = activeDraftTagsJson?.let(::decodeStringList),
    activeDraftPrompt = activeDraftPrompt,
    activeDraftSourceMode = activeDraftSourceMode,
    lastViewedPostId = lastViewedPostId,
    lastSyncedDeviceLabel = lastSyncedDeviceLabel,
    lastSyncAt = lastSyncAtMs.toFirebaseTimestamp(),
    createdAt = createdAtMs.toFirebaseTimestamp(),
    updatedAt = updatedAtMs.toFirebaseTimestamp()
)

internal fun LocalBlogPostEntity.toDomain(): BlogPost = BlogPost(
    id = id,
    userId = userId,
    title = title,
    content = content,
    mood = BlogMood.fromRaw(mood).name,
    tags = decodeStringList(tagsJson),
    coverImageBase64 = coverImageBase64,
    promptUsed = promptUsed,
    aiEmpathyComment = aiEmpathyComment,
    aiReflectionQuestion = aiReflectionQuestion,
    aiSummaryLine = aiSummaryLine,
    aiKeywords = aiKeywordsJson?.let(::decodeStringList),
    createdAt = createdAtMs.toFirebaseTimestamp(),
    updatedAt = updatedAtMs.toFirebaseTimestamp()
)

internal fun LocalWeeklyReportEntity.toDomain(): WeeklyReport = WeeklyReport(
    id = id,
    userId = userId,
    weekLabel = weekLabel,
    periodSummary = periodSummary,
    dominantMood = dominantMood,
    topKeywords = decodeStringList(topKeywordsJson),
    highlights = decodeStringList(highlightsJson),
    nextWeekPrompt = nextWeekPrompt,
    postCount = postCount,
    createdAt = createdAtMs.toFirebaseTimestamp(),
    updatedAt = updatedAtMs.toFirebaseTimestamp()
)

internal fun LocalAgentMessageEntity.toDomain(): AgentMessage = AgentMessage(
    id = id,
    userId = userId,
    role = role,
    text = text,
    createdAt = createdAtMs.toFirebaseTimestamp()
)

internal fun LocalEditorialConfigEntity.toDomain(): EditorialConfig = EditorialConfig(
    id = id,
    noticeActive = noticeActive,
    noticeTitle = noticeTitle,
    noticeBody = noticeBody,
    defaultPromptPool = decodeStringList(defaultPromptPoolJson),
    agentPersonaNote = agentPersonaNote,
    updatedBy = updatedBy,
    createdAt = createdAtMs.toFirebaseTimestamp(),
    updatedAt = updatedAtMs.toFirebaseTimestamp()
)
