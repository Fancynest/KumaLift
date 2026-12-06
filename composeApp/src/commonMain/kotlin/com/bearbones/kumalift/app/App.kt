package com.bearbones.kumalift.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.bearbones.kumalift.core.designsystem.GlassNavBar
import com.bearbones.kumalift.core.designsystem.GlassNavDestination
import com.bearbones.kumalift.core.designsystem.LocalKumaBottomNavClearance
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import com.bearbones.kumalift.core.ai.rememberAiSecretStore
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.media.deleteProgressPhotoFile
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.KumaLiftTheme
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.ProgressPhotoRepository
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.data.repository.WorkoutScheduleRepository
import com.bearbones.kumalift.data.repository.MesocycleRepository
import com.bearbones.kumalift.data.repository.DailyReadinessRepository
import com.bearbones.kumalift.data.repository.rememberDatabaseRepository
import com.bearbones.kumalift.data.repository.rememberExerciseRepository
import com.bearbones.kumalift.data.repository.rememberRoutineRepository
import com.bearbones.kumalift.data.repository.rememberSettingsRepository
import com.bearbones.kumalift.data.repository.rememberTrainingProgramRepository
import com.bearbones.kumalift.domain.ai.GeminiApiClient
import com.bearbones.kumalift.domain.ai.KumaAiAgentService
import com.bearbones.kumalift.domain.ai.KumaAiProactiveAnalyzer
import com.bearbones.kumalift.domain.ai.KumaAiToolExecutor
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.WorkoutPlanDeepLinkBus
import com.bearbones.kumalift.features.ai.KumaAiChatScreen
import com.bearbones.kumalift.features.home.HomeScreen
import com.bearbones.kumalift.features.library.ExerciseLibraryScreen
import com.bearbones.kumalift.features.library.rememberLibraryFilterState
import com.bearbones.kumalift.features.logger.ActiveWorkoutLoggerScreen
import com.bearbones.kumalift.features.profile.MeScreen
import com.bearbones.kumalift.features.profile.ProgressPhotosScreen
import com.bearbones.kumalift.features.progress.ProgressAnalyticsScreen
import com.bearbones.kumalift.features.routines.RoutinesScreen
import com.bearbones.kumalift.features.settings.SettingsDestination
import com.bearbones.kumalift.features.settings.SettingsScreen
import com.bearbones.kumalift.features.summary.WorkoutSummaryScreen

