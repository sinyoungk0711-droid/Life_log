package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AgentMessage
import com.example.data.model.AiPhotoAnalysisResult
import com.example.data.model.AiPostFeedbackResult
import com.example.data.model.AiPostPolishResult
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.WeeklyReport
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiBlogAgentRepository {

    private val generalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            systemInstruction = content {
                text(
                    "당신은 '라이프로그(Lifelog)'의 전담 개인 블로그 편집자이자 다정한 라이프 코치입니다. " +
                        "사용자의 일상을 존중하고 섬세하게 공감하며, 과장 없이 담백하고 세련된 한국어 매거진 문체로 소통하세요."
                )
            }
        )
    }

    private val photoAnalysisModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "suggestedTitle" to Schema.string(description = "사진 분위기에 어울리는 감성적인 매거진 블로그 제목 (한국어, 40자 이내)"),
                "storyDraft" to Schema.string(description = "사진 속 장면과 감성을 바탕으로 쓴 자연스러운 1인칭 블로그 도입부/초안 (한국어, 3~5문장)"),
                "captionLine" to Schema.string(description = "사진 아래에 붙일 짧은 매거진 캡션 한 줄 (한국어)"),
                "mood" to Schema.enumeration(
                    values = BlogMood.entries.map { it.name },
                    description = "사진과 가장 잘 어울리는 기분 태그"
                ),
                "tags" to Schema.array(
                    items = Schema.string(),
                    description = "관련 해시태그 3~5개 (# 없이 단어만)"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val polishModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "polishedContent" to Schema.string(description = "원문의 진심과 사실을 유지하면서 문장 호흡과 가독성을 다듬은 한국어 블로그 본문"),
                "suggestedTitles" to Schema.array(
                    items = Schema.string(),
                    description = "서로 다른 매력의 추천 블로그 제목 3가지 (한국어)"
                ),
                "suggestedTags" to Schema.array(
                    items = Schema.string(),
                    description = "글의 핵심을 담은 추천 해시태그 5개 (# 없이)"
                ),
                "editorTip" to Schema.string(description = "편집자 AI의 간단한 한 줄 코멘트 (한국어)")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val feedbackModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "empathyComment" to Schema.string(description = "사용자의 최근 기록 맥락과 현재 글의 감정에 깊이 공감하는 개인화된 피드백 (한국어, 2~4문장)"),
                "reflectionQuestion" to Schema.string(description = "사용자가 스스로를 돌아볼 수 있게 돕는 다정한 성찰 질문 1개 (한국어)"),
                "summaryLine" to Schema.string(description = "매거진 아티클의 리드문처럼 요약한 감각적인 한 줄 (한국어, 60자 이내)"),
                "keywords" to Schema.array(
                    items = Schema.string(),
                    description = "글에서 추출한 핵심 키워드 3~5개"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val weeklyReportModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "periodSummary" to Schema.string(description = "이번 주 블로그 글 전체를 아우르는 따뜻하고 통찰력 있는 매거진 에디토리얼 요약 (한국어, 4~6문장)"),
                "dominantMood" to Schema.string(description = "이번 주를 대표하는 주된 감정 톤 (예: 평온과 감사)"),
                "topKeywords" to Schema.array(
                    items = Schema.string(),
                    description = "이번 주에 자주 등장한 핵심 키워드 4~6개"
                ),
                "highlights" to Schema.array(
                    items = Schema.string(),
                    description = "이번 주 기록에서 빛났던 하이라이트 순간 2~4개 (각 1문장)"
                ),
                "nextWeekPrompt" to Schema.string(description = "다음 주 첫 기록으로 추천하는 개인화된 글감 질문 1개")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun generateDailyPrompt(
        recentPosts: List<BlogPost>,
        dateLabel: String,
        curatedPrompts: List<String> = emptyList(),
        editorialPersonaNote: String? = null
    ): String {
        val contextLines = recentPosts.take(5).joinToString("\n") { post ->
            "- [${post.resolvedMood().labelKo}] ${post.title}: ${post.content.take(100)}"
        }
        val curatedSection = curatedPrompts
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(8)
            .joinToString("\n") { "- $it" }

        val promptText = buildString {
            appendLine("오늘은 $dateLabel 입니다.")
            if (!editorialPersonaNote.isNullOrBlank()) {
                appendLine("에디토리얼 가이드라인: $editorialPersonaNote")
            }
            if (curatedSection.isNotBlank()) {
                appendLine("운영진이 추천하는 글감 테마 참고 목록:")
                appendLine(curatedSection)
            }
            if (contextLines.isNotBlank()) {
                appendLine("사용자의 최근 일상 블로그 기록:")
                appendLine(contextLines)
                appendLine()
                appendLine("위 기록의 흐름과 분위기를 자연스럽게 이어서, 오늘 블로그에 가볍게 쓰기 좋은 개인화된 질문형 글감 1문장을 한국어로 제안해 주세요.")
            } else {
                appendLine("아직 작성된 블로그 글이 없습니다. 첫 일상 기록을 부담 없이 시작할 수 있는 따뜻하고 구체적인 질문형 글감 1문장을 한국어로 제안해 주세요.")
            }
            appendLine("따옴표나 부가 설명 없이 글감 질문 한 문장만 출력하세요.")
        }

        return runWithTimeout("오늘의 글감 생성") {
            val response = generalModel.generateContent(promptText)
            val text = response.text?.trim()?.removeSurrounding("\"")?.removeSurrounding("'")
            if (text.isNullOrBlank()) throw IllegalStateException("AI가 글감을 생성하지 못했습니다.")
            text
        }
    }

    suspend fun analyzePhotoForBlog(bitmap: Bitmap, userHint: String): AiPhotoAnalysisResult {
        return runWithTimeout("사진 분석 및 문구 생성") {
            val response = photoAnalysisModel.generateContent(
                content {
                    image(bitmap)
                    text(
                        buildString {
                            appendLine("이 사진으로 개인 라이프스타일 블로그 글을 쓰려고 합니다.")
                            if (userHint.isNotBlank()) {
                                appendLine("사용자가 덧붙인 메모: $userHint")
                            }
                            appendLine("사진 속 디테일과 빛, 분위기를 섬세하게 읽어내어 제목, 블로그 초안 문구, 캡션, 어울리는 기분, 해시태그를 JSON 스키마에 맞춰 생성해 주세요.")
                        }
                    )
                }
            )
            val json = JSONObject(response.text ?: throw IllegalStateException("사진 분석 응답이 비어 있습니다."))
            val tagsJson = json.getJSONArray("tags")
            val tags = (0 until tagsJson.length()).map { tagsJson.getString(it) }
            AiPhotoAnalysisResult(
                suggestedTitle = json.getString("suggestedTitle"),
                storyDraft = json.getString("storyDraft"),
                captionLine = json.getString("captionLine"),
                suggestedMood = BlogMood.fromRaw(json.optString("mood", BlogMood.CALM.name)),
                suggestedTags = tags
            )
        }
    }

    suspend fun polishPostAndSuggest(
        title: String,
        content: String,
        tone: String
    ): AiPostPolishResult {
        return runWithTimeout("글 다듬기 및 제목 추천") {
            val promptText = """
                다음 사용자가 작성 중인 라이프 블로그 글을 '$tone' 스타일로 자연스럽게 다듬어 주세요.
                원래 내용의 사실과 감정은 절대 왜곡하지 말고, 문장 호흡과 표현력만 정돈하세요.
                또한 서로 다른 매력의 제목 3가지와 해시태그 5개를 제안하세요.

                [현재 제목]: ${title.ifBlank { "(제목 없음)" }}
                [본문]:
                $content
            """.trimIndent()

            val response = polishModel.generateContent(promptText)
            val json = JSONObject(response.text ?: throw IllegalStateException("글 다듬기 응답이 비어 있습니다."))
            val titlesJson = json.getJSONArray("suggestedTitles")
            val tagsJson = json.getJSONArray("suggestedTags")
            AiPostPolishResult(
                polishedContent = json.getString("polishedContent"),
                suggestedTitles = (0 until titlesJson.length()).map { titlesJson.getString(it) },
                suggestedTags = (0 until tagsJson.length()).map { tagsJson.getString(it) },
                editorTip = json.getString("editorTip")
            )
        }
    }

    suspend fun generatePersonalizedFeedback(
        post: BlogPost,
        recentPosts: List<BlogPost>
    ): AiPostFeedbackResult {
        return runWithTimeout("개인화 AI 피드백 생성") {
            val otherRecent = recentPosts
                .filter { it.id != post.id }
                .take(4)
                .joinToString("\n") { "- ${it.title} (${it.resolvedMood().labelKo}): ${it.content.take(90)}" }

            val promptText = buildString {
                appendLine("사용자가 방금 작성한 라이프 블로그 글입니다.")
                appendLine("제목: ${post.title}")
                appendLine("기분: ${post.resolvedMood().labelKo}")
                appendLine("본문: ${post.content}")
                if (otherRecent.isNotBlank()) {
                    appendLine("\n참고할 사용자의 최근 다른 글들:")
                    appendLine(otherRecent)
                }
                appendLine("\n위 글을 읽고, 사용자의 맥락을 이해하는 전담 블로그 AI 비서로서 진심 어린 공감 피드백, 회고 질문, 한 줄 요약, 핵심 키워드를 JSON 스키마에 맞춰 작성해 주세요.")
            }

            val response = feedbackModel.generateContent(promptText)
            val json = JSONObject(response.text ?: throw IllegalStateException("피드백 응답이 비어 있습니다."))
            val keywordsJson = json.getJSONArray("keywords")
            AiPostFeedbackResult(
                empathyComment = json.getString("empathyComment"),
                reflectionQuestion = json.getString("reflectionQuestion"),
                summaryLine = json.getString("summaryLine"),
                keywords = (0 until keywordsJson.length()).map { keywordsJson.getString(it) }
            )
        }
    }

    suspend fun generateWeeklyReport(
        userId: String,
        posts: List<BlogPost>,
        weekLabel: String
    ): WeeklyReport {
        return runWithTimeout("주간 라이프 리포트 생성") {
            val postDigest = posts.take(14).joinToString("\n\n") { post ->
                "제목: ${post.title}\n기분: ${post.resolvedMood().labelKo}\n태그: ${post.tags.joinToString(", ")}\n내용: ${post.content.take(350)}"
            }

            val promptText = """
                기간: $weekLabel
                총 기록 수: ${posts.size}편

                [기록 모음]
                $postDigest

                위 블로그 기록들을 종합 분석하여 이번 주의 흐름, 주된 감정 톤, 반복된 키워드, 빛났던 하이라이트, 다음 주 추천 글감을 JSON 스키마에 맞춰 정리해 주세요.
            """.trimIndent()

            val response = weeklyReportModel.generateContent(promptText)
            val json = JSONObject(response.text ?: throw IllegalStateException("주간 리포트 응답이 비어 있습니다."))
            val kwJson = json.getJSONArray("topKeywords")
            val hlJson = json.getJSONArray("highlights")

            WeeklyReport(
                userId = userId,
                weekLabel = weekLabel,
                periodSummary = json.getString("periodSummary"),
                dominantMood = json.getString("dominantMood"),
                topKeywords = (0 until kwJson.length()).map { kwJson.getString(it) },
                highlights = (0 until hlJson.length()).map { hlJson.getString(it) },
                nextWeekPrompt = json.getString("nextWeekPrompt"),
                postCount = posts.size.toLong()
            )
        }
    }

    fun streamAgentReply(
        userMessage: String,
        history: List<AgentMessage>,
        recentPosts: List<BlogPost>,
        editorialPersonaNote: String? = null
    ): Flow<String> = flow {
        val recentContext = recentPosts.take(6).joinToString("\n") { post ->
            "- [${post.resolvedMood().labelKo}] ${post.title}: ${post.content.take(140)}"
        }

        val personaDirective = editorialPersonaNote
            ?.takeIf { it.isNotBlank() }
            ?.let { "\n\n[에디토리얼 가이드라인]\n$it" }
            .orEmpty()

        val systemContext = if (recentContext.isNotBlank()) {
            "사용자 블로그 최근 기록 요약:\n$recentContext$personaDirective\n\n위 기록을 자연스럽게 기억하고 연결하여, 블로그 기획·글감·감정 회고에 대해 맞춤형으로 답하세요."
        } else {
            "사용자는 아직 첫 글을 작성하지 않았습니다.$personaDirective\n부담 없이 일상을 기록하고 블로그를 시작하도록 다정하게 도와주세요."
        }

        val chatHistory = buildList {
            add(content("user") { text("[시스템 컨텍스트]\n$systemContext") })
            add(content("model") { text("네, 사용자의 최근 블로그 맥락을 잘 파악했습니다. 무엇이든 편하게 이야기해 주세요.") })
            history.takeLast(10).forEach { msg ->
                val role = if (msg.role == "assistant") "model" else "user"
                add(content(role) { text(msg.text) })
            }
        }

        val chat = generalModel.startChat(history = chatHistory)
        val accumulated = StringBuilder()

        try {
            withTimeout(AI_TIMEOUT_MS) {
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("AI 비서 응답이 비어 있습니다.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Agent chat streaming timed out", e)
            throw IllegalStateException("AI 비서 응답 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Agent chat streaming failed", e)
            throw e
        }
    }

    private suspend fun <T> runWithTimeout(label: String, block: suspend () -> T): T {
        return try {
            withTimeout(AI_TIMEOUT_MS) { block() }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$label timed out", e)
            throw IllegalStateException("$label 요청 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$label failed", e)
            throw e
        }
    }

    private companion object {
        const val TAG = "AiBlogAgentRepo"
        const val MODEL_FLASH = "gemini-3.8-flash"
        const val AI_TIMEOUT_MS = 60_000L
    }
}
