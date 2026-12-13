package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.FocusAudioEngine
import com.example.core.FocusAudioState
import com.example.core.FocusDndHelper
import com.example.core.FocusSoundscape
import com.example.core.ScreenTimeManager
import com.example.core.ScreenTimeReport
import com.example.core.StudyReminderHelper
import com.example.data.AppUsageGoal
import com.example.data.ChapterProgress
import com.example.data.ExamItem
import com.example.data.FocusSchedule
import com.example.data.FocusSession
import com.example.data.QuizAttempt
import com.example.data.StudentProfile
import com.example.data.StudyNote
import com.example.data.StudyRepository
import com.example.data.StudyTask
import com.example.data.TimetableSlot
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PomodoroPreset(
    val modeKey: String,
    val label: String,
    val focusMinutes: Int,
    val breakMinutes: Int,
    val isStopwatch: Boolean = false
) {
    CLASSIC_25_5("POMODORO_25", "25/5", 25, 5),
    DEEP_50_10("DEEP_50", "50/10", 50, 10),
    ULTRADIAN_90_20("ULTRADIAN_90", "90/20", 90, 20),
    FLOW_STOPWATCH("FLOW_STOPWATCH", "Flow ∞", 0, 0, isStopwatch = true),
    CUSTOM("CUSTOM", "Custom", 40, 10)
}

enum class TimerPhase {
    FOCUS,
    BREAK
}

data class FocusTimerState(
    val preset: PomodoroPreset = PomodoroPreset.CLASSIC_25_5,
    val customFocusMinutes: Int = 40,
    val customBreakMinutes: Int = 10,
    val selectedSubject: String = "Mathematics",
    val phase: TimerPhase = TimerPhase.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedStopwatchSeconds: Int = 0,
    val running: Boolean = false,
    val distractionFreeActive: Boolean = false,
    val strictModeEnabled: Boolean = false,
    val dndActive: Boolean = false,
    val completedSessionsToday: Int = 0
)

data class DayStudyStat(
    val dateKey: String,
    val dayLabel: String,
    val minutes: Int
)

