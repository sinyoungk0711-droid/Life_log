package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AgentMessage
import com.example.data.model.BlogPost
import com.example.data.model.UiState
import com.example.data.repository.AiBlogAgentRepository
import com.example.data.repository.LifelogStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AgentViewModel(
    private val blogRepository: LifelogStore,
    private val aiRepository: AiBlogAgentRepository,
    private val currentUserId: String
) : ViewModel() {

    val messagesState: StateFlow<UiState<List<AgentMessage>>> =
        blogRepository.observeAgentMessages(currentUserId)
            .map<List<AgentMessage>, UiState<List<AgentMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing agent messages", rootError)
                emit(UiState.Error(rootError.message ?: "대화 기록을 불러오지 못했습니다."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun sendMessage(
        userText: String,
        recentPosts: List<BlogPost>,
        editorialPersonaNote: String? = null
    ) {
        val clean = userText.trim()
        if (clean.isBlank() || _isSending.value) return

        viewModelScope.launch {
            _isSending.value = true
            _errorMessage.value = null
            _streamingReply.value = ""

            try {
                val history = (messagesState.value as? UiState.Success)?.data.orEmpty()
                blogRepository.addAgentMessage(currentUserId, "user", clean).getOrThrow()

                var finalReply = ""
                aiRepository.streamAgentReply(
                    userMessage = clean,
                    history = history,
                    recentPosts = recentPosts,
                    editorialPersonaNote = editorialPersonaNote
                ).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }

                if (finalReply.isNotBlank()) {
                    blogRepository.addAgentMessage(currentUserId, "assistant", finalReply).getOrThrow()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent message failed", e)
                _errorMessage.value = e.localizedMessage ?: "AI 비서 응답을 받지 못했습니다."
            } finally {
                _streamingReply.value = null
                _isSending.value = false
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            _errorMessage.value = null
            val res = blogRepository.clearAgentMessages(currentUserId)
            res.onFailure {
                _errorMessage.value = it.localizedMessage ?: "대화 초기화에 실패했습니다."
            }
        }
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    private companion object {
        const val TAG = "AgentViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
