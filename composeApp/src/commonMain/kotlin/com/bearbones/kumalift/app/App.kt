package com.bearbones.kumalift.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.bearbones.kumalift.core.designsystem.GlassNavBar
import com.bearbones.kumalift.core.designsystem.GlassNavDestination
import com.bearbones.kumalift.core.designsystem.KumaOriginKeys
import com.bearbones.kumalift.core.designsystem.KumaOriginOverlayHost
import com.bearbones.kumalift.core.designsystem.KumaOriginRegistry
import com.bearbones.kumalift.core.designsystem.LocalKumaBottomNavClearance
import com.bearbones.kumalift.core.designsystem.LocalKumaOriginRegistry
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.features.timer.FloatingTimerOverlay
import com.bearbones.kumalift.features.timer.isFloatingTimerAllowedLocation
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt
import com.bearbones.kumalift.core.ai.rememberAiSecretStore
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.localization.resolveAppStrings
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.media.deleteProgressPhotoFile
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.KumaLiftTheme
import com.bearbones.kumalift.data.local.KumaDatabaseRepository
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.PersonalRecordRepository
import com.bearbones.kumalift.data.repository.PlatformAppDependencies
import com.bearbones.kumalift.data.repository.ProgressPhotoRepository
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.data.repository.TrainingProgramRepository
import com.bearbones.kumalift.data.repository.WorkoutRepository
import com.bearbones.kumalift.data.repository.WorkoutScheduleRepository
import com.bearbones.kumalift.data.repository.MesocycleRepository
import com.bearbones.kumalift.data.repository.DailyReadinessRepository
import com.bearbones.kumalift.data.repository.kumaIoDispatcher
import com.bearbones.kumalift.data.repository.rememberPlatformDependencyLoader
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
import com.bearbones.kumalift.features.settings.syncHealthBodyMetricsSilently
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bearbones.kumalift.features.summary.WorkoutSummaryScreen

private class AppGraph(
    val deps: PlatformAppDependencies,
    val personalRecordRepository: PersonalRecordRepository,
    val progressPhotoRepository: ProgressPhotoRepository,
    val workoutScheduleRepository: WorkoutScheduleRepository,
    val mesocycleRepository: MesocycleRepository,
    val dailyReadinessRepository: DailyReadinessRepository,
    val workoutRepository: WorkoutRepository,
    val geminiApiClient: GeminiApiClient,
    val aiAgentService: KumaAiAgentService
)

private object AppGraphCache {
    @kotlin.concurrent.Volatile
    private var cached: AppGraph? = null

    fun getOrCreate(loadDeps: () -> PlatformAppDependencies): AppGraph {
        val deps = loadDeps()
        cached?.takeIf { it.deps === deps }?.let { return it }
        val prRepo = PersonalRecordRepository(
            initialPrs = deps.databaseRepo.getAllPersonalRecords(
                dateFormat = deps.settingsRepository.settings.value.units.dateFormat,
                language = deps.settingsRepository.settings.value.appearance.language
            ),
            databaseRepo = deps.databaseRepo,
            calculationSettingsProvider = { deps.settingsRepository.settings.value.calculations },
            dateFormatProvider = { deps.settingsRepository.settings.value.units.dateFormat },
            languageProvider = { deps.settingsRepository.settings.value.appearance.language },
            bodyweightKgProvider = { deps.settingsRepository.settings.value.profile.bodyweightKg }
        )
        val photoRepo = ProgressPhotoRepository(
            initialPhotos = deps.databaseRepo.getAllProgressPhotos(),
            databaseRepo = deps.databaseRepo,
            deleteLocalFile = { path -> deleteProgressPhotoFile(path) }
        )
        val scheduleRepo = WorkoutScheduleRepository(deps.databaseRepo)
        val mesocycleRepo = MesocycleRepository(deps.databaseRepo)
        val readinessRepo = DailyReadinessRepository(deps.databaseRepo)
        val workoutRepo = WorkoutRepository(
            prRepository = prRepo,
            databaseRepo = deps.databaseRepo,
            scheduleRepository = scheduleRepo,
            mesocycleRepository = mesocycleRepo,
            calculationSettingsProvider = { deps.settingsRepository.settings.value.calculations },
            loggingSettingsProvider = { deps.settingsRepository.settings.value.logging },
            staleWorkoutHoursProvider = { deps.settingsRepository.settings.value.logging.staleWorkoutHours },
            healthSettingsProvider = { deps.settingsRepository.settings.value.health },
            smartwatchSettingsProvider = { deps.settingsRepository.settings.value.smartwatch },
            bodyweightKgProvider = { deps.settingsRepository.settings.value.profile.bodyweightKg },
            onUpdateExerciseImplementCount = { exerciseId, count ->
                deps.settingsRepository.setExerciseImplementCount(exerciseId, count)
            },
            equipmentSettingsProvider = { deps.settingsRepository.settings.value.equipment }
        )
        val geminiClient = GeminiApiClient()
        val executor = KumaAiToolExecutor(
            exerciseRepository = deps.exerciseRepository,
            routineRepository = deps.routineRepository,
            trainingProgramRepository = deps.trainingProgramRepository,
            workoutScheduleRepository = scheduleRepo,
            mesocycleRepository = mesocycleRepo,
            dailyReadinessRepository = readinessRepo,
            personalRecordRepository = prRepo,
            workoutRepository = workoutRepo,
            settingsRepository = deps.settingsRepository,
            progressPhotoRepository = photoRepo,
            databaseRepo = deps.databaseRepo
        )
        val aiService = KumaAiAgentService(
            geminiClient = geminiClient,
            toolExecutor = executor,
            secretStore = deps.aiSecretStore,
            settingsRepository = deps.settingsRepository,
            databaseRepo = deps.databaseRepo
        )
        return AppGraph(
            deps = deps,
            personalRecordRepository = prRepo,
            progressPhotoRepository = photoRepo,
            workoutScheduleRepository = scheduleRepo,
            mesocycleRepository = mesocycleRepo,
            dailyReadinessRepository = readinessRepo,
            workoutRepository = workoutRepo,
            geminiApiClient = geminiClient,
            aiAgentService = aiService
        ).also { cached = it }
    }

