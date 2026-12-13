package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.LocalAppSettings
import com.example.core.ThemeMode
import com.example.core.ThemePreferences
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.AiStudyRepository
import com.example.data.StudyRepository
import com.example.data.UiState
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.StudyHubScreen
import com.example.ui.theme.PadhaiHubTheme
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.StudyHubViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class PadhaiTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    FOCUS("Focus", Icons.Filled.Timer, Icons.Outlined.Timer, "nav_focus"),
    AI("AI Tutor", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
    PLANNER("Planner", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_planner"),
    LIBRARY("Library", Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_library")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
            val localSettings by themePrefs.settingsFlow.collectAsStateWithLifecycle(
                initialValue = LocalAppSettings()
            )
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (localSettings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            PadhaiHubTheme(
                darkTheme = useDarkTheme,
                palette = localSettings.themePalette
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PadhaiHubRoot(
                        localSettings = localSettings,
                        isDarkTheme = useDarkTheme,
                        themePrefs = themePrefs
                    )
                }
            }
        }
    }
}

@Composable
private fun PadhaiHubRoot(
    localSettings: LocalAppSettings,
    isDarkTheme: Boolean,
    themePrefs: ThemePreferences
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        key(user.uid) {
            AuthenticatedPadhaiHubApp(
                currentUserId = user.uid,
                localSettings = localSettings,
                isDarkTheme = isDarkTheme,
                themePrefs = themePrefs
            )
        }
    }
}