class StudyHubViewModel(
    private val repository: StudyRepository,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "StudyHubVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<StudentProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val sessionsState: StateFlow<UiState<List<FocusSession>>> =
        repository.observeFocusSessions(currentUserId).toUiState("focus sessions")

    val tasksState: StateFlow<UiState<List<StudyTask>>> =
        repository.observeTasks(currentUserId).toUiState("study tasks")

    val examsState: StateFlow<UiState<List<ExamItem>>> =
        repository.observeExams(currentUserId).toUiState("exams")

    val timetableState: StateFlow<UiState<List<TimetableSlot>>> =
        repository.observeTimetable(currentUserId).toUiState("timetable")

    val chaptersState: StateFlow<UiState<List<ChapterProgress>>> =
        repository.observeChapters(currentUserId).toUiState("chapters")

    val notesState: StateFlow<UiState<List<StudyNote>>> =
        repository.observeNotes(currentUserId).toUiState("notes")

    val quizAttemptsState: StateFlow<UiState<List<QuizAttempt>>> =
        repository.observeQuizAttempts(currentUserId).toUiState("quiz history")

    val appGoalsState: StateFlow<UiState<List<AppUsageGoal>>> =
        repository.observeAppGoals(currentUserId).toUiState("app usage goals")

    val focusSchedulesState: StateFlow<UiState<List<FocusSchedule>>> =
        repository.observeFocusSchedules(currentUserId).toUiState("focus schedules")

    private val audioEngine = FocusAudioEngine()
    val audioState: StateFlow<FocusAudioState> = audioEngine.state

    private val _timerState = MutableStateFlow(FocusTimerState())
    val timerState: StateFlow<FocusTimerState> = _timerState.asStateFlow()

    private val _screenTimeReport = MutableStateFlow(ScreenTimeReport())
    val screenTimeReport: StateFlow<ScreenTimeReport> = _screenTimeReport.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureProfileExists()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun showMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    // --- Screen Time Management ---

    fun refreshScreenTime(context: Context) {
        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                ScreenTimeManager.loadReport(context.applicationContext)
            }
            _screenTimeReport.value = report
        }
    }

    // --- Science-Backed Focus Soundscapes ---

    fun selectSoundscape(soundscape: FocusSoundscape) {
        audioEngine.selectSoundscape(soundscape)
    }

    fun toggleAudioPlayPause() {
        audioEngine.togglePlayPause()
    }

    fun setAudioVolume(volume: Float) {
        audioEngine.setVolume(volume)
    }

    // --- Pomodoro, Ultradian, Flow Stopwatch & Strict Mode Engine ---

    fun selectPreset(preset: PomodoroPreset) {
        if (_timerState.value.running) return
        val focusMins = if (preset == PomodoroPreset.CUSTOM) _timerState.value.customFocusMinutes else preset.focusMinutes
        val seconds = focusMins * 60
        _timerState.update {
            it.copy(
                preset = preset,
                phase = TimerPhase.FOCUS,
                totalSeconds = seconds,
                remainingSeconds = seconds,
                elapsedStopwatchSeconds = 0
            )
        }
    }

    fun updateCustomDurations(focusMinutes: Int, breakMinutes: Int) {
        val cleanFocus = focusMinutes.coerceIn(5, 180)
        val cleanBreak = breakMinutes.coerceIn(1, 45)
        _timerState.update { current ->
            val seconds = if (current.preset == PomodoroPreset.CUSTOM && !current.running) {
                if (current.phase == TimerPhase.FOCUS) cleanFocus * 60 else cleanBreak * 60
            } else current.totalSeconds
            current.copy(
                customFocusMinutes = cleanFocus,
                customBreakMinutes = cleanBreak,
                totalSeconds = seconds,
                remainingSeconds = if (!current.running && current.preset == PomodoroPreset.CUSTOM) seconds else current.remainingSeconds
            )
        }
    }

    fun selectTimerSubject(subject: String) {
        _timerState.update { it.copy(selectedSubject = subject) }
    }

    fun toggleStrictMode(enabled: Boolean) {
        if (_timerState.value.running && _timerState.value.strictModeEnabled && !enabled) {
            showMessage("Strict Focus Lock is active until this session finishes or you complete the unlock challenge.")
            return
        }
        _timerState.update { it.copy(strictModeEnabled = enabled) }
    }

    fun toggleDistractionFreeMode(enabled: Boolean) {
        _timerState.update { it.copy(distractionFreeActive = enabled) }
    }

    fun startOrPauseTimer(
        context: Context,
        breakRemindersEnabled: Boolean,
        autoDndEnabled: Boolean = false
    ) {
        val appContext = context.applicationContext
        val current = _timerState.value
        if (current.running) {
            if (current.strictModeEnabled && current.phase == TimerPhase.FOCUS) {
                showMessage("Strict Focus Mode prevents pausing mid-session. Stay in flow!")
                return
            }
            timerJob?.cancel()
            timerJob = null
            if (current.dndActive) FocusDndHelper.restoreDnd(appContext)
            _timerState.update { it.copy(running = false, dndActive = false) }
            return
        }

        val dndTurnedOn = if (autoDndEnabled && current.phase == TimerPhase.FOCUS) {
            FocusDndHelper.enableFocusDnd(appContext)
        } else false

        val shouldAutoFullscreen = current.strictModeEnabled && current.phase == TimerPhase.FOCUS

        _timerState.update {
            it.copy(
                running = true,
                dndActive = dndTurnedOn,
                distractionFreeActive = it.distractionFreeActive || shouldAutoFullscreen
            )
        }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            if (_timerState.value.preset.isStopwatch && _timerState.value.phase == TimerPhase.FOCUS) {
                // Count-up Flow Stopwatch mode
                while (_timerState.value.running) {
                    delay(1000L)
                    _timerState.update { state ->
                        if (!state.running) state
                        else state.copy(elapsedStopwatchSeconds = state.elapsedStopwatchSeconds + 1)
                    }
                }
            } else {
                while (_timerState.value.running && _timerState.value.remainingSeconds > 0) {
                    delay(1000L)
                    _timerState.update { state ->
                        if (!state.running) state
                        else state.copy(remainingSeconds = (state.remainingSeconds - 1).coerceAtLeast(0))
                    }
                }
                val finishedState = _timerState.value
                if (finishedState.running && finishedState.remainingSeconds == 0) {
                    onTimerPhaseCompleted(appContext, breakRemindersEnabled)
                }
            }
        }
    }

    fun forceEmergencyExitStrictSession(context: Context) {
        val appContext = context.applicationContext
        timerJob?.cancel()
        timerJob = null
        if (_timerState.value.dndActive) FocusDndHelper.restoreDnd(appContext)
        _timerState.update { state ->
            val durationMins = currentPhaseDurationMinutes(state)
            state.copy(
                running = false,
                distractionFreeActive = false,
                dndActive = false,
                totalSeconds = durationMins * 60,
                remainingSeconds = durationMins * 60,
                elapsedStopwatchSeconds = 0
            )
        }
        showMessage("Strict session ended early. Take a breath and jump back when ready!")
    }

    fun resetTimer(context: Context? = null) {
        val current = _timerState.value
        if (current.running && current.strictModeEnabled && current.phase == TimerPhase.FOCUS) {
            showMessage("Strict Mode is active! Use Emergency Unlock inside the Focus Overlay if needed.")
            return
        }
        timerJob?.cancel()
        timerJob = null
        if (current.dndActive && context != null) {
            FocusDndHelper.restoreDnd(context.applicationContext)
        }
        _timerState.update { state ->
            val durationMins = currentPhaseDurationMinutes(state)
            state.copy(
                running = false,
                dndActive = false,
                totalSeconds = durationMins * 60,
                remainingSeconds = durationMins * 60,
                elapsedStopwatchSeconds = 0
            )
        }
    }

    fun completeFocusSessionEarly(context: Context, breakRemindersEnabled: Boolean) {
        val appContext = context.applicationContext
        val state = _timerState.value
        if (state.phase != TimerPhase.FOCUS) {
            switchTimerPhase(TimerPhase.FOCUS)
            return
        }
        timerJob?.cancel()
        timerJob = null
        if (state.dndActive) FocusDndHelper.restoreDnd(appContext)

        val elapsedMinutes = if (state.preset.isStopwatch) {
            (state.elapsedStopwatchSeconds / 60).coerceAtLeast(1)
        } else {
            ((state.totalSeconds - state.remainingSeconds) / 60).coerceAtLeast(1)
        }
        val breakMins = if (state.preset == PomodoroPreset.CUSTOM) state.customBreakMinutes else state.preset.breakMinutes
        _timerState.update {
            it.copy(
                running = false,
                distractionFreeActive = false,
                dndActive = false,
                elapsedStopwatchSeconds = 0
            )
        }
        viewModelScope.launch {
            val profile = (profileState.value as? UiState.Success)?.data
            val res = repository.logFocusSession(
                subject = state.selectedSubject,
                mode = state.preset.modeKey,
                durationMinutes = elapsedMinutes,
                breakMinutes = breakMins,
                distractionFree = state.distractionFreeActive || state.strictModeEnabled,
                currentProfile = profile
            )
            if (res.isSuccess) {
                StudyReminderHelper.vibrateGentle(appContext)
                if (breakRemindersEnabled) {
                    StudyReminderHelper.sendNotification(
                        appContext,
                        101,
                        "Focus Session Logged!",
                        "Great work on ${state.selectedSubject} ($elapsedMinutes min)."
                    )
                }
                showMessage("Logged $elapsedMinutes min of ${state.selectedSubject}!")
                if (!state.preset.isStopwatch) {
                    switchTimerPhase(TimerPhase.BREAK)
                }
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Could not save session.")
            }
        }
    }

    fun switchTimerPhase(nextPhase: TimerPhase) {
        if (_timerState.value.running && _timerState.value.strictModeEnabled) return
        timerJob?.cancel()
        timerJob = null
        _timerState.update { state ->
            val updated = state.copy(phase = nextPhase, running = false, elapsedStopwatchSeconds = 0)
            val mins = currentPhaseDurationMinutes(updated)
            updated.copy(totalSeconds = mins * 60, remainingSeconds = mins * 60)
        }
    }

    fun launchScheduledFocusSession(
        schedule: FocusSchedule,
        context: Context,
        breakRemindersEnabled: Boolean,
        autoDndEnabled: Boolean
    ) {
        timerJob?.cancel()
        timerJob = null
        val preset = when (schedule.scheduleType) {
            "EXAM_LOCKDOWN" -> PomodoroPreset.ULTRADIAN_90_20
            "STUDY_BLOCK" -> PomodoroPreset.DEEP_50_10
            else -> PomodoroPreset.CLASSIC_25_5
        }
        val secs = preset.focusMinutes * 60
        _timerState.update {
            it.copy(
                preset = preset,
                selectedSubject = schedule.title.take(32),
                phase = TimerPhase.FOCUS,
                totalSeconds = secs,
                remainingSeconds = secs,
                elapsedStopwatchSeconds = 0,
                running = false,
                strictModeEnabled = schedule.strictMode,
                distractionFreeActive = true
            )
        }
        startOrPauseTimer(context, breakRemindersEnabled, autoDndEnabled)
        showMessage("Started '${schedule.title}'${if (schedule.strictMode) " in Strict Focus Mode" else ""}!")
    }

    private suspend fun onTimerPhaseCompleted(appContext: Context, breakRemindersEnabled: Boolean) {
        val state = _timerState.value
        if (state.dndActive) FocusDndHelper.restoreDnd(appContext)
        StudyReminderHelper.vibrateGentle(appContext)
        if (state.phase == TimerPhase.FOCUS) {
            val focusMins = if (state.preset == PomodoroPreset.CUSTOM) state.customFocusMinutes else state.preset.focusMinutes
            val breakMins = if (state.preset == PomodoroPreset.CUSTOM) state.customBreakMinutes else state.preset.breakMinutes
            val profile = (profileState.value as? UiState.Success)?.data
            val res = repository.logFocusSession(
                subject = state.selectedSubject,
                mode = state.preset.modeKey,
                durationMinutes = focusMins,
                breakMinutes = breakMins,
                distractionFree = state.distractionFreeActive || state.strictModeEnabled,
                currentProfile = profile
            )
            if (breakRemindersEnabled) {
                StudyReminderHelper.sendNotification(
                    appContext,
                    102,
                    "Focus Session Complete!",
                    "You studied ${state.selectedSubject} for $focusMins min. Enjoy a $breakMins min break!"
                )
            }
            if (res.isSuccess) {
                showMessage("Focus complete! +$focusMins min saved to your streak.")
            }
            _timerState.update {
                it.copy(
                    running = false,
                    distractionFreeActive = false,
                    dndActive = false,
                    phase = TimerPhase.BREAK,
                    totalSeconds = breakMins * 60,
                    remainingSeconds = breakMins * 60,
                    completedSessionsToday = it.completedSessionsToday + 1
                )
            }
        } else {
            if (breakRemindersEnabled) {
                StudyReminderHelper.sendNotification(
                    appContext,
                    103,
                    "Break Over — Ready to Focus?",
                    "Jump back into ${state.selectedSubject} with Padhai Hub."
                )
            }
            showMessage("Break finished! Ready for your next focus session.")
            val focusMins = if (state.preset == PomodoroPreset.CUSTOM) state.customFocusMinutes else state.preset.focusMinutes
            _timerState.update {
                it.copy(
                    running = false,
                    dndActive = false,
                    phase = TimerPhase.FOCUS,
                    totalSeconds = focusMins * 60,
                    remainingSeconds = focusMins * 60
                )
            }
        }
    }

    private fun currentPhaseDurationMinutes(state: FocusTimerState): Int = when (state.phase) {
        TimerPhase.FOCUS -> if (state.preset == PomodoroPreset.CUSTOM) state.customFocusMinutes else state.preset.focusMinutes
        TimerPhase.BREAK -> if (state.preset == PomodoroPreset.CUSTOM) state.customBreakMinutes else state.preset.breakMinutes
    }

    // --- Profile Mutations ---

    fun updateProfile(
        displayName: String,
        studentClass: String,
        board: String,
        stream: String,
        preferredLanguage: String,
        dailyGoalMinutes: Int
    ) {
        viewModelScope.launch {
            val res = repository.updateProfilePreferences(
                displayName = displayName,
                studentClass = studentClass,
                board = board,
                stream = stream,
                preferredLanguage = preferredLanguage,
                dailyGoalMinutes = dailyGoalMinutes
            )
            showMessage(
                if (res.isSuccess) "Profile updated and synced."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to update profile."
            )
        }
    }

    // --- Tasks & Homework ---

    fun addTask(
        title: String,
        subject: String,
        taskType: String,
        priority: String,
        dueDate: String,
        reminderTime: String,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addTask(title, subject, taskType, priority, dueDate, reminderTime, notes)
            showMessage(
                if (res.isSuccess) "Task added to planner."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to add task."
            )
        }
    }

    fun toggleTask(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleTaskCompleted(taskId, completed)
            if (res.isFailure) {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to update task.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(taskId)
            showMessage(if (res.isSuccess) "Task deleted." else "Failed to delete task.")
        }
    }

    // --- Exams ---

    fun addExam(
        title: String,
        subject: String,
        examDateMillis: Long,
        syllabusNotes: String,
        targetScore: Int
    ) {
        viewModelScope.launch {
            val res = repository.addExam(title, subject, examDateMillis, syllabusNotes, targetScore)
            showMessage(
                if (res.isSuccess) "Exam countdown added."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to add exam."
            )
        }
    }

    fun deleteExam(examId: String) {
        viewModelScope.launch {
            val res = repository.deleteExam(examId)
            showMessage(if (res.isSuccess) "Exam removed." else "Failed to remove exam.")
        }
    }

    // --- Timetable ---

    fun addTimetableSlot(
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        subject: String,
        topic: String,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.addTimetableSlot(dayOfWeek, startTime, endTime, subject, topic, reminderEnabled)
            showMessage(
                if (res.isSuccess) "Timetable slot saved."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to save slot."
            )
        }
    }

    fun toggleTimetableReminder(slotId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleTimetableReminder(slotId, enabled)
        }
    }

    fun deleteTimetableSlot(slotId: String) {
        viewModelScope.launch {
            val res = repository.deleteTimetableSlot(slotId)
            showMessage(if (res.isSuccess) "Timetable slot removed." else "Failed to delete slot.")
        }
    }

    // --- Chapters & Revision Planner ---

    fun addChapter(subject: String, chapterTitle: String, studentClass: String, board: String) {
        viewModelScope.launch {
            val res = repository.addChapter(subject, chapterTitle, studentClass, board)
            showMessage(
                if (res.isSuccess) "Chapter added."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to add chapter."
            )
        }
    }

    fun loadStarterSyllabus(studentClass: String, board: String, stream: String) {
        viewModelScope.launch {
            val existing = (chaptersState.value as? UiState.Success)?.data.orEmpty()
            val res = repository.loadStarterSyllabus(studentClass, board, stream, existing)
            val added = res.getOrNull()
            showMessage(
                when {
                    added == null -> res.exceptionOrNull()?.localizedMessage ?: "Could not load syllabus."
                    added == 0 -> "$studentClass syllabus chapters are already in your tracker."
                    else -> "Loaded $added $studentClass ($board) chapters!"
                }
            )
        }
    }

    fun updateChapter(
        chapterId: String,
        progressPercent: Int,
        revisionCount: Int,
        nextRevisionDate: String
    ) {
        viewModelScope.launch {
            val res = repository.updateChapterProgress(chapterId, progressPercent, revisionCount, nextRevisionDate)
            if (res.isFailure) {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to update chapter.")
            }
        }
    }

    fun logChapterRevision(chapter: ChapterProgress) {
        val nextCount = chapter.revisionCount + 1
        val spacingDays = when (nextCount) {
            1 -> 2
            2 -> 5
            3 -> 10
            else -> 21
        }
        val nextDate = StudyRepository.daysFromNowKey(spacingDays)
        val pct = if (chapter.progressPercent < 100) 100 else chapter.progressPercent
        updateChapter(chapter.id, pct, nextCount, nextDate)
        showMessage("Revision #$nextCount logged! Next revision scheduled for $nextDate.")
    }

    fun deleteChapter(chapterId: String) {
        viewModelScope.launch {
            val res = repository.deleteChapter(chapterId)
            showMessage(if (res.isSuccess) "Chapter deleted." else "Failed to delete chapter.")
        }
    }

    // --- Study Notes ---

    fun saveNote(title: String, subject: String, chapter: String, content: String, source: String = "MANUAL") {
        viewModelScope.launch {
            val res = repository.saveNote(title, subject, chapter, content, source)
            showMessage(
                if (res.isSuccess) "Note saved to your Notes Vault!"
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to save note."
            )
        }
    }

    fun toggleNotePinned(noteId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.toggleNotePinned(noteId, pinned)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            val res = repository.deleteNote(noteId)
            showMessage(if (res.isSuccess) "Note deleted." else "Failed to delete note.")
        }
    }

    // --- Screen Time App Usage Goals ---

    fun addAppGoal(appName: String, packageName: String, dailyLimitMinutes: Int, category: String) {
        viewModelScope.launch {
            val res = repository.addAppGoal(appName, packageName, dailyLimitMinutes, category, true)
            showMessage(
                if (res.isSuccess) "App usage limit saved for $appName."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to save app goal."
            )
        }
    }

    fun toggleAppGoalAlert(goalId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAppGoalAlert(goalId, enabled)
        }
    }

    fun deleteAppGoal(goalId: String) {
        viewModelScope.launch {
            val res = repository.deleteAppGoal(goalId)
            showMessage(if (res.isSuccess) "App limit removed." else "Failed to remove app limit.")
        }
    }

    // --- Unlimited Automated Focus Schedules ---

    fun addFocusSchedule(
        title: String,
        scheduleType: String,
        startTime: String,
        endTime: String,
        daysMask: String,
        blockedCategories: String,
        strictMode: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.addFocusSchedule(
                title = title,
                scheduleType = scheduleType,
                startTime = startTime,
                endTime = endTime,
                daysMask = daysMask,
                blockedCategories = blockedCategories,
                strictMode = strictMode
            )
            showMessage(
                if (res.isSuccess) "Automated schedule '$title' saved!"
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to save schedule."
            )
        }
    }

    fun loadStarterFocusSchedules() {
        viewModelScope.launch {
            val existing = (focusSchedulesState.value as? UiState.Success)?.data.orEmpty()
            val res = repository.loadStarterFocusSchedules(existing)
            val added = res.getOrNull()
            showMessage(
                when {
                    added == null -> res.exceptionOrNull()?.localizedMessage ?: "Could not load starter schedules."
                    added == 0 -> "Starter focus schedules are already set up."
                    else -> "Loaded $added automated focus schedules for free!"
                }
            )
        }
    }

    fun toggleFocusScheduleEnabled(scheduleId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleFocusScheduleEnabled(scheduleId, enabled)
        }
    }

    fun toggleFocusScheduleStrict(scheduleId: String, strictMode: Boolean) {
        viewModelScope.launch {
            repository.toggleFocusScheduleStrict(scheduleId, strictMode)
        }
    }

    fun deleteFocusSchedule(scheduleId: String) {
        viewModelScope.launch {
            val res = repository.deleteFocusSchedule(scheduleId)
            showMessage(if (res.isSuccess) "Schedule deleted." else "Failed to delete schedule.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        audioEngine.release()
    }
}