    fun peek(): AppGraph? = cached
}

@Composable
fun App() {
    val loadDeps = rememberPlatformDependencyLoader()
    val graph by produceState<AppGraph?>(initialValue = AppGraphCache.peek(), loadDeps) {
        if (value == null) {
            value = withContext(kumaIoDispatcher) {
                AppGraphCache.getOrCreate(loadDeps)
            }
        }
    }
    val loadedGraph = graph
    if (loadedGraph == null) {
        KumaLiftTheme {
            Box(
                modifier = Modifier.fillMaxSize().background(LocalKumaColors.current.canvas),
                contentAlignment = Alignment.Center
            ) {
                com.bearbones.kumalift.core.designsystem.KumaLoadingIndicator(
                    size = 80.dp,
                    contentDescription = resolveAppStrings(AppLanguage.SYSTEM).appName
                )
            }
        }
        return
    }
    AppContent(loadedGraph)
}

@Composable
private fun AppContent(graph: AppGraph) {
    val databaseRepo = graph.deps.databaseRepo
    val settingsRepository = graph.deps.settingsRepository
    val exerciseRepository = graph.deps.exerciseRepository
    val routineRepository = graph.deps.routineRepository
    val trainingProgramRepository = graph.deps.trainingProgramRepository
    val personalRecordRepository = graph.personalRecordRepository
    val progressPhotoRepository = graph.progressPhotoRepository
    val workoutScheduleRepository = graph.workoutScheduleRepository
    val mesocycleRepository = graph.mesocycleRepository
    val dailyReadinessRepository = graph.dailyReadinessRepository
    val workoutRepository = graph.workoutRepository
    val aiSecretStore = graph.deps.aiSecretStore
    val geminiApiClient = graph.geminiApiClient
    val aiAgentService = graph.aiAgentService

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

    com.bearbones.kumalift.core.designsystem.HideInAppSwitcher(settings.security.hideInAppSwitcher)

    val pendingDeepLinkPlan by WorkoutPlanDeepLinkBus.pendingPlanInput.collectAsState()
    LaunchedEffect(pendingDeepLinkPlan, settings.profile.hasCompletedOnboarding) {
        if (!pendingDeepLinkPlan.isNullOrBlank() && settings.profile.hasCompletedOnboarding) {
            navigator.clearOverlays()
            navigator.selectTab(Tab.ROUTINES)
        }
    }

    val pendingWidgetAction by com.bearbones.kumalift.domain.model.WorkoutWidgetLaunchBus.pendingAction.collectAsState()
    LaunchedEffect(pendingWidgetAction, settings.profile.hasCompletedOnboarding) {
        val action = pendingWidgetAction ?: return@LaunchedEffect
        if (!settings.profile.hasCompletedOnboarding) return@LaunchedEffect
        com.bearbones.kumalift.domain.model.WorkoutWidgetLaunchBus.consume()
        when (action) {
            com.bearbones.kumalift.domain.model.WorkoutWidgetAction.QUICK_START -> {
                if (workoutRepository.activeWorkout.value == null) {
                    val todayPlan = com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshotCalculator.resolveTodayPlan(
                        programs = trainingProgramRepository.programs.value,
                        routines = routineRepository.routines.value,
                        scheduledEvents = workoutScheduleRepository.events.value,
                        strings = appStrings,
                        nowEpochMs = com.bearbones.kumalift.core.util.currentEpochMillis()
                    )
                    if (todayPlan.routine != null) {
                        workoutRepository.startWorkoutFromRoutine(
                            routine = todayPlan.routine,
                            prefillSource = settings.logging.prefillSource,
                            scheduledEventId = todayPlan.scheduledEventId
                        )
                    } else {
                        workoutRepository.startEmptyWorkout(appStrings.freestyleWorkoutName)
                    }
                }
                navigator.clearOverlays()
                navigator.push(Overlay.ActiveLogger)
            }
            com.bearbones.kumalift.domain.model.WorkoutWidgetAction.RESUME_ACTIVE -> {
                navigator.clearOverlays()
                if (workoutRepository.activeWorkout.value != null) {
                    navigator.push(Overlay.ActiveLogger)
                } else {
                    navigator.selectTab(Tab.HOME)
                }
            }
            com.bearbones.kumalift.domain.model.WorkoutWidgetAction.OPEN_HOME -> {
                navigator.clearOverlays()
                navigator.selectTab(Tab.HOME)
            }
        }
    }

    LaunchedEffect(settings) {
        com.bearbones.kumalift.core.timer.RestTimerCoordinator.userSettingsProvider = { settings }
    }

    LaunchedEffect(settings.security.localLogging) {
        KumaLogger.isEnabled = settings.security.localLogging
    }

    LaunchedEffect(settings.appearance.language) {
        withContext(kumaIoDispatcher) {
            com.bearbones.kumalift.core.notification.syncPlatformNotificationChannels(settings.appearance.language)
        }
    }

    LaunchedEffect(settings.health.healthEnabled, settings.health.syncBodyMetrics) {
        if (settings.health.healthEnabled && settings.health.syncBodyMetrics) {
            syncHealthBodyMetricsSilently(settingsRepository)
        }
    }

    LifecycleResumeEffect(settings.health.healthEnabled, settings.health.syncBodyMetrics) {
        if (settings.health.healthEnabled && settings.health.syncBodyMetrics) {
            coroutineScope.launch {
                syncHealthBodyMetricsSilently(settingsRepository)
            }
        }
        onPauseOrDispose {}
    }

    // Root back handler: Screen-specific sub-navigation handlers (e.g. ExerciseDetail,
    // CreateExercise, Settings sub-menus) register their own KumaBackHandler inside their
    // respective composables, which takes priority because they are deeper in the composition tree.
    KumaBackHandler(enabled = navigator.overlays.isNotEmpty() || navigator.selectedTab != Tab.HOME) {
        navigator.back()
    }

    val originRegistry = remember { KumaOriginRegistry() }
    val celebrationController = remember { com.bearbones.kumalift.core.designsystem.KumaCelebrationController() }

    CompositionLocalProvider(
        LocalStrings provides appStrings,
        LocalKumaOriginRegistry provides originRegistry,
        com.bearbones.kumalift.core.designsystem.LocalKumaCelebrationController provides celebrationController
    ) {
        KumaLiftTheme(
            theme = settings.appearance.theme,
            highContrast = settings.appearance.highContrast,
            dynamicColor = settings.appearance.dynamicColor,
            reduceMotion = settings.appearance.reduceMotion
        ) {
            val reducedMotion = LocalKumaReducedMotion.current
            AnimatedContent(
                targetState = !settings.profile.hasCompletedOnboarding,
                transitionSpec = {
                    KumaMotion.overlayTransform(
                        isVertical = false,
                        isEntering = !targetState,
                        isExitingToRoot = false,
                        reducedMotion = reducedMotion
                    )
                }
            ) { showOnboarding ->
            if (showOnboarding) {
                com.bearbones.kumalift.features.onboarding.OnboardingScreen(
                    settingsRepository = settingsRepository,
                    routineRepository = routineRepository,
                    onComplete = {
                        // Automatically flips hasCompletedOnboarding to true
                    }
                )
            } else {
                val hazeState = remember { HazeState() }
                var overlayBackdropProgress by remember { mutableStateOf(0f) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KumaColors.CanvasLowest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (!reducedMotion && overlayBackdropProgress > 0.001f) {
                                    Modifier.graphicsLayer {
                                        val s = lerp(1f, 0.968f, overlayBackdropProgress)
                                        scaleX = s
                                        scaleY = s
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                    val startTodayOrFreestyle: () -> Unit = {
                        if (workoutRepository.activeWorkout.value == null) {
                            val plan = com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshotCalculator.resolveTodayPlan(
                                programs = trainingProgramRepository.programs.value,
                                routines = routineRepository.routines.value,
                                scheduledEvents = workoutScheduleRepository.events.value,
                                strings = appStrings,
                                nowEpochMs = Clock.System.now().toEpochMilliseconds()
                            )
                            val todayRoutine = plan.routine
                            if (todayRoutine != null) {
                                workoutRepository.startWorkoutFromRoutine(
                                    routine = todayRoutine,
                                    prefillSource = settings.logging.prefillSource,
                                    scheduledEventId = plan.scheduledEventId
                                )
                            } else {
                                workoutRepository.startEmptyWorkout(appStrings.freestyleWorkoutName)
                            }
                        }
                        navigator.push(Overlay.ActiveLogger)
                    }

                    var navBarHeightPx by remember { mutableIntStateOf(0) }
                    var floatingTimerPillHeightPx by remember { mutableIntStateOf(0) }
                    var isRoutinesSubViewOpen by remember { mutableStateOf(false) }
                    var isLibrarySubViewOpen by remember { mutableStateOf(false) }
                    val isFloatingTimerVisible = isFloatingTimerAllowedLocation(
                        selectedTab = navigator.selectedTab,
                        currentOverlay = navigator.currentOverlay,
                        isRoutinesSubViewOpen = isRoutinesSubViewOpen,
                        isLibrarySubViewOpen = isLibrarySubViewOpen
                    )
                    val density = LocalDensity.current
                    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val baseNavClearanceDp = if (navBarHeightPx > 0) {
                        with(density) { navBarHeightPx.toDp() }
                    } else {
                        systemNavBottom + if (activeWorkout != null) 156.dp else 98.dp
                    }
                    val floatingTimerClearanceDp = if (isFloatingTimerVisible) {
                        if (floatingTimerPillHeightPx > 0) {
                            with(density) { floatingTimerPillHeightPx.toDp() } + 10.dp
                        } else {
                            58.dp
                        }
                    } else {
                        0.dp
                    }
                    val isTabSubViewOpen = (navigator.selectedTab == Tab.ROUTINES && isRoutinesSubViewOpen) ||
                        (navigator.selectedTab == Tab.LIBRARY && isLibrarySubViewOpen)
                    val activeBottomNavClearance = if (navigator.currentOverlay == null && !isTabSubViewOpen) {
                        baseNavClearanceDp + floatingTimerClearanceDp
                    } else {
                        0.dp
                    }

                    // Tab content slides seamlessly side-by-side behind the floating liquid-glass navbar
                    val pagerState = rememberPagerState(
                        initialPage = navigator.selectedTab.ordinal,
                        pageCount = { Tab.entries.size }
                    )
                    var navbarDragSlot by remember { mutableStateOf<Float?>(null) }
                    var warmBeyondPageCount by remember { mutableIntStateOf(0) }
                    var isProgrammaticScroll by remember { mutableStateOf(false) }
                    var programmaticScrollSlot by remember { mutableStateOf<Float?>(null) }

                    LaunchedEffect(Unit) {
                        delay(550)
                        for (count in 1..Tab.entries.lastIndex) {
                            snapshotFlow {
                                pagerState.isScrollInProgress ||
                                    isProgrammaticScroll ||
                                    navbarDragSlot != null
                            }.first { busy -> !busy }
                            warmBeyondPageCount = count
                            if (count < Tab.entries.lastIndex) {
                                delay(180)
                            }
                        }
                    }

                    LaunchedEffect(pagerState) {
                        snapshotFlow { navbarDragSlot }
                            .collectLatest { slot ->
                                if (slot != null) {
                                    val clamped = slot.coerceIn(0f, Tab.entries.lastIndex.toFloat())
                                    val page = clamped.roundToInt().coerceIn(0, Tab.entries.lastIndex)
                                    val fraction = (clamped - page).coerceIn(-0.5f, 0.5f)
                                    pagerState.scrollToPage(page, fraction)
                                }
                            }
                    }

                    LaunchedEffect(navigator.selectedTab, navbarDragSlot == null) {
                        if (navbarDragSlot != null) return@LaunchedEffect
                        val targetPage = navigator.selectedTab.ordinal
                        val maxSlot = Tab.entries.lastIndex.toFloat()
                        val startSlot = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                            .coerceIn(0f, maxSlot)
                        val distance = abs(targetPage.toFloat() - startSlot)
                        if (pagerState.currentPage != targetPage || distance > 0.005f) {
                            isProgrammaticScroll = true
                            try {
                                val pageStridePx = (
                                    pagerState.layoutInfo.pageSize +
                                        pagerState.layoutInfo.pageSpacing
                                    )
                                if (reducedMotion || pageStridePx <= 0 || distance <= 0.005f) {
                                    pagerState.scrollToPage(targetPage)
                                } else {
                                    programmaticScrollSlot = startSlot
                                    val anim = Animatable(startSlot)
                                    var completedCleanly = false
                                    pagerState.scroll {
                                        anim.animateTo(
                                            targetValue = targetPage.toFloat(),
                                            animationSpec = tween(
                                                durationMillis = KumaMotion.tabGlideDurationMillis(distance),
                                                easing = KumaMotion.EaseOutQuint
                                            )
                                        ) {
                                            programmaticScrollSlot = value
                                            val liveSlot = (
                                                pagerState.currentPage +
                                                    pagerState.currentPageOffsetFraction
                                                ).coerceIn(0f, maxSlot)
                                            val deltaPx = (value - liveSlot) * pageStridePx
                                            if (abs(deltaPx) > 0.05f) {
                                                scrollBy(deltaPx)
                                            }
                                        }
                                        completedCleanly = true
                                    }
                                    if (completedCleanly &&
                                        (
                                            pagerState.currentPage != targetPage ||
                                                abs(pagerState.currentPageOffsetFraction) > 0.001f
                                            )
                                    ) {
                                        pagerState.scrollToPage(targetPage)
                                    }
                                }
                            } finally {
                                programmaticScrollSlot = null
                                isProgrammaticScroll = false
                            }
                        }
                    }

                    LaunchedEffect(pagerState) {
                        var wasUserSwiping = false
                        snapshotFlow {
                            Triple(
                                pagerState.isScrollInProgress,
                                pagerState.currentPage,
                                navbarDragSlot != null
                            )
                        }.collect { (scrolling, page, isNavDragging) ->
                            if (isNavDragging || isProgrammaticScroll) {
                                wasUserSwiping = false
                            } else if (scrolling) {
                                wasUserSwiping = true
                            } else if (wasUserSwiping) {
                                wasUserSwiping = false
                                val settledTab = Tab.entries.getOrNull(page)
                                if (settledTab != null && settledTab != navigator.selectedTab) {
                                    navigator.selectTab(settledTab)
                                }
                            }
                        }
                    }

                    CompositionLocalProvider(LocalKumaBottomNavClearance provides activeBottomNavClearance) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = hazeState)
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = warmBeyondPageCount,
                                flingBehavior = PagerDefaults.flingBehavior(
                                    state = pagerState,
                                    snapAnimationSpec = KumaMotion.spatialSpec(
                                        dampingRatio = 0.92f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                                userScrollEnabled = navigator.currentOverlay == null &&
                                    !isTabSubViewOpen &&
                                    navbarDragSlot == null,
                                key = { Tab.entries[it] },
                                modifier = Modifier.fillMaxSize()
                            ) { pageIndex ->
                                val tab = Tab.entries[pageIndex]
                                saveableStateHolder.SaveableStateProvider(tab) {
                                    when (tab) {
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
                                            workoutScheduleRepository = workoutScheduleRepository,
                                            listState = routinesListState,
                                            initialSharedPlanInput = pendingDeepLinkPlan,
                                            onConsumeSharedPlanInput = { WorkoutPlanDeepLinkBus.consume() },
                                            isTabActive = navigator.selectedTab == Tab.ROUTINES,
                                            onSubViewActiveChanged = { isRoutinesSubViewOpen = it },
                                            onStartRoutine = { navigator.push(Overlay.ActiveLogger) }
                                        )
                                        Tab.LIBRARY -> ExerciseLibraryScreen(
                                            exerciseRepository = exerciseRepository,
                                            workoutRepository = workoutRepository,
                                            settingsRepository = settingsRepository,
                                            personalRecordRepository = personalRecordRepository,
                                            filterState = libraryFilterState,
                                            listState = libraryListState,
                                            isTabActive = navigator.selectedTab == Tab.LIBRARY,
                                            onSubViewActiveChanged = { isLibrarySubViewOpen = it },
                                            onExerciseSelected = {
                                                if (activeWorkout != null) {
                                                    navigator.push(Overlay.ActiveLogger)
                                                }
                                            },
                                            onCustomExerciseMutated = { updatedExercise ->
                                                routineRepository.reloadFromDatabase { id -> exerciseRepository.getExerciseById(id) }
                                                workoutRepository.refreshActiveExerciseMetadata(updatedExercise)
                                            },
                                            onDeleteCustomExercise = {
                                                routineRepository.reloadFromDatabase { id -> exerciseRepository.getExerciseById(id) }
                                            }
                                        )
                                        Tab.PROGRESS -> ProgressAnalyticsScreen(
                                            personalRecordRepository = personalRecordRepository,
                                            settingsRepository = settingsRepository,
                                            workoutRepository = workoutRepository,
                                            exerciseRepository = exerciseRepository,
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
                        }

                        // Floating Liquid-Glass Bottom Navigation overlay
                        if (navigator.currentOverlay == null && !isTabSubViewOpen) {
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
                            val pagerFloat = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                .coerceIn(0f, Tab.entries.lastIndex.toFloat())
                            val externalProgress = when {
                                navbarDragSlot != null -> null
                                programmaticScrollSlot != null -> programmaticScrollSlot
                                !isProgrammaticScroll &&
                                    (pagerState.isScrollInProgress || abs(pagerFloat - navigator.selectedTab.ordinal) > 0.01f) -> pagerFloat
                                else -> null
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
                                    .onSizeChanged { navBarHeightPx = it.height },
                                externalScrollProgress = externalProgress,
                                onDragSlotChanged = { slot -> navbarDragSlot = slot }
                            )
                        }

                        // Contextual Floating Timer strictly visible on Beranda & Latihan tabs
                        FloatingTimerOverlay(
                            isAllowedLocation = isFloatingTimerVisible,
                            navBarClearanceDp = baseNavClearanceDp,
                            onCollapsedOrActiveHeightChanged = { heightPx ->
                                floatingTimerPillHeightPx = heightPx
                            }
                        )
                    }
                    }

                    // Fullscreen overlays with reversible Origin-Based Container Transform
                    KumaOriginOverlayHost(
                        targetState = navigator.currentOverlay,
                        modifier = Modifier.fillMaxSize(),
                        originKeyFor = { overlay ->
                            when (overlay) {
                                is Overlay.Settings -> KumaOriginKeys.SETTINGS
                                is Overlay.AiChat -> KumaOriginKeys.AI_CHAT
                                is Overlay.ActiveLogger -> KumaOriginKeys.ACTIVE_LOGGER
                                is Overlay.Summary -> KumaOriginKeys.SUMMARY
                                is Overlay.ProgressPhotos -> KumaOriginKeys.PROGRESS_PHOTOS
                            }
                        },
                        isVerticalFallback = { overlay ->
                            overlay is Overlay.ActiveLogger || overlay is Overlay.Summary
                        },
                        onBackdropProgressChanged = { p -> overlayBackdropProgress = p }
                    ) { currentOverlay ->
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = KumaColors.CanvasLowest
                        ) {
                            when (currentOverlay) {
                                is Overlay.ActiveLogger -> {
                                ActiveWorkoutLoggerScreen(
                                    workoutRepository = workoutRepository,
                                    settingsRepository = settingsRepository,
                                    exerciseRepository = exerciseRepository,
                                    personalRecordRepository = personalRecordRepository,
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
                            }
                        }
                    }

                    com.bearbones.kumalift.core.designsystem.KumaCelebrationOverlay(
                        controller = celebrationController
                    )
            }
            }
        }
    }
}
}