@Composable
fun App() {
    val databaseRepo = rememberDatabaseRepository()
    val settingsRepository = rememberSettingsRepository(databaseRepo)
    val exerciseRepository = rememberExerciseRepository(databaseRepo)
    val routineRepository = rememberRoutineRepository(exerciseRepository, databaseRepo)
    val trainingProgramRepository = rememberTrainingProgramRepository(databaseRepo, settingsRepository)
    val personalRecordRepository = remember(databaseRepo) {
        PersonalRecordRepository(
            initialPrs = databaseRepo.getAllPersonalRecords(),
            databaseRepo = databaseRepo,
            calculationSettingsProvider = { settingsRepository.settings.value.calculations },
            dateFormatProvider = { settingsRepository.settings.value.units.dateFormat }
        )
    }
    val progressPhotoRepository = remember(databaseRepo) {
        ProgressPhotoRepository(
            initialPhotos = databaseRepo.getAllProgressPhotos(),
            databaseRepo = databaseRepo,
            deleteLocalFile = { path -> deleteProgressPhotoFile(path) }
        )
    }
    val workoutScheduleRepository = remember(databaseRepo) {
        WorkoutScheduleRepository(databaseRepo)
    }
    val mesocycleRepository = remember(databaseRepo) {
        MesocycleRepository(databaseRepo)
    }
    val dailyReadinessRepository = remember(databaseRepo) {
        DailyReadinessRepository(databaseRepo)
    }
    val workoutRepository = remember(personalRecordRepository, databaseRepo, workoutScheduleRepository, mesocycleRepository) {
        WorkoutRepository(
            prRepository = personalRecordRepository,
            databaseRepo = databaseRepo,
            scheduleRepository = workoutScheduleRepository,
            mesocycleRepository = mesocycleRepository,
            calculationSettingsProvider = { settingsRepository.settings.value.calculations },
            loggingSettingsProvider = { settingsRepository.settings.value.logging },
            staleWorkoutHours = settingsRepository.settings.value.logging.staleWorkoutHours,
            healthSettingsProvider = { settingsRepository.settings.value.health },
            smartwatchSettingsProvider = { settingsRepository.settings.value.smartwatch },
            bodyweightKgProvider = { settingsRepository.settings.value.profile.bodyweightKg }
        )
    }
    val aiSecretStore = rememberAiSecretStore()
    val geminiApiClient = remember { GeminiApiClient() }
    val aiAgentService = remember(databaseRepo, settingsRepository, aiSecretStore, geminiApiClient) {
        val executor = KumaAiToolExecutor(
            exerciseRepository = exerciseRepository,
            routineRepository = routineRepository,
            trainingProgramRepository = trainingProgramRepository,
            workoutScheduleRepository = workoutScheduleRepository,
            mesocycleRepository = mesocycleRepository,
            dailyReadinessRepository = dailyReadinessRepository,
            personalRecordRepository = personalRecordRepository,
            workoutRepository = workoutRepository,
            settingsRepository = settingsRepository,
            progressPhotoRepository = progressPhotoRepository,
            databaseRepo = databaseRepo
        )
        KumaAiAgentService(
            geminiClient = geminiApiClient,
            toolExecutor = executor,
            secretStore = aiSecretStore,
            settingsRepository = settingsRepository,
            databaseRepo = databaseRepo
        )
    }

    val coroutineScope = rememberCoroutineScope()
    val navigator = rememberAppNavigator()
    val saveableStateHolder = rememberSaveableStateHolder()

    val reloadAllFromDatabase: (Boolean) -> Unit = remember(
        databaseRepo,
        settingsRepository,
        exerciseRepository,
        routineRepository,
        trainingProgramRepository,
        personalRecordRepository,
        progressPhotoRepository,
        workoutScheduleRepository,
        mesocycleRepository,
        dailyReadinessRepository,
        workoutRepository,
        aiAgentService,
        navigator
    ) {
        { resetToOnboarding ->
            val reloadedSettings = databaseRepo.loadUserSettings() ?: com.bearbones.kumalift.domain.model.UserSettings()
            settingsRepository.reload(reloadedSettings)
            exerciseRepository.reloadFromDatabase()
            routineRepository.reloadFromDatabase { id -> exerciseRepository.getExerciseById(id) }
            trainingProgramRepository.reloadFromDatabase(reloadedSettings.profile.activeProgramId)
            personalRecordRepository.reloadFromDatabase()
            progressPhotoRepository.reloadFromDatabase()
            workoutScheduleRepository.reloadFromDatabase()
            mesocycleRepository.reloadFromDatabase()
            dailyReadinessRepository.reloadFromDatabase()
            workoutRepository.reloadFromDatabase()
            aiAgentService.reloadFromDatabase()
            if (resetToOnboarding) {
                navigator.clearOverlays()
                navigator.selectTab(Tab.HOME)
            }
        }
    }

    // Hoisted states surviving navigation across tabs and process recreation
    val libraryFilterState = rememberLibraryFilterState()
    val libraryListState = rememberLazyListState()
    val routinesListState = rememberLazyListState()
    val progressListState = rememberLazyListState()

    val activeWorkout by workoutRepository.activeWorkout.collectAsState()
    val settings by settingsRepository.settings.collectAsState()
    val appStrings = resolveAppStrings(settings.appearance.language)

    val pendingDeepLinkPlan by WorkoutPlanDeepLinkBus.pendingPlanInput.collectAsState()
    LaunchedEffect(pendingDeepLinkPlan, settings.profile.hasCompletedOnboarding) {
        if (!pendingDeepLinkPlan.isNullOrBlank() && settings.profile.hasCompletedOnboarding) {
            navigator.clearOverlays()
            navigator.selectTab(Tab.ROUTINES)
        }
    }

    LaunchedEffect(settings) {
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.userSettingsProvider = { settings }
    }

    LaunchedEffect(settings.security.localLogging) {
        KumaLogger.isEnabled = settings.security.localLogging
    }

    LaunchedEffect(settings.appearance.language) {
        com.bearbones.kumalift.core.notification.syncPlatformNotificationChannels(settings.appearance.language)
    }

    // Root back handler: Screen-specific sub-navigation handlers (e.g. ExerciseDetail,
    // CreateExercise, Settings sub-menus) register their own KumaBackHandler inside their
    // respective composables, which takes priority because they are deeper in the composition tree.
    KumaBackHandler(enabled = navigator.overlays.isNotEmpty() || navigator.selectedTab != Tab.HOME) {
        navigator.back()
    }

    CompositionLocalProvider(
        LocalStrings provides appStrings
    ) {
        KumaLiftTheme(
            theme = settings.appearance.theme,
            highContrast = settings.appearance.highContrast,
            dynamicColor = settings.appearance.dynamicColor
        ) {
            if (!settings.profile.hasCompletedOnboarding) {
                com.bearbones.kumalift.features.onboarding.OnboardingScreen(
                    settingsRepository = settingsRepository,
                    routineRepository = routineRepository,
                    onComplete = {
                        // Automatically flips hasCompletedOnboarding to true
                    }
                )
            } else {
                val hazeState = remember { HazeState() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KumaColors.CanvasLowest)
                ) {
                    val startTodayOrFreestyle: () -> Unit = {
                        if (workoutRepository.activeWorkout.value == null) {
                            val nowDt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
                            val todayDayOfWeek = nowDt.dayOfWeek.ordinal + 1
                            val todayRoutine = routineRepository.routines.value.firstOrNull {
                                it.scheduledDays.contains(todayDayOfWeek)
                            }
                            if (todayRoutine != null) {
                                workoutRepository.startWorkoutFromRoutine(todayRoutine)
                            } else {
                                workoutRepository.startEmptyWorkout(appStrings.freestyleWorkoutName)
                            }
                        }
                        navigator.push(Overlay.ActiveLogger)
                    }

                    var navBarHeightPx by remember { mutableIntStateOf(0) }
                    val density = LocalDensity.current
                    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val activeBottomNavClearance = if (navigator.currentOverlay == null) {
                        if (navBarHeightPx > 0) {
                            with(density) { navBarHeightPx.toDp() }
                        } else {
                            systemNavBottom + if (activeWorkout != null) 156.dp else 98.dp
                        }
                    } else {
                        0.dp
                    }

                    // Tab content scrolls cleanly behind the floating liquid-glass navbar
                    CompositionLocalProvider(LocalKumaBottomNavClearance provides activeBottomNavClearance) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = hazeState)
                        ) {
                            saveableStateHolder.SaveableStateProvider(navigator.selectedTab) {
                            when (navigator.selectedTab) {
                                Tab.HOME -> HomeScreen(
                                    workoutRepository = workoutRepository,
                                    settingsRepository = settingsRepository,
                                    routineRepository = routineRepository,
                                    trainingProgramRepository = trainingProgramRepository,
                                    personalRecordRepository = personalRecordRepository,
                                    workoutScheduleRepository = workoutScheduleRepository,
                                    mesocycleRepository = mesocycleRepository,
                                    dailyReadinessRepository = dailyReadinessRepository,
                                    onStartWorkout = startTodayOrFreestyle,
                                    onStartFreestyle = {
                                        if (workoutRepository.activeWorkout.value == null) {
                                            workoutRepository.startEmptyWorkout(appStrings.freestyleWorkoutName)
                                        }
                                        navigator.push(Overlay.ActiveLogger)
                                    },
                                    onOpenSettings = {
                                        navigator.pendingSettingsDestinationName = null
                                        navigator.push(Overlay.Settings)
                                    },
                                    onOpenAiChat = { navigator.push(Overlay.AiChat) }
                                )
                                Tab.ROUTINES -> RoutinesScreen(
                                    routineRepository = routineRepository,
                                    workoutRepository = workoutRepository,
                                    trainingProgramRepository = trainingProgramRepository,
                                    exerciseRepository = exerciseRepository,
                                    settingsRepository = settingsRepository,
                                    listState = routinesListState,
                                    initialSharedPlanInput = pendingDeepLinkPlan,
                                    onConsumeSharedPlanInput = { WorkoutPlanDeepLinkBus.consume() },
                                    onStartRoutine = { navigator.push(Overlay.ActiveLogger) }
                                )
                                Tab.LIBRARY -> ExerciseLibraryScreen(
                                    exerciseRepository = exerciseRepository,
                                    workoutRepository = workoutRepository,
                                    settingsRepository = settingsRepository,
                                    filterState = libraryFilterState,
                                    listState = libraryListState,
                                    onExerciseSelected = {
                                        if (activeWorkout != null) {
                                            navigator.push(Overlay.ActiveLogger)
                                        }
                                    }
                                )
                                Tab.PROGRESS -> ProgressAnalyticsScreen(
                                    personalRecordRepository = personalRecordRepository,
                                    settingsRepository = settingsRepository,
                                    workoutRepository = workoutRepository,
                                    listState = progressListState
                                )
                                Tab.ME -> MeScreen(
                                    workoutRepository = workoutRepository,
                                    settingsRepository = settingsRepository,
                                    personalRecordRepository = personalRecordRepository,
                                    progressPhotoRepository = progressPhotoRepository,
                                    onNavigateToSettings = { navigator.push(Overlay.Settings) },
                                    onNavigateToProgress = { navigator.selectTab(Tab.PROGRESS) },
                                    onNavigateToLibrary = { navigator.selectTab(Tab.LIBRARY) },
                                    onNavigateToRoutines = { navigator.selectTab(Tab.ROUTINES) },
                                    onOpenProgressPhotos = { navigator.push(Overlay.ProgressPhotos) },
                                    onStartWorkout = startTodayOrFreestyle
                                )
                            }
                        }
                    }

                    // Floating Liquid-Glass Bottom Navigation overlay
                    if (navigator.currentOverlay == null) {
                        val onSelectNavTab: (Tab) -> Unit = { targetTab ->
                            if (navigator.selectedTab == targetTab) {
                                when (targetTab) {
                                    Tab.ROUTINES -> coroutineScope.launch { routinesListState.animateScrollToItem(0) }
                                    Tab.LIBRARY -> coroutineScope.launch { libraryListState.animateScrollToItem(0) }
                                    Tab.PROGRESS -> coroutineScope.launch { progressListState.animateScrollToItem(0) }
                                    else -> Unit
                                }
                            } else {
                                navigator.selectTab(targetTab)
                            }
                        }
                        GlassNavBar(
                            items = listOf(
                                GlassNavDestination(
                                    icon = Icons.Default.Home,
                                    label = appStrings.tabHome,
                                    isSelected = navigator.selectedTab == Tab.HOME,
                                    onClick = { onSelectNavTab(Tab.HOME) }
                                ),
                                GlassNavDestination(
                                    icon = Icons.Default.FitnessCenter,
                                    label = appStrings.tabWorkouts,
                                    isSelected = navigator.selectedTab == Tab.ROUTINES,
                                    onClick = { onSelectNavTab(Tab.ROUTINES) }
                                ),
                                GlassNavDestination(
                                    icon = Icons.AutoMirrored.Filled.MenuBook,
                                    label = appStrings.tabExercises,
                                    isSelected = navigator.selectedTab == Tab.LIBRARY,
                                    onClick = { onSelectNavTab(Tab.LIBRARY) }
                                ),
                                GlassNavDestination(
                                    icon = Icons.AutoMirrored.Filled.ShowChart,
                                    label = appStrings.tabProgress,
                                    isSelected = navigator.selectedTab == Tab.PROGRESS,
                                    onClick = { onSelectNavTab(Tab.PROGRESS) }
                                ),
                                GlassNavDestination(
                                    icon = Icons.Default.Person,
                                    label = appStrings.tabProfile,
                                    isSelected = navigator.selectedTab == Tab.ME,
                                    onClick = { onSelectNavTab(Tab.ME) }
                                )
                            ),
                            hazeState = hazeState,
                            hasActiveWorkout = activeWorkout != null,
                            activeWorkoutText = appStrings.workoutInProgress,
                            resumeText = appStrings.resume,
                            onActiveLoggerClick = { navigator.push(Overlay.ActiveLogger) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .onSizeChanged { navBarHeightPx = it.height }
                        )
                    }
                    }

                    // Fullscreen overlays rendered above tab content & floating navbar
                    AnimatedContent(
                    targetState = navigator.currentOverlay,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val enteringOverlay = targetState
                        val exitingOverlay = initialState
                        val isVertical = enteringOverlay is Overlay.ActiveLogger ||
                            enteringOverlay is Overlay.Summary ||
                            (enteringOverlay == null && (exitingOverlay is Overlay.ActiveLogger || exitingOverlay is Overlay.Summary))
                        when {
                            targetState != null && initialState == null -> {
                                val enter = if (isVertical) {
                                    slideInVertically(
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                    ) { it / 5 } + fadeIn(tween(200))
                                } else {
                                    slideInHorizontally(
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                    ) { it / 4 } + fadeIn(tween(180))
                                }
                                enter togetherWith fadeOut(tween(120))
                            }
                            targetState == null && initialState != null -> {
                                val exit = if (isVertical) {
                                    slideOutVertically(tween(200)) { it / 5 } + fadeOut(tween(180))
                                } else {
                                    slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(160))
                                }
                                fadeIn(tween(120)) togetherWith exit
                            }
                            else -> {
                                (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 5 } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(tween(150)) { -it / 6 } + fadeOut(tween(150)))
                            }
                        }
                    }
                ) { overlayState ->
                    if (overlayState != null) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = KumaColors.CanvasLowest
                        ) {
                            val currentOverlay: Overlay? = overlayState
                            when (currentOverlay) {
                                is Overlay.ActiveLogger -> {
                                ActiveWorkoutLoggerScreen(
                                    workoutRepository = workoutRepository,
                                    settingsRepository = settingsRepository,
                                    exerciseRepository = exerciseRepository,
                                    onNavigateBack = { navigator.back() },
                                    onFinishWorkout = {
                                        navigator.popOverlay()
                                        navigator.push(Overlay.Summary)
                                    },
                                    onAddExerciseClick = {
                                        navigator.popOverlay()
                                        navigator.selectTab(Tab.LIBRARY)
                                    }
                                )
                            }
                            is Overlay.Summary -> {
                                val lastCompleted = workoutRepository.completedWorkouts.collectAsState().value.firstOrNull()
                                WorkoutSummaryScreen(
                                    workout = activeWorkout ?: lastCompleted,
                                    workoutRepository = workoutRepository,
                                    settingsRepository = settingsRepository,
                                    personalRecordRepository = personalRecordRepository,
                                    onSaveAndClose = {
                                        navigator.popOverlay()
                                        navigator.selectTab(Tab.HOME)
                                    }
                                )
                            }
                            is Overlay.Settings -> {
                                val initialDest = navigator.pendingSettingsDestinationName?.let { raw ->
                                    runCatching { SettingsDestination.valueOf(raw) }.getOrNull()
                                } ?: SettingsDestination.MAIN
                                SettingsScreen(
                                    settingsRepository = settingsRepository,
                                    databaseRepo = databaseRepo,
                                    workoutRepository = workoutRepository,
                                    secretStore = aiSecretStore,
                                    geminiClient = geminiApiClient,
                                    initialDestination = initialDest,
                                    onDataMutated = reloadAllFromDatabase,
                                    onOpenAiChat = {
                                        navigator.pendingSettingsDestinationName = null
                                        navigator.popOverlay()
                                        if (navigator.currentOverlay != Overlay.AiChat) {
                                            navigator.push(Overlay.AiChat)
                                        }
                                    },
                                    onNavigateBack = {
                                        navigator.pendingSettingsDestinationName = null
                                        navigator.back()
                                    }
                                )
                            }
                            is Overlay.AiChat -> {
                                val completedWorkoutsState by workoutRepository.completedWorkouts.collectAsState()
                                val routinesState by routineRepository.routines.collectAsState()
                                val programsState by trainingProgramRepository.programs.collectAsState()
                                val eventsState by workoutScheduleRepository.events.collectAsState()
                                val activeMesocycleState by mesocycleRepository.activeMesocycle.collectAsState()
                                val todayReadinessState by dailyReadinessRepository.todayCheckIn.collectAsState()
                                val threadsState by aiAgentService.threads.collectAsState()
                                val proactiveSuggestions = remember(
                                    appStrings,
                                    settings,
                                    activeWorkout,
                                    completedWorkoutsState,
                                    routinesState,
                                    programsState,
                                    eventsState,
                                    activeMesocycleState,
                                    todayReadinessState,
                                    threadsState
                                ) {
                                    KumaAiProactiveAnalyzer.analyze(
                                        strings = appStrings,
                                        settings = settings,
                                        activeWorkout = activeWorkout,
                                        completedWorkouts = completedWorkoutsState,
                                        routines = routinesState,
                                        programs = programsState,
                                        scheduleEvents = eventsState,
                                        activeMesocycle = activeMesocycleState,
                                        todayReadiness = todayReadinessState,
                                        threads = threadsState,
                                        nowDt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
                                    )
                                }
                                KumaAiChatScreen(
                                    agentService = aiAgentService,
                                    secretStore = aiSecretStore,
                                    settingsRepository = settingsRepository,
                                    onNavigateBack = { navigator.back() },
                                    onOpenAiSettings = {
                                        navigator.pendingSettingsDestinationName = SettingsDestination.AI_ASSISTANT.name
                                        navigator.push(Overlay.Settings)
                                    },
                                    proactiveSuggestions = proactiveSuggestions
                                )
                            }
                            is Overlay.ProgressPhotos -> {
                                ProgressPhotosScreen(
                                    progressPhotoRepository = progressPhotoRepository,
                                    settingsRepository = settingsRepository,
                                    onNavigateBack = { navigator.back() }
                                )
                            }
                            null -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
}
