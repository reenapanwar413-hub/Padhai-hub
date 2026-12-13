package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudentProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureProfileExists(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Student").take(80)
                val safeEmail = (user.email ?: "").take(120)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "studentClass" to "Class 10",
                    "board" to "CBSE",
                    "stream" to "General",
                    "preferredLanguage" to "English",
                    "dailyGoalMinutes" to 120,
                    "currentStreakDays" to 0,
                    "longestStreakDays" to 0,
                    "totalFocusMinutes" to 0,
                    "lastStudyDate" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val photo = user.photoUrl?.toString()?.take(500)
                if (!photo.isNullOrBlank()) {
                    payload["photoUrl"] = photo
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String,
        studentClass: String,
        board: String,
        stream: String,
        preferredLanguage: String,
        dailyGoalMinutes: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Student" }.take(80)
            val cleanGoal = dailyGoalMinutes.coerceIn(15, 720)
            val cleanClass = if (studentClass in CurriculumCatalog.classes) studentClass else "Class 10"
            val cleanBoard = if (board in CurriculumCatalog.boards) board else "CBSE"
            val cleanStream = if (stream in CurriculumCatalog.streams) stream else "General"
            val cleanLang = if (preferredLanguage in CurriculumCatalog.languages) preferredLanguage else "English"

            userDoc(verifiedUid).update(
                mapOf(
                    "displayName" to cleanName,
                    "studentClass" to cleanClass,
                    "board" to cleanBoard,
                    "stream" to cleanStream,
                    "preferredLanguage" to cleanLang,
                    "dailyGoalMinutes" to cleanGoal,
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

    // --- Focus Sessions ---

    fun observeFocusSessions(userId: String): Flow<List<FocusSession>> = flow {
        val path = "users/$userId/focus_sessions"
        emitAll(
            userDoc(userId).collection("focus_sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FocusSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun logFocusSession(
        subject: String,
        mode: String,
        durationMinutes: Int,
        breakMinutes: Int,
        distractionFree: Boolean,
        currentProfile: StudentProfile?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/focus_sessions"
        return try {
            val verifiedUid = requireUserId()
            val todayKey = todayDateKey()
            val cleanSubject = subject.trim().ifBlank { "General Study" }.take(80)
            val cleanMode = if (mode in listOf("POMODORO_25", "DEEP_50", "ULTRADIAN_90", "FLOW_STOPWATCH", "CUSTOM")) mode else "CUSTOM"
            val cleanDuration = durationMinutes.coerceIn(1, 240)
            val cleanBreak = breakMinutes.coerceIn(0, 60)

            val sessionRef = userDoc(verifiedUid).collection("focus_sessions").document()
            sessionRef.set(
                mapOf(
                    "userId" to verifiedUid,
                    "subject" to cleanSubject,
                    "mode" to cleanMode,
                    "durationMinutes" to cleanDuration,
                    "breakMinutes" to cleanBreak,
                    "completed" to true,
                    "distractionFree" to distractionFree,
                    "dateKey" to todayKey,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Update profile streak & total focus minutes
            val profile = currentProfile ?: userDoc(verifiedUid).get().await()
                .toObject(StudentProfile::class.java)
            if (profile != null) {
                val yesterdayKey = yesterdayDateKey()
                val newStreak = when (profile.lastStudyDate) {
                    todayKey -> maxOf(1, profile.currentStreakDays)
                    yesterdayKey -> profile.currentStreakDays + 1
                    else -> 1
                }
                val newLongest = maxOf(profile.longestStreakDays, newStreak)
                val newTotal = (profile.totalFocusMinutes + cleanDuration).coerceAtMost(1_000_000)
                userDoc(verifiedUid).update(
                    mapOf(
                        "currentStreakDays" to newStreak,
                        "longestStreakDays" to newLongest,
                        "totalFocusMinutes" to newTotal,
                        "lastStudyDate" to todayKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Study Tasks & Homework ---

    fun observeTasks(userId: String): Flow<List<StudyTask>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            userDoc(userId).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<StudyTask> { it.completed }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addTask(
        title: String,
        subject: String,
        taskType: String,
        priority: String,
        dueDate: String,
        reminderTime: String,
        notes: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/tasks"
        return try {
            val verifiedUid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val cleanSubject = subject.trim().ifBlank { "General" }.take(80)
            val cleanType = if (taskType in listOf("HOMEWORK", "REVISION", "TASK", "PRACTICE")) taskType else "TASK"
            val cleanPriority = if (priority in listOf("HIGH", "MEDIUM", "LOW")) priority else "MEDIUM"

            userDoc(verifiedUid).collection("tasks").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "taskType" to cleanType,
                    "priority" to cleanPriority,
                    "dueDate" to dueDate.trim().take(20),
                    "reminderTime" to reminderTime.trim().take(10),
                    "completed" to false,
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val verifiedUid = requireUserId()
            require(taskId.isNotBlank())
            userDoc(verifiedUid).collection("tasks").document(taskId).update(
                mapOf(
                    "completed" to completed,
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

    suspend fun deleteTask(taskId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val verifiedUid = requireUserId()
            require(taskId.isNotBlank())
            userDoc(verifiedUid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Exams ---

    fun observeExams(userId: String): Flow<List<ExamItem>> = flow {
        val path = "users/$userId/exams"
        emitAll(
            userDoc(userId).collection("exams")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExamItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.examDateMillis }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addExam(
        title: String,
        subject: String,
        examDateMillis: Long,
        syllabusNotes: String,
        targetScore: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/exams"
        return try {
            val verifiedUid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Exam title cannot be empty" }
            val cleanSubject = subject.trim().ifBlank { "All Subjects" }.take(80)
            val safeDate = if (examDateMillis > 0L) examDateMillis else System.currentTimeMillis() + 86_400_000L * 14

            userDoc(verifiedUid).collection("exams").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "examDateMillis" to safeDate,
                    "syllabusNotes" to syllabusNotes.trim().take(500),
                    "targetScore" to targetScore.coerceIn(0, 100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteExam(examId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/exams/$examId"
        return try {
            val verifiedUid = requireUserId()
            require(examId.isNotBlank())
            userDoc(verifiedUid).collection("exams").document(examId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Timetable ---

    fun observeTimetable(userId: String): Flow<List<TimetableSlot>> = flow {
        val path = "users/$userId/timetable"
        emitAll(
            userDoc(userId).collection("timetable")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TimetableSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<TimetableSlot> { it.dayOfWeek }.thenBy { it.startTime })
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addTimetableSlot(
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        subject: String,
        topic: String,
        reminderEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/timetable"
        return try {
            val verifiedUid = requireUserId()
            val cleanSubject = subject.trim().take(80)
            require(cleanSubject.isNotEmpty()) { "Subject cannot be empty" }
            userDoc(verifiedUid).collection("timetable").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "dayOfWeek" to dayOfWeek.coerceIn(1, 7),
                    "startTime" to startTime.trim().ifBlank { "06:30" }.take(10),
                    "endTime" to endTime.trim().ifBlank { "07:30" }.take(10),
                    "subject" to cleanSubject,
                    "topic" to topic.trim().take(140),
                    "reminderEnabled" to reminderEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleTimetableReminder(slotId: String, enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/timetable/$slotId"
        return try {
            val verifiedUid = requireUserId()
            require(slotId.isNotBlank())
            userDoc(verifiedUid).collection("timetable").document(slotId).update(
                mapOf(
                    "reminderEnabled" to enabled,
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

    suspend fun deleteTimetableSlot(slotId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/timetable/$slotId"
        return try {
            val verifiedUid = requireUserId()
            require(slotId.isNotBlank())
            userDoc(verifiedUid).collection("timetable").document(slotId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Chapters & Revision Planner ---

    fun observeChapters(userId: String): Flow<List<ChapterProgress>> = flow {
        val path = "users/$userId/chapters"
        emitAll(
            userDoc(userId).collection("chapters")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChapterProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<ChapterProgress> { it.subject }.thenBy { it.chapterTitle })
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addChapter(
        subject: String,
        chapterTitle: String,
        studentClass: String,
        board: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/chapters"
        return try {
            val verifiedUid = requireUserId()
            val cleanSubject = subject.trim().take(80)
            val cleanTitle = chapterTitle.trim().take(140)
            require(cleanSubject.isNotEmpty() && cleanTitle.isNotEmpty()) { "Subject and chapter title are required" }
            userDoc(verifiedUid).collection("chapters").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "subject" to cleanSubject,
                    "chapterTitle" to cleanTitle,
                    "studentClass" to studentClass.trim().ifBlank { "Class 10" }.take(20),
                    "board" to board.trim().ifBlank { "CBSE" }.take(30),
                    "progressPercent" to 0,
                    "revisionCount" to 0,
                    "nextRevisionDate" to "",
                    "status" to "NOT_STARTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun loadStarterSyllabus(
        studentClass: String,
        board: String,
        stream: String,
        existingChapters: List<ChapterProgress>
    ): Result<Int> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/chapters"
        return try {
            val verifiedUid = requireUserId()
            val entries = CurriculumCatalog.getStarterSyllabus(studentClass, stream)
            val existingKeys = existingChapters.map {
                "${it.studentClass}|${it.subject.lowercase()}|${it.chapterTitle.lowercase()}"
            }.toSet()

            val toInsert = entries.filter {
                val key = "$studentClass|${it.subject.lowercase()}|${it.chapterTitle.lowercase()}"
                key !in existingKeys
            }
            if (toInsert.isEmpty()) return Result.success(0)

            val batch = db.batch()
            val col = userDoc(verifiedUid).collection("chapters")
            for (entry in toInsert) {
                val docRef = col.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to verifiedUid,
                        "subject" to entry.subject.take(80),
                        "chapterTitle" to entry.chapterTitle.take(140),
                        "studentClass" to studentClass.take(20),
                        "board" to board.take(30),
                        "progressPercent" to 0,
                        "revisionCount" to 0,
                        "nextRevisionDate" to "",
                        "status" to "NOT_STARTED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(toInsert.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChapterProgress(
        chapterId: String,
        progressPercent: Int,
        revisionCount: Int,
        nextRevisionDate: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/chapters/$chapterId"
        return try {
            val verifiedUid = requireUserId()
            require(chapterId.isNotBlank())
            val pct = progressPercent.coerceIn(0, 100)
            val rev = revisionCount.coerceIn(0, 100)
            val status = when {
                rev > 0 && pct >= 100 -> "REVISED"
                pct >= 100 -> "COMPLETED"
                pct > 0 -> "IN_PROGRESS"
                else -> "NOT_STARTED"
            }
            userDoc(verifiedUid).collection("chapters").document(chapterId).update(
                mapOf(
                    "progressPercent" to pct,
                    "revisionCount" to rev,
                    "nextRevisionDate" to nextRevisionDate.trim().take(20),
                    "status" to status,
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

    suspend fun deleteChapter(chapterId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/chapters/$chapterId"
        return try {
            val verifiedUid = requireUserId()
            require(chapterId.isNotBlank())
            userDoc(verifiedUid).collection("chapters").document(chapterId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Study Notes ---

    fun observeNotes(userId: String): Flow<List<StudyNote>> = flow {
        val path = "users/$userId/notes"
        emitAll(
            userDoc(userId).collection("notes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<StudyNote> { it.pinned }
                            .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                    )
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveNote(
        title: String,
        subject: String,
        chapter: String,
        content: String,
        source: String = "MANUAL"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/notes"
        return try {
            val verifiedUid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanContent = content.trim().take(12000)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) { "Note title and content are required" }
            val cleanSubject = subject.trim().ifBlank { "General" }.take(80)
            val cleanSource = if (source in listOf("MANUAL", "AI_NOTES", "AI_SUMMARY")) source else "MANUAL"

            userDoc(verifiedUid).collection("notes").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "chapter" to chapter.trim().take(140),
                    "content" to cleanContent,
                    "source" to cleanSource,
                    "pinned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val verifiedUid = requireUserId()
            require(noteId.isNotBlank())
            userDoc(verifiedUid).collection("notes").document(noteId).update(
                mapOf(
                    "pinned" to pinned,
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

    suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val verifiedUid = requireUserId()
            require(noteId.isNotBlank())
            userDoc(verifiedUid).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Quiz Attempts ---

    fun observeQuizAttempts(userId: String): Flow<List<QuizAttempt>> = flow {
        val path = "users/$userId/quiz_attempts"
        emitAll(
            userDoc(userId).collection("quiz_attempts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuizAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun logQuizAttempt(
        subject: String,
        topic: String,
        studentClass: String,
        score: Int,
        totalQuestions: Int,
        language: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/quiz_attempts"
        return try {
            val verifiedUid = requireUserId()
            val safeTotal = totalQuestions.coerceIn(1, 100)
            val safeScore = score.coerceIn(0, safeTotal)
            userDoc(verifiedUid).collection("quiz_attempts").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "subject" to subject.trim().ifBlank { "General" }.take(80),
                    "topic" to topic.trim().ifBlank { "Practice Quiz" }.take(140),
                    "studentClass" to studentClass.trim().ifBlank { "Class 10" }.take(20),
                    "score" to safeScore,
                    "totalQuestions" to safeTotal,
                    "language" to language.trim().ifBlank { "English" }.take(20),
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

    // --- App Usage Goals (Screen Time Management) ---

    fun observeAppGoals(userId: String): Flow<List<AppUsageGoal>> = flow {
        val path = "users/$userId/app_goals"
        emitAll(
            userDoc(userId).collection("app_goals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppUsageGoal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.appName.lowercase() }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addAppGoal(
        appName: String,
        packageName: String,
        dailyLimitMinutes: Int,
        category: String,
        distractionAlertEnabled: Boolean = true
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/app_goals"
        return try {
            val verifiedUid = requireUserId()
            val cleanName = appName.trim().take(80)
            require(cleanName.isNotEmpty()) { "App name cannot be empty" }
            val cleanCategory = if (category in listOf("SOCIAL", "VIDEO", "GAMING", "STUDY", "OTHER")) category else "OTHER"

            userDoc(verifiedUid).collection("app_goals").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "appName" to cleanName,
                    "packageName" to packageName.trim().take(160),
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(5, 600),
                    "distractionAlertEnabled" to distractionAlertEnabled,
                    "category" to cleanCategory,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleAppGoalAlert(goalId: String, enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/app_goals/$goalId"
        return try {
            val verifiedUid = requireUserId()
            require(goalId.isNotBlank())
            userDoc(verifiedUid).collection("app_goals").document(goalId).update(
                mapOf(
                    "distractionAlertEnabled" to enabled,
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

    suspend fun deleteAppGoal(goalId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/app_goals/$goalId"
        return try {
            val verifiedUid = requireUserId()
            require(goalId.isNotBlank())
            userDoc(verifiedUid).collection("app_goals").document(goalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Unlimited Automated Focus & Block Schedules ---

    fun observeFocusSchedules(userId: String): Flow<List<FocusSchedule>> = flow {
        val path = "users/$userId/focus_schedules"
        emitAll(
            userDoc(userId).collection("focus_schedules")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FocusSchedule::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<FocusSchedule> { it.enabled }.thenBy { it.startTime })
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addFocusSchedule(
        title: String,
        scheduleType: String,
        startTime: String,
        endTime: String,
        daysMask: String,
        blockedCategories: String,
        strictMode: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/focus_schedules"
        return try {
            val verifiedUid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Schedule title cannot be empty" }
            val cleanType = if (scheduleType in listOf("STUDY_BLOCK", "BEDTIME_SHIELD", "EXAM_LOCKDOWN", "SHORTS_DETOX")) {
                scheduleType
            } else "STUDY_BLOCK"
            val cleanStart = startTime.trim().ifBlank { "06:00" }.take(10)
            val cleanEnd = endTime.trim().ifBlank { "08:00" }.take(10)
            val cleanDays = daysMask.trim().ifBlank { "1,2,3,4,5,6,7" }.take(30)
            val cleanCats = blockedCategories.trim().ifBlank { "SOCIAL,VIDEO,GAMING" }.take(120)

            userDoc(verifiedUid).collection("focus_schedules").document().set(
                mapOf(
                    "userId" to verifiedUid,
                    "title" to cleanTitle,
                    "scheduleType" to cleanType,
                    "startTime" to cleanStart,
                    "endTime" to cleanEnd,
                    "daysMask" to cleanDays,
                    "blockedCategories" to cleanCats,
                    "strictMode" to strictMode,
                    "enabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun loadStarterFocusSchedules(existing: List<FocusSchedule>): Result<Int> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/focus_schedules"
        return try {
            val verifiedUid = requireUserId()
            val presets = listOf(
                Triple("Morning Deep Study", "STUDY_BLOCK", "06:00" to "08:00"),
                Triple("Evening Homework Shield", "SHORTS_DETOX", "17:30" to "20:00"),
                Triple("Bedtime Digital Sunset", "BEDTIME_SHIELD", "22:30" to "06:30")
            )
            val existingTitles = existing.map { it.title.lowercase() }.toSet()
            val toInsert = presets.filter { it.first.lowercase() !in existingTitles }
            if (toInsert.isEmpty()) return Result.success(0)

            val batch = db.batch()
            val col = userDoc(verifiedUid).collection("focus_schedules")
            for ((title, type, times) in toInsert) {
                batch.set(
                    col.document(),
                    mapOf(
                        "userId" to verifiedUid,
                        "title" to title,
                        "scheduleType" to type,
                        "startTime" to times.first,
                        "endTime" to times.second,
                        "daysMask" to if (type == "BEDTIME_SHIELD") "1,2,3,4,5,6,7" else "1,2,3,4,5,6",
                        "blockedCategories" to if (type == "SHORTS_DETOX") "SOCIAL,VIDEO" else "SOCIAL,VIDEO,GAMING",
                        "strictMode" to (type != "SHORTS_DETOX"),
                        "enabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(toInsert.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFocusScheduleEnabled(scheduleId: String, enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/focus_schedules/$scheduleId"
        return try {
            val verifiedUid = requireUserId()
            require(scheduleId.isNotBlank())
            userDoc(verifiedUid).collection("focus_schedules").document(scheduleId).update(
                mapOf(
                    "enabled" to enabled,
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

    suspend fun toggleFocusScheduleStrict(scheduleId: String, strictMode: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/focus_schedules/$scheduleId"
        return try {
            val verifiedUid = requireUserId()
            require(scheduleId.isNotBlank())
            userDoc(verifiedUid).collection("focus_schedules").document(scheduleId).update(
                mapOf(
                    "strictMode" to strictMode,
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

    suspend fun deleteFocusSchedule(scheduleId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/focus_schedules/$scheduleId"
        return try {
            val verifiedUid = requireUserId()
            require(scheduleId.isNotBlank())
            userDoc(verifiedUid).collection("focus_schedules").document(scheduleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun todayDateKey(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Date())
        }

        fun yesterdayDateKey(): String {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(cal.time)
        }

        fun daysFromNowKey(days: Int): String {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(cal.time)
        }
    }
}
