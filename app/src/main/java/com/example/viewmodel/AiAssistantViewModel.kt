package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiStudyMode
import com.example.data.AiStudyRepository
import com.example.data.GeneratedQuiz
import com.example.data.StudyRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatMessageItem(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val modeLabel: String = "",
    val hasImageAttachment: Boolean = false,
    val streaming: Boolean = false,
    val error: Boolean = false
)

sealed interface QuizUiState {
    data object Setup : QuizUiState
    data object Generating : QuizUiState
    data class Active(
        val quiz: GeneratedQuiz,
        val currentIndex: Int = 0,
        val selectedAnswers: Map<Int, Int> = emptyMap(),
        val revealedAnswers: Set<Int> = emptySet()
    ) : QuizUiState
    data class Completed(
        val quiz: GeneratedQuiz,
        val selectedAnswers: Map<Int, Int>,
        val score: Int
    ) : QuizUiState
    data class Error(val message: String) : QuizUiState
}

class AiAssistantViewModel(
    private val aiRepository: AiStudyRepository,
    private val studyRepository: StudyRepository
) : ViewModel() {

    private companion object {
        const val TAG = "AiAssistantVM"
    }

    private val _selectedMode = MutableStateFlow(AiStudyMode.DOUBT)
    val selectedMode: StateFlow<AiStudyMode> = _selectedMode.asStateFlow()

    private val _selectedLanguage = MutableStateFlow("English")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessageItem>>(emptyList())
    val messages: StateFlow<List<ChatMessageItem>> = _messages.asStateFlow()

    private val _isGeneratingChat = MutableStateFlow(false)
    val isGeneratingChat: StateFlow<Boolean> = _isGeneratingChat.asStateFlow()

    private val _quizState = MutableStateFlow<QuizUiState>(QuizUiState.Setup)
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    private val _aiFeedback = MutableStateFlow<String?>(null)
    val aiFeedback: StateFlow<String?> = _aiFeedback.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    fun setMode(mode: AiStudyMode) {
        _selectedMode.value = mode
    }

    fun setLanguage(language: String) {
        _selectedLanguage.value = language
    }

    fun clearFeedback() {
        _aiFeedback.value = null
    }

    fun clearChat() {
        if (_isGeneratingChat.value) return
        conversationHistory.clear()
        _messages.value = emptyList()
    }

    fun sendStudyPrompt(
        prompt: String,
        studentClass: String,
        board: String,
        attachedImage: Bitmap? = null
    ) {
        val cleanPrompt = prompt.trim()
        if ((cleanPrompt.isEmpty() && attachedImage == null) || _isGeneratingChat.value) return
        val effectivePrompt = cleanPrompt.ifEmpty { "Please solve and explain the problem shown in this image step by step." }
        val mode = _selectedMode.value
        val language = _selectedLanguage.value

        val userBubble = ChatMessageItem(
            fromUser = true,
            text = effectivePrompt,
            modeLabel = mode.label,
            hasImageAttachment = attachedImage != null
        )
        val assistantBubbleId = UUID.randomUUID().toString()
        val placeholderAssistant = ChatMessageItem(
            id = assistantBubbleId,
            fromUser = false,
            text = "",
            modeLabel = "${mode.label} • $language",
            streaming = true
        )

        _messages.update { it + userBubble + placeholderAssistant }
        _isGeneratingChat.value = true

        viewModelScope.launch {
            try {
                val finalReply = aiRepository.streamStudyAnswer(
                    history = conversationHistory.toList(),
                    userPrompt = effectivePrompt,
                    mode = mode,
                    language = language,
                    studentClass = studentClass,
                    board = board,
                    attachedImage = attachedImage,
                    onPartialText = { partial ->
                        _messages.update { list ->
                            list.map { msg ->
                                if (msg.id == assistantBubbleId) {
                                    msg.copy(text = partial, streaming = true)
                                } else msg
                            }
                        }
                    }
                )

                if (finalReply.isNotBlank()) {
                    conversationHistory.add(content("user") { text(effectivePrompt) })
                    conversationHistory.add(content("model") { text(finalReply) })
                    if (conversationHistory.size > 16) {
                        repeat(2) { conversationHistory.removeAt(0) }
                    }
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantBubbleId) {
                                msg.copy(text = finalReply, streaming = false, error = false)
                            } else msg
                        }
                    }
                } else {
                    markAssistantError(assistantBubbleId, "AI returned an empty answer. Please try rephrasing.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI study chat timed out", e)
                markAssistantError(assistantBubbleId, "Request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI study chat failed", e)
                markAssistantError(
                    assistantBubbleId,
                    e.localizedMessage ?: "Could not reach AI Tutor. Please try again."
                )
            } finally {
                _isGeneratingChat.value = false
            }
        }
    }

    private fun markAssistantError(bubbleId: String, message: String) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == bubbleId) {
                    msg.copy(text = message, streaming = false, error = true)
                } else msg
            }
        }
    }

    fun saveAssistantResponseToNotes(
        title: String,
        subject: String,
        contentText: String,
        mode: AiStudyMode
    ) {
        viewModelScope.launch {
            val source = if (mode == AiStudyMode.SUMMARIZE) "AI_SUMMARY" else "AI_NOTES"
            val res = studyRepository.saveNote(
                title = title.ifBlank { "AI Study Note" }.take(140),
                subject = subject.ifBlank { "General" },
                chapter = mode.label,
                content = contentText.take(12000),
                source = source
            )
            _aiFeedback.value = if (res.isSuccess) {
                "Saved to your Notes Vault!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save note."
            }
        }
    }

    // --- Interactive AI Quiz & Mock Test ---

    fun generateQuiz(
        studentClass: String,
        board: String,
        subject: String,
        topic: String,
        questionCount: Int,
        language: String
    ) {
        val cleanTopic = topic.trim().ifBlank { "Core Concepts & Exam Revision" }
        _quizState.value = QuizUiState.Generating
        viewModelScope.launch {
            try {
                val quiz = aiRepository.generatePracticeQuiz(
                    studentClass = studentClass,
                    board = board,
                    subject = subject,
                    topic = cleanTopic,
                    questionCount = questionCount,
                    language = language
                )
                _quizState.value = QuizUiState.Active(quiz = quiz)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizState.value = QuizUiState.Error("Quiz generation timed out. Try 5 questions or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = QuizUiState.Error(
                    e.localizedMessage ?: "Failed to generate quiz. Please try again."
                )
            }
        }
    }

    fun selectQuizOption(questionIndex: Int, optionIndex: Int) {
        val current = _quizState.value as? QuizUiState.Active ?: return
        if (questionIndex in current.revealedAnswers) return
        _quizState.value = current.copy(
            selectedAnswers = current.selectedAnswers + (questionIndex to optionIndex),
            revealedAnswers = current.revealedAnswers + questionIndex
        )
    }

    fun nextQuizQuestion() {
        val current = _quizState.value as? QuizUiState.Active ?: return
        if (current.currentIndex < current.quiz.questions.lastIndex) {
            _quizState.value = current.copy(currentIndex = current.currentIndex + 1)
        } else {
            finishQuiz(current)
        }
    }

    private fun finishQuiz(active: QuizUiState.Active) {
        val score = active.quiz.questions.indices.count { idx ->
            active.selectedAnswers[idx] == active.quiz.questions[idx].correctIndex
        }
        _quizState.value = QuizUiState.Completed(
            quiz = active.quiz,
            selectedAnswers = active.selectedAnswers,
            score = score
        )
        viewModelScope.launch {
            val res = studyRepository.logQuizAttempt(
                subject = active.quiz.subject,
                topic = active.quiz.topic,
                studentClass = active.quiz.studentClass,
                score = score,
                totalQuestions = active.quiz.questions.size,
                language = active.quiz.language
            )
            if (res.isSuccess) {
                _aiFeedback.value = "Mock test score ($score/${active.quiz.questions.size}) saved!"
            }
        }
    }

    fun resetQuizToSetup() {
        _quizState.value = QuizUiState.Setup
    }
}
