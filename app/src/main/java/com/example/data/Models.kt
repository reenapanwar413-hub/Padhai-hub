package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val email: String = "",
    val photoUrl: String? = null,
    val studentClass: String = "Class 10",
    val board: String = "CBSE",
    val stream: String = "General",
    val preferredLanguage: String = "English",
    val dailyGoalMinutes: Int = 120,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalFocusMinutes: Int = 0,
    val lastStudyDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "General Study",
    val mode: String = "POMODORO_25",
    val durationMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val completed: Boolean = true,
    val distractionFree: Boolean = false,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val taskType: String = "TASK", // HOMEWORK, REVISION, TASK, PRACTICE
    val priority: String = "MEDIUM", // HIGH, MEDIUM, LOW
    val dueDate: String = "",
    val reminderTime: String = "",
    val completed: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val examDateMillis: Long = 0L,
    val syllabusNotes: String = "",
    val targetScore: Int = 90,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: Int = 1, // 1=Mon .. 7=Sun
    val startTime: String = "06:30",
    val endTime: String = "07:30",
    val subject: String = "",
    val topic: String = "",
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChapterProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val chapterTitle: String = "",
    val studentClass: String = "Class 10",
    val board: String = "CBSE",
    val progressPercent: Int = 0,
    val revisionCount: Int = 0,
    val nextRevisionDate: String = "",
    val status: String = "NOT_STARTED", // NOT_STARTED, IN_PROGRESS, COMPLETED, REVISED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val chapter: String = "",
    val content: String = "",
    val source: String = "MANUAL", // MANUAL, AI_NOTES, AI_SUMMARY
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val topic: String = "",
    val studentClass: String = "Class 10",
    val score: Int = 0,
    val totalQuestions: Int = 5,
    val language: String = "English",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppUsageGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appName: String = "",
    val packageName: String = "",
    val dailyLimitMinutes: Int = 30,
    val distractionAlertEnabled: Boolean = true,
    val category: String = "SOCIAL", // SOCIAL, VIDEO, GAMING, STUDY, OTHER
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val scheduleType: String = "STUDY_BLOCK", // STUDY_BLOCK, BEDTIME_SHIELD, EXAM_LOCKDOWN, SHORTS_DETOX
    val startTime: String = "06:00",
    val endTime: String = "08:00",
    val daysMask: String = "1,2,3,4,5,6",
    val blockedCategories: String = "SOCIAL,VIDEO,GAMING",
    val strictMode: Boolean = true,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GeneratedQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedQuiz(
    val title: String,
    val subject: String,
    val topic: String,
    val studentClass: String,
    val language: String,
    val questions: List<GeneratedQuizQuestion>
)
