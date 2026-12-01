package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminMember
import com.example.data.model.AiActionState
import com.example.data.model.AiPhotoAnalysisResult
import com.example.data.model.AiPostPolishResult
import com.example.data.model.BlogMood
import com.example.data.model.BlogPost
import com.example.data.model.EditorialConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WeeklyReport
import com.example.data.repository.AiBlogAgentRepository
import com.example.data.repository.BlogRepository
import com.example.data.repository.LifelogStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class BlogViewModel(
    private val blogRepository: LifelogStore,
    private val aiRepository: AiBlogAgentRepository,
    private val currentUserId: String,
    private val displayName: String,
    private val email: String?,
    private val emailVerified: Boolean = false
) : ViewModel() {

    val isAdmin: StateFlow<Boolean> =
        blogRepository.observeAdminAccess(currentUserId, email, emailVerified)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Admin access check failed", firestoreError ?: error)
                emit(false)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emailVerified && email.equals(BlogRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
            )

    val editorialConfigState: StateFlow<UiState<EditorialConfig?>> =
        blogRepository.observeEditorialConfig()
            .map<EditorialConfig?, UiState<EditorialConfig?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing editorial config", rootError)
                emit(UiState.Error(rootError.message ?: "에디토리얼 설정을 불러오지 못했습니다."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val adminsState: StateFlow<UiState<List<AdminMember>>> =
        isAdmin.flatMapLatest { hasAdminAccess ->
            if (!hasAdminAccess) {
                flowOf(UiState.Success(emptyList()))
            } else {
                blogRepository.observeAdmins()
                    .map<List<AdminMember>, UiState<List<AdminMember>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing admins", rootError)
                        emit(UiState.Error(rootError.message ?: "관리자 목록을 불러오지 못했습니다."))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _adminActionState = MutableStateFlow<AiActionState<String>>(AiActionState.Idle)
    val adminActionState: StateFlow<AiActionState<String>> = _adminActionState.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = blogRepository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "프로필을 불러오지 못했습니다."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val postsState: StateFlow<UiState<List<BlogPost>>> = blogRepository.observePosts(currentUserId)
        .map<List<BlogPost>, UiState<List<BlogPost>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing posts", rootError)
            emit(UiState.Error(rootError.message ?: "블로그 글 목록을 불러오지 못했습니다."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val weeklyReportsState: StateFlow<UiState<List<WeeklyReport>>> =
        blogRepository.observeWeeklyReports(currentUserId)
            .map<List<WeeklyReport>, UiState<List<WeeklyReport>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing weekly reports", rootError)
                emit(UiState.Error(rootError.message ?: "주간 리포트를 불러오지 못했습니다."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedMoodFilter = MutableStateFlow<BlogMood?>(null)
    val selectedMoodFilter: StateFlow<BlogMood?> = _selectedMoodFilter.asStateFlow()

    val filteredPostsState: StateFlow<UiState<List<BlogPost>>> = combine(
        postsState,
        _searchQuery,
        _selectedMoodFilter
    ) { state, query, moodFilter ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val trimmed = query.trim().lowercase()
                val filtered = state.data.filter { post ->
                    val matchesMood = moodFilter == null || post.mood == moodFilter.name
                    val matchesQuery = trimmed.isEmpty() ||
                        post.title.lowercase().contains(trimmed) ||
                        post.content.lowercase().contains(trimmed) ||
                        post.tags.any { it.lowercase().contains(trimmed) }
                    matchesMood && matchesQuery
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    private val _dailyPromptState = MutableStateFlow<AiActionState<String>>(AiActionState.Idle)
    val dailyPromptState: StateFlow<AiActionState<String>> = _dailyPromptState.asStateFlow()

    private val _photoAnalysisState =
        MutableStateFlow<AiActionState<AiPhotoAnalysisResult>>(AiActionState.Idle)
    val photoAnalysisState: StateFlow<AiActionState<AiPhotoAnalysisResult>> =
        _photoAnalysisState.asStateFlow()

    private val _polishState =
        MutableStateFlow<AiActionState<AiPostPolishResult>>(AiActionState.Idle)
    val polishState: StateFlow<AiActionState<AiPostPolishResult>> = _polishState.asStateFlow()

    private val _savePostState = MutableStateFlow<AiActionState<String>>(AiActionState.Idle)
    val savePostState: StateFlow<AiActionState<String>> = _savePostState.asStateFlow()

    private val _feedbackLoadingPostIds = MutableStateFlow<Set<String>>(emptySet())
    val feedbackLoadingPostIds: StateFlow<Set<String>> = _feedbackLoadingPostIds.asStateFlow()

    private val _feedbackError = MutableStateFlow<String?>(null)
    val feedbackError: StateFlow<String?> = _feedbackError.asStateFlow()

    private val _weeklyReportGenState = MutableStateFlow<AiActionState<Unit>>(AiActionState.Idle)
    val weeklyReportGenState: StateFlow<AiActionState<Unit>> = _weeklyReportGenState.asStateFlow()

    init {
        viewModelScope.launch {
            blogRepository.ensureUserProfile(currentUserId, displayName, email)
        }
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success) {
                    val today = todayDateKey()
                    val cached = state.data?.dailyPromptCache
                    if (state.data?.dailyPromptDate == today && !cached.isNullOrBlank()) {
                        _dailyPromptState.value = AiActionState.Success(cached)
                    } else if (_dailyPromptState.value is AiActionState.Idle) {
                        refreshDailyPrompt()
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectMoodFilter(mood: BlogMood?) {
        _selectedMoodFilter.value = if (_selectedMoodFilter.value == mood) null else mood
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedMoodFilter.value = null
    }

    fun refreshDailyPrompt() {
        viewModelScope.launch {
            _dailyPromptState.value = AiActionState.Loading
            try {
                val posts = (postsState.value as? UiState.Success)?.data.orEmpty()
                val editorialConfig = (editorialConfigState.value as? UiState.Success)?.data
                val dateLabel = SimpleDateFormat("yyyy년 M월 d일 EEEE", Locale.KOREAN).format(Date())
                val prompt = aiRepository.generateDailyPrompt(
                    recentPosts = posts,
                    dateLabel = dateLabel,
                    curatedPrompts = editorialConfig?.defaultPromptPool.orEmpty(),
                    editorialPersonaNote = editorialConfig?.agentPersonaNote
                )
                _dailyPromptState.value = AiActionState.Success(prompt)
                blogRepository.saveDailyPromptCache(currentUserId, prompt, todayDateKey())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily prompt generation failed", e)
                _dailyPromptState.value = AiActionState.Error(
                    e.localizedMessage ?: "오늘의 글감을 생성하지 못했습니다."
                )
            }
        }
    }

    fun analyzePhoto(bitmap: Bitmap, userHint: String) {
        viewModelScope.launch {
            _photoAnalysisState.value = AiActionState.Loading
            try {
                val result = aiRepository.analyzePhotoForBlog(bitmap, userHint)
                _photoAnalysisState.value = AiActionState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo analysis failed", e)
                _photoAnalysisState.value = AiActionState.Error(
                    e.localizedMessage ?: "사진 분석 중 오류가 발생했습니다."
                )
            }
        }
    }

    fun resetPhotoAnalysisState() {
        _photoAnalysisState.value = AiActionState.Idle
    }

    fun polishDraft(title: String, content: String, tone: String) {
        if (content.isBlank()) {
            _polishState.value = AiActionState.Error("다듬을 본문을 먼저 입력해 주세요.")
            return
        }
        viewModelScope.launch {
            _polishState.value = AiActionState.Loading
            try {
                val result = aiRepository.polishPostAndSuggest(title, content, tone)
                _polishState.value = AiActionState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Polish draft failed", e)
                _polishState.value = AiActionState.Error(
                    e.localizedMessage ?: "글 다듬기에 실패했습니다."
                )
            }
        }
    }

    fun resetPolishState() {
        _polishState.value = AiActionState.Idle
    }

    fun resetSavePostState() {
        _savePostState.value = AiActionState.Idle
    }

    fun savePost(
        editingPostId: String?,
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        coverImageBase64: String?,
        promptUsed: String?
    ) {
        viewModelScope.launch {
            _savePostState.value = AiActionState.Loading
            try {
                val resultId: String
                if (editingPostId.isNullOrBlank()) {
                    val createResult = blogRepository.createPost(
                        userId = currentUserId,
                        title = title,
                        content = content,
                        mood = mood,
                        tags = tags,
                        coverImageBase64 = coverImageBase64,
                        promptUsed = promptUsed
                    )
                    resultId = createResult.getOrThrow()
                    blogRepository.clearCloudDraft(currentUserId)
                } else {
                    blogRepository.updatePost(
                        userId = currentUserId,
                        postId = editingPostId,
                        title = title,
                        content = content,
                        mood = mood,
                        tags = tags,
                        coverImageBase64 = coverImageBase64,
                        promptUsed = promptUsed
                    ).getOrThrow()
                    resultId = editingPostId
                }

                _savePostState.value = AiActionState.Success(resultId)

                // Automatically generate personalized AI feedback for the saved post
                val savedSnapshot = BlogPost(
                    id = resultId,
                    userId = currentUserId,
                    title = title.trim(),
                    content = content.trim(),
                    mood = mood.name,
                    tags = tags
                )
                generateAndAttachFeedback(savedSnapshot)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Save post failed", e)
                _savePostState.value = AiActionState.Error(
                    e.localizedMessage ?: "글 저장에 실패했습니다."
                )
            }
        }
    }

    fun regeneratePostFeedback(post: BlogPost) {
        viewModelScope.launch {
            generateAndAttachFeedback(post)
        }
    }

    fun clearFeedbackError() {
        _feedbackError.value = null
    }

    private suspend fun generateAndAttachFeedback(post: BlogPost) {
        _feedbackError.value = null
        _feedbackLoadingPostIds.value = _feedbackLoadingPostIds.value + post.id
        try {
            val recentPosts = (postsState.value as? UiState.Success)?.data.orEmpty()
            val feedback = aiRepository.generatePersonalizedFeedback(post, recentPosts)
            blogRepository.attachAiFeedback(currentUserId, post.id, feedback).getOrThrow()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Personalized feedback failed for post ${post.id}", e)
            _feedbackError.value = e.localizedMessage ?: "AI 피드백 생성에 실패했습니다."
        } finally {
            _feedbackLoadingPostIds.value = _feedbackLoadingPostIds.value - post.id
        }
    }

    fun deletePost(postId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = blogRepository.deletePost(currentUserId, postId)
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { onError(it.localizedMessage ?: "글 삭제에 실패했습니다.") }
            )
        }
    }

    fun generateWeeklyReport() {
        viewModelScope.launch {
            val allPosts = (postsState.value as? UiState.Success)?.data.orEmpty()
            val sevenDaysAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }.time
            val recentWeekPosts = allPosts.filter { post ->
                val date = post.createdAt?.toDate() ?: return@filter true
                !date.before(sevenDaysAgo)
            }.ifEmpty { allPosts.take(7) }

            if (recentWeekPosts.isEmpty()) {
                _weeklyReportGenState.value = AiActionState.Error(
                    "리포트를 만들려면 최소 1편 이상의 블로그 글을 작성해 주세요."
                )
                return@launch
            }

            _weeklyReportGenState.value = AiActionState.Loading
            try {
                val weekLabel = currentWeekLabel()
                val report = aiRepository.generateWeeklyReport(
                    userId = currentUserId,
                    posts = recentWeekPosts,
                    weekLabel = weekLabel
                )
                blogRepository.saveWeeklyReport(currentUserId, report).getOrThrow()
                _weeklyReportGenState.value = AiActionState.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Weekly report generation failed", e)
                _weeklyReportGenState.value = AiActionState.Error(
                    e.localizedMessage ?: "주간 리포트 생성에 실패했습니다."
                )
            }
        }
    }

    fun resetWeeklyReportGenState() {
        _weeklyReportGenState.value = AiActionState.Idle
    }

    fun saveEditorialConfig(
        noticeActive: Boolean,
        noticeTitle: String,
        noticeBody: String,
        defaultPromptPool: List<String>,
        agentPersonaNote: String
    ) {
        viewModelScope.launch {
            _adminActionState.value = AiActionState.Loading
            val result = blogRepository.saveEditorialConfig(
                userId = currentUserId,
                noticeActive = noticeActive,
                noticeTitle = noticeTitle,
                noticeBody = noticeBody,
                defaultPromptPool = defaultPromptPool,
                agentPersonaNote = agentPersonaNote
            )
            result.fold(
                onSuccess = {
                    _adminActionState.value = AiActionState.Success("에디토리얼 설정을 저장했습니다.")
                },
                onFailure = { error ->
                    _adminActionState.value = AiActionState.Error(
                        error.localizedMessage ?: "에디토리얼 설정 저장에 실패했습니다."
                    )
                }
            )
        }
    }

    fun addAdminMember(targetUid: String, email: String, note: String) {
        viewModelScope.launch {
            _adminActionState.value = AiActionState.Loading
            val result = blogRepository.addAdminMember(
                addedByUid = currentUserId,
                targetUid = targetUid,
                email = email,
                note = note
            )
            result.fold(
                onSuccess = {
                    _adminActionState.value = AiActionState.Success("관리자를 추가했습니다.")
                },
                onFailure = { error ->
                    _adminActionState.value = AiActionState.Error(
                        error.localizedMessage ?: "관리자 추가에 실패했습니다."
                    )
                }
            )
        }
    }

    fun removeAdminMember(targetUid: String) {
        viewModelScope.launch {
            _adminActionState.value = AiActionState.Loading
            val result = blogRepository.removeAdminMember(
                addedByUid = currentUserId,
                targetUid = targetUid
            )
            result.fold(
                onSuccess = {
                    _adminActionState.value = AiActionState.Success("관리자 권한을 해제했습니다.")
                },
                onFailure = { error ->
                    _adminActionState.value = AiActionState.Error(
                        error.localizedMessage ?: "관리자 권한 해제에 실패했습니다."
                    )
                }
            )
        }
    }

    fun resetAdminActionState() {
        _adminActionState.value = AiActionState.Idle
    }

    fun syncCloudDraft(
        title: String,
        content: String,
        mood: BlogMood,
        tags: List<String>,
        promptUsed: String?,
        isPcMode: Boolean
    ) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            blogRepository.saveCloudDraft(
                userId = currentUserId,
                title = title,
                content = content,
                mood = mood,
                tags = tags,
                promptUsed = promptUsed,
                sourceMode = if (isPcMode) "PC" else "MOBILE"
            )
        }
    }

    fun clearCloudDraft() {
        viewModelScope.launch {
            blogRepository.clearCloudDraft(currentUserId)
        }
    }

    fun recordPostViewed(postId: String, isPcMode: Boolean) {
        if (postId.isBlank()) return
        viewModelScope.launch {
            blogRepository.updateLastViewedPost(
                userId = currentUserId,
                postId = postId,
                sourceMode = if (isPcMode) "PC" else "MOBILE"
            )
        }
    }

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun currentWeekLabel(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val weekOfMonth = cal.get(Calendar.WEEK_OF_MONTH)
        return "${year}년 ${month}월 ${weekOfMonth}주차"
    }

    private companion object {
        const val TAG = "BlogViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
