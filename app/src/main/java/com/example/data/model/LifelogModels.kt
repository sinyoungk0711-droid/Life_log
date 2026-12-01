package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BlogMood(val labelKo: String, val subtitleKo: String) {
    CALM("평온", "차분하고 고요한 하루"),
    GRATEFUL("감사", "따뜻한 마음을 느낀 날"),
    EXCITED("설렘", "기대와 활기가 가득한 순간"),
    TIRED("여운/휴식", "잠시 숨을 고르고 싶은 날"),
    INSPIRED("영감", "새로운 아이디어가 떠오른 날"),
    REFLECTIVE("사색", "스스로를 깊이 돌아본 시간");

    companion object {
        fun fromRaw(raw: String?): BlogMood {
            return entries.firstOrNull { it.name == raw } ?: CALM
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val dailyPromptCache: String? = null,
    val dailyPromptDate: String? = null,
    val activeDraftTitle: String? = null,
    val activeDraftContent: String? = null,
    val activeDraftMood: String? = null,
    val activeDraftTags: List<String>? = null,
    val activeDraftPrompt: String? = null,
    val activeDraftSourceMode: String? = null,
    val lastViewedPostId: String? = null,
    val lastSyncedDeviceLabel: String? = null,
    @ServerTimestamp val lastSyncAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasActiveCloudDraft(): Boolean =
        !activeDraftTitle.isNullOrBlank() || !activeDraftContent.isNullOrBlank()
}

@Keep
@IgnoreExtraProperties
data class BlogPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val mood: String = BlogMood.CALM.name,
    val tags: List<String> = emptyList(),
    val coverImageBase64: String? = null,
    val promptUsed: String? = null,
    val aiEmpathyComment: String? = null,
    val aiReflectionQuestion: String? = null,
    val aiSummaryLine: String? = null,
    val aiKeywords: List<String>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMood(): BlogMood = BlogMood.fromRaw(mood)
}

@Keep
@IgnoreExtraProperties
data class WeeklyReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekLabel: String = "",
    val periodSummary: String = "",
    val dominantMood: String = BlogMood.CALM.labelKo,
    val topKeywords: List<String> = emptyList(),
    val highlights: List<String> = emptyList(),
    val nextWeekPrompt: String = "",
    val postCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EditorialConfig(
    @DocumentId val id: String = "",
    val noticeActive: Boolean = false,
    val noticeTitle: String = "",
    val noticeBody: String = "",
    val defaultPromptPool: List<String> = emptyList(),
    val agentPersonaNote: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val note: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiPostPolishResult(
    val polishedContent: String,
    val suggestedTitles: List<String>,
    val suggestedTags: List<String>,
    val editorTip: String
)

data class AiPhotoAnalysisResult(
    val suggestedTitle: String,
    val storyDraft: String,
    val captionLine: String,
    val suggestedMood: BlogMood,
    val suggestedTags: List<String>
)

data class AiPostFeedbackResult(
    val empathyComment: String,
    val reflectionQuestion: String,
    val summaryLine: String,
    val keywords: List<String>
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiActionState<out T> {
    data object Idle : AiActionState<Nothing>
    data object Loading : AiActionState<Nothing>
    data class Success<T>(val data: T) : AiActionState<T>
    data class Error(val message: String) : AiActionState<Nothing>
}
