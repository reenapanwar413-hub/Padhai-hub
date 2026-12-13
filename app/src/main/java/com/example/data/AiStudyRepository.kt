package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "AiStudyRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AiStudyMode(val label: String, val hint: String) {
    DOUBT("Ask Doubt", "Ask any concept or question..."),
    MATHS("Maths Solver", "Enter a Maths problem for step-by-step solution..."),
    SCIENCE("Physics & Chem", "Ask about a Physics or Chemistry concept or formula..."),
    SHORT_NOTES("Short Notes", "Enter a chapter or topic to generate crisp notes..."),
    SUMMARIZE("Summarize", "Paste study text or chapter notes to summarize...")
}

class AiStudyRepository {

    private val systemPrompt = content {
        text(
            """
            You are Padhai Hub's friendly, expert AI Study Tutor for Indian students in Classes 9 to 12 (CBSE, ICSE, and State Boards).
            Guidelines:
            - Explain clearly, warmly, and accurately at the student's grade level.
            - For Maths: show clear numbered steps, state formulas used, and highlight the final answer.
            - For Physics & Chemistry: explain intuition, formulas with SI units, balanced equations, and exam tips.
            - For Short Notes: organize with crisp bullet points, key definitions, formulas, and quick revision takeaways.
            - For Summaries: distill the pasted material into structured key points and important terms.
            - Always reply strictly in the requested language: English, Hindi (Devanagari script), or Hinglish (natural Hindi in Latin script with clear English technical terms).
            - Keep formatting clean and easy to read on a mobile screen.
            """.trimIndent()
        )
    }

    private fun createTutorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTutorModel by lazy {
        createTutorModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short quiz title"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear exam-style MCQ question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 concise answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0 to 3) of the correct option"),
                        "explanation" to Schema.string(description = "Brief step-by-step explanation of why the answer is correct")
                    )
                ),
                description = "List of multiple choice questions"
            )
        )
    )

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryQuizModel by lazy {
        createQuizModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamStudyAnswer(
        history: List<Content>,
        userPrompt: String,
        mode: AiStudyMode,
        language: String,
        studentClass: String,
        board: String,
        attachedImage: Bitmap?,
        onPartialText: (String) -> Unit
    ): String {
        val modeDirective = when (mode) {
            AiStudyMode.DOUBT -> "Answer this student doubt clearly with an easy example."
            AiStudyMode.MATHS -> "Solve this Maths problem step-by-step, stating each formula clearly and boxing/highlighting the final answer."
            AiStudyMode.SCIENCE -> "Explain this Physics/Chemistry concept intuitively with key formulas, SI units, and exam points."
            AiStudyMode.SHORT_NOTES -> "Generate crisp, well-structured exam revision short notes with bullet points and formulas."
            AiStudyMode.SUMMARIZE -> "Summarize this study material into clear key takeaways, definitions, and important facts."
        }

        val fullPromptText = buildString {
            append("[Context: $studentClass, $board | Response Language: $language | Task: $modeDirective]\n\n")
            append(userPrompt)
        }

        val messageContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(fullPromptText)
        }

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(messageContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generatePracticeQuiz(
        studentClass: String,
        board: String,
        subject: String,
        topic: String,
        questionCount: Int,
        language: String
    ): GeneratedQuiz {
        val count = questionCount.coerceIn(3, 10)
        val prompt = """
            Create a $count-question multiple choice practice test for an Indian $studentClass ($board) student.
            Subject: $subject
            Topic: $topic
            Language: $language (write questions, all 4 options, and explanations strictly in $language).
            Make the questions exam-relevant, varied in difficulty, accurate, with exactly 4 distinct options per question and a clear explanation.
        """.trimIndent()

        val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty quiz response.")
        }

        val root = JSONObject(jsonString)
        val quizTitle = root.optString("title", "$subject: $topic Quiz")
        val questionsArray = root.getJSONArray("questions")
        val parsedQuestions = mutableListOf<GeneratedQuizQuestion>()

        for (i in 0 until questionsArray.length()) {
            val qObj = questionsArray.getJSONObject(i)
            val qText = qObj.optString("question", "").trim()
            val optArray = qObj.getJSONArray("options")
            val options = (0 until optArray.length()).map { optArray.getString(it).trim() }
            val correctIndex = qObj.optInt("correctIndex", 0).coerceIn(0, maxOf(0, options.lastIndex))
            val explanation = qObj.optString("explanation", "").trim()
            if (qText.isNotEmpty() && options.size >= 2) {
                parsedQuestions.add(
                    GeneratedQuizQuestion(
                        question = qText,
                        options = options,
                        correctIndex = correctIndex,
                        explanation = explanation
                    )
                )
            }
        }

        if (parsedQuestions.isEmpty()) {
            throw IllegalStateException("Could not parse quiz questions. Please try again.")
        }

        return GeneratedQuiz(
            title = quizTitle,
            subject = subject,
            topic = topic,
            studentClass = studentClass,
            language = language,
            questions = parsedQuestions
        )
    }
}