@Composable
private fun AuthenticatedPadhaiHubApp(
    currentUserId: String,
    localSettings: LocalAppSettings,
    isDarkTheme: Boolean,
    themePrefs: ThemePreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val studyViewModel: StudyHubViewModel = viewModel(
        key = "study_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudyHubViewModel(StudyRepository(db), currentUserId)
            }
        }
    )

    val aiViewModel: AiAssistantViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AiAssistantViewModel(AiStudyRepository(), StudyRepository(db))
            }
        }
    )

    val profileState by studyViewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by studyViewModel.sessionsState.collectAsStateWithLifecycle()
    val tasksState by studyViewModel.tasksState.collectAsStateWithLifecycle()
    val examsState by studyViewModel.examsState.collectAsStateWithLifecycle()
    val timerState by studyViewModel.timerState.collectAsStateWithLifecycle()
    val screenTimeReport by studyViewModel.screenTimeReport.collectAsStateWithLifecycle()
    val studyFeedback by studyViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val aiFeedback by aiViewModel.aiFeedback.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val exams = (examsState as? UiState.Success)?.data.orEmpty()

    var currentTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var focusSubTabRequest by rememberSaveable { mutableIntStateOf(0) }
    var librarySubTabRequest by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        studyViewModel.refreshScreenTime(context)
    }

    LaunchedEffect(profile?.preferredLanguage) {
        profile?.preferredLanguage?.let { lang ->
            if (lang.isNotBlank()) aiViewModel.setLanguage(lang)
        }
    }

    LaunchedEffect(studyFeedback) {
        val msg = studyFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            studyViewModel.clearFeedback()
        }
    }

    LaunchedEffect(aiFeedback) {
        val msg = aiFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            aiViewModel.clearFeedback()
        }
    }

    // Handle Back button on non-Home tabs to return to Dashboard cleanly
    if (currentTabIndex != 0 && !timerState.distractionFreeActive) {
        BackHandler { currentTabIndex = 0 }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val activeTab = PadhaiTab.entries[currentTabIndex]

        val renderContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Box(modifier = contentModifier) {
                when (activeTab) {
                    PadhaiTab.HOME -> DashboardScreen(
                        profile = profile,
                        sessions = sessions,
                        tasks = tasks,
                        exams = exams,
                        timerState = timerState,
                        screenTimeReport = screenTimeReport,
                        currentThemeMode = localSettings.themeMode,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = {
                            val next = if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK
                            scope.launch { themePrefs.setThemeMode(next) }
                        },
                        onOpenFocus = {
                            focusSubTabRequest = 0
                            currentTabIndex = PadhaiTab.FOCUS.ordinal
                        },
                        onOpenScreenTime = {
                            focusSubTabRequest = 2
                            currentTabIndex = PadhaiTab.FOCUS.ordinal
                        },
                        onOpenAiTutor = { currentTabIndex = PadhaiTab.AI.ordinal },
                        onOpenPlanner = { currentTabIndex = PadhaiTab.PLANNER.ordinal },
                        onOpenProfile = {
                            librarySubTabRequest = 2
                            currentTabIndex = PadhaiTab.LIBRARY.ordinal
                        },
                        onToggleTask = studyViewModel::toggleTask
                    )

                    PadhaiTab.FOCUS -> {
                        val appGoalsState by studyViewModel.appGoalsState.collectAsStateWithLifecycle()
                        val focusSchedulesState by studyViewModel.focusSchedulesState.collectAsStateWithLifecycle()
                        val audioState by studyViewModel.audioState.collectAsStateWithLifecycle()
                        val appGoals = (appGoalsState as? UiState.Success)?.data.orEmpty()
                        val focusSchedules = (focusSchedulesState as? UiState.Success)?.data.orEmpty()
                        FocusScreen(
                            initialTab = focusSubTabRequest,
                            profile = profile,
                            timerState = timerState,
                            audioState = audioState,
                            sessions = sessions,
                            screenTimeReport = screenTimeReport,
                            appGoals = appGoals,
                            focusSchedules = focusSchedules,
                            breakRemindersEnabled = localSettings.breakRemindersEnabled,
                            autoDndEnabled = localSettings.autoDndEnabled,
                            mindfulPauseSeconds = localSettings.mindfulPauseSeconds,
                            shortsDetoxEnabled = localSettings.shortsDetoxEnabled,
                            onSelectPreset = studyViewModel::selectPreset,
                            onUpdateCustomDurations = studyViewModel::updateCustomDurations,
                            onSelectSubject = studyViewModel::selectTimerSubject,
                            onToggleStrictMode = studyViewModel::toggleStrictMode,
                            onStartOrPause = {
                                studyViewModel.startOrPauseTimer(
                                    context = context,
                                    breakRemindersEnabled = localSettings.breakRemindersEnabled,
                                    autoDndEnabled = localSettings.autoDndEnabled
                                )
                            },
                            onReset = { studyViewModel.resetTimer(context) },
                            onCompleteEarly = {
                                studyViewModel.completeFocusSessionEarly(context, localSettings.breakRemindersEnabled)
                            },
                            onEmergencyExitStrict = {
                                studyViewModel.forceEmergencyExitStrictSession(context)
                            },
                            onSwitchPhase = studyViewModel::switchTimerPhase,
                            onToggleDistractionFree = studyViewModel::toggleDistractionFreeMode,
                            onToggleBreakReminders = { enabled ->
                                scope.launch { themePrefs.setBreakReminders(enabled) }
                            },
                            onToggleAutoDnd = { enabled ->
                                scope.launch { themePrefs.setAutoDndEnabled(enabled) }
                            },
                            onToggleShortsDetox = { enabled ->
                                scope.launch { themePrefs.setShortsDetoxEnabled(enabled) }
                            },
                            onSetMindfulPauseSeconds = { secs ->
                                scope.launch { themePrefs.setMindfulPauseSeconds(secs) }
                            },
                            onSelectSoundscape = studyViewModel::selectSoundscape,
                            onToggleAudioPlayPause = studyViewModel::toggleAudioPlayPause,
                            onSetAudioVolume = studyViewModel::setAudioVolume,
                            onRefreshScreenTime = { studyViewModel.refreshScreenTime(context) },
                            onAddAppGoal = studyViewModel::addAppGoal,
                            onToggleAppGoalAlert = studyViewModel::toggleAppGoalAlert,
                            onDeleteAppGoal = studyViewModel::deleteAppGoal,
                            onLoadStarterSchedules = studyViewModel::loadStarterFocusSchedules,
                            onAddSchedule = studyViewModel::addFocusSchedule,
                            onToggleScheduleEnabled = studyViewModel::toggleFocusScheduleEnabled,
                            onToggleScheduleStrict = studyViewModel::toggleFocusScheduleStrict,
                            onDeleteSchedule = studyViewModel::deleteFocusSchedule,
                            onLaunchScheduledSession = { schedule ->
                                studyViewModel.launchScheduledFocusSession(
                                    schedule = schedule,
                                    context = context,
                                    breakRemindersEnabled = localSettings.breakRemindersEnabled,
                                    autoDndEnabled = localSettings.autoDndEnabled
                                )
                            }
                        )
                    }

                    PadhaiTab.AI -> {
                        val aiMode by aiViewModel.selectedMode.collectAsStateWithLifecycle()
                        val aiLanguage by aiViewModel.selectedLanguage.collectAsStateWithLifecycle()
                        val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
                        val isGeneratingChat by aiViewModel.isGeneratingChat.collectAsStateWithLifecycle()
                        val quizState by aiViewModel.quizState.collectAsStateWithLifecycle()
                        val quizHistoryState by studyViewModel.quizAttemptsState.collectAsStateWithLifecycle()
                        val quizHistory = (quizHistoryState as? UiState.Success)?.data.orEmpty()
                        AiAssistantScreen(
                            profile = profile,
                            selectedMode = aiMode,
                            selectedLanguage = aiLanguage,
                            messages = aiMessages,
                            isGeneratingChat = isGeneratingChat,
                            quizState = quizState,
                            quizHistory = quizHistory,
                            onSelectMode = aiViewModel::setMode,
                            onSelectLanguage = aiViewModel::setLanguage,
                            onSendPrompt = { prompt, bmp ->
                                aiViewModel.sendStudyPrompt(
                                    prompt = prompt,
                                    studentClass = profile?.studentClass ?: "Class 10",
                                    board = profile?.board ?: "CBSE",
                                    attachedImage = bmp
                                )
                            },
                            onClearChat = aiViewModel::clearChat,
                            onSaveNote = aiViewModel::saveAssistantResponseToNotes,
                            onGenerateQuiz = aiViewModel::generateQuiz,
                            onSelectQuizOption = aiViewModel::selectQuizOption,
                            onNextQuizQuestion = aiViewModel::nextQuizQuestion,
                            onResetQuiz = aiViewModel::resetQuizToSetup
                        )
                    }

                    PadhaiTab.PLANNER -> {
                        val timetableState by studyViewModel.timetableState.collectAsStateWithLifecycle()
                        val timetable = (timetableState as? UiState.Success)?.data.orEmpty()
                        PlannerScreen(
                            tasks = tasks,
                            timetable = timetable,
                            exams = exams,
                            onAddTask = studyViewModel::addTask,
                            onToggleTask = studyViewModel::toggleTask,
                            onDeleteTask = studyViewModel::deleteTask,
                            onAddTimetableSlot = studyViewModel::addTimetableSlot,
                            onToggleSlotReminder = studyViewModel::toggleTimetableReminder,
                            onDeleteSlot = studyViewModel::deleteTimetableSlot,
                            onAddExam = studyViewModel::addExam,
                            onDeleteExam = studyViewModel::deleteExam
                        )
                    }

                    PadhaiTab.LIBRARY -> {
                        val chaptersState by studyViewModel.chaptersState.collectAsStateWithLifecycle()
                        val notesState by studyViewModel.notesState.collectAsStateWithLifecycle()
                        val chapters = (chaptersState as? UiState.Success)?.data.orEmpty()
                        val notes = (notesState as? UiState.Success)?.data.orEmpty()
                        StudyHubScreen(
                            initialTab = librarySubTabRequest,
                            profile = profile,
                            chapters = chapters,
                            notes = notes,
                            currentThemeMode = localSettings.themeMode,
                            currentThemePalette = localSettings.themePalette,
                            onSetThemeMode = { mode ->
                                scope.launch { themePrefs.setThemeMode(mode) }
                            },
                            onSetThemePalette = { palette ->
                                scope.launch { themePrefs.setThemePalette(palette) }
                            },
                            onLoadStarterSyllabus = studyViewModel::loadStarterSyllabus,
                            onAddChapter = studyViewModel::addChapter,
                            onUpdateChapterProgress = studyViewModel::updateChapter,
                            onLogRevision = studyViewModel::logChapterRevision,
                            onDeleteChapter = studyViewModel::deleteChapter,
                            onAddNote = { title, subject, chapter, content ->
                                studyViewModel.saveNote(title, subject, chapter, content, "MANUAL")
                            },
                            onToggleNotePinned = studyViewModel::toggleNotePinned,
                            onDeleteNote = studyViewModel::deleteNote,
                            onSaveProfile = studyViewModel::updateProfile,
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }

        if (timerState.distractionFreeActive) {
            renderContent(Modifier.fillMaxSize())
        } else if (useNavRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail {
                        PadhaiTab.entries.forEachIndexed { idx, tab ->
                            val selected = currentTabIndex == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTabIndex = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    renderContent(Modifier.weight(1f).fillMaxSize())
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar {
                        PadhaiTab.entries.forEachIndexed { idx, tab ->
                            val selected = currentTabIndex == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTabIndex = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                renderContent(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}
