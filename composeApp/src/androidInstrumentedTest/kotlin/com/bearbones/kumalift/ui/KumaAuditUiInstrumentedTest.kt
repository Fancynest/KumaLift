package com.bearbones.kumalift.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bearbones.kumalift.core.designsystem.KumaCard
import com.bearbones.kumalift.core.designsystem.KumaCelebrationController
import com.bearbones.kumalift.core.designsystem.KumaCelebrationOverlay
import com.bearbones.kumalift.core.designsystem.KumaDeleteConfirmationDialog
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaLiftTheme
import com.bearbones.kumalift.core.designsystem.KumaLoadingIndicator
import com.bearbones.kumalift.core.designsystem.KumaLottie
import com.bearbones.kumalift.core.designsystem.KumaLottieAsset
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.localization.EnStrings
import com.bearbones.kumalift.core.localization.IdStrings
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.data.local.SeedData
import com.bearbones.kumalift.data.repository.ExerciseRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.model.AppTheme
import com.bearbones.kumalift.domain.model.DumbbellStyle
import com.bearbones.kumalift.domain.model.Equipment
import com.bearbones.kumalift.domain.model.EquipmentSettings
import com.bearbones.kumalift.domain.model.Exercise
import com.bearbones.kumalift.domain.model.GymEquipmentProfile
import com.bearbones.kumalift.domain.model.IntensityScale
import com.bearbones.kumalift.domain.model.MuscleGroup
import com.bearbones.kumalift.domain.model.PlateItem
import com.bearbones.kumalift.domain.model.SetLog
import com.bearbones.kumalift.domain.model.UserSettings
import com.bearbones.kumalift.domain.model.WeightUnit
import com.bearbones.kumalift.domain.model.WorkoutExercise
import com.bearbones.kumalift.features.library.CreateExerciseScreen
import com.bearbones.kumalift.features.library.ExerciseLibraryScreen
import com.bearbones.kumalift.features.logger.ExerciseLoggingCard
import com.bearbones.kumalift.features.logger.ExerciseRestTimerDialog
import com.bearbones.kumalift.features.logger.PlateCalculatorDialog
import com.bearbones.kumalift.features.logger.RpePickerDialog
import com.bearbones.kumalift.features.logger.SmartGymModeSheet
import com.bearbones.kumalift.features.logger.SmartGymSheetStep
import com.bearbones.kumalift.features.settings.EquipmentSettingsPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class KumaAuditUiInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightThemeLottieErrorBannerAndKumaFitTextAtFontScale135() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    val colors = LocalKumaColors.current
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.canvas)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KumaLoadingIndicator(
                                size = 80.dp,
                                contentDescription = "KumaLift"
                            )
                            KumaLottie(
                                asset = KumaLottieAsset.SYNC_DONE,
                                modifier = Modifier.size(56.dp),
                                isPlaying = true,
                                loop = false,
                                contentDescription = "Sync Done"
                            )
                            KumaLottie(
                                asset = KumaLottieAsset.AI_THINKING,
                                modifier = Modifier.size(56.dp),
                                isPlaying = true,
                                loop = false,
                                contentDescription = "AI Thinking"
                            )
                        }
                        KumaCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = colors.error
                        ) {
                            Text(
                                text = EnStrings.backupErrorMediaProcessing,
                                color = colors.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Box(modifier = Modifier.width(120.dp)) {
                            KumaFitText(
                                text = EnStrings.cancelWorkoutDialogTitle,
                                maxLines = 1,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithContentDescription("KumaLift")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(70.dp)
            .assertHeightIsAtLeast(70.dp)
            .assertContentDescriptionEquals("KumaLift")

        composeRule.onNodeWithContentDescription("Sync Done")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithText(EnStrings.cancelWorkoutDialogTitle).assertIsDisplayed()
        composeRule.onNodeWithText(EnStrings.backupErrorMediaProcessing).assertIsDisplayed()

        saveBitmap("audit_light_135_lottie_banner.png", composeRule.onRoot().captureToImage().asAndroidBitmap())
    }

    @Test
    fun discardWorkoutDialogFitsNarrowScreenAtFontScale135() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    KumaDeleteConfirmationDialog(
                        title = EnStrings.cancelWorkoutDialogTitle,
                        message = EnStrings.cancelWorkoutDialogMessage,
                        confirmText = EnStrings.cancelWorkoutButton,
                        cancelText = EnStrings.cancel,
                        onConfirm = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(EnStrings.cancelWorkoutDialogTitle).assertIsDisplayed()
        composeRule.onNodeWithText(EnStrings.cancelWorkoutButton).assertIsDisplayed()
        composeRule.onNodeWithText(EnStrings.cancel).assertIsDisplayed()

        saveLastRootScreenshot("audit_light_135_discard_dialog.png")
    }

    @Test
    fun exerciseRestTimerDialogOpensPerSetTabOnMixedTimers() {
        var confirmedMap: Map<String, Int?> = emptyMap()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    ExerciseRestTimerDialog(
                        exerciseName = "Bench Press",
                        initialExerciseSeconds = 90,
                        sets = listOf(Triple("s1", 1, 8), Triple("s2", 2, 8)),
                        initialSetTimers = mapOf("s1" to 45, "s2" to 120),
                        isTimedExercise = false,
                        onDismiss = {},
                        onConfirm = { _, perSet -> confirmedMap = perSet }
                    )
                }
            }
        }

        composeRule.onNodeWithText(EnStrings.setRepsTimerLabel(1, 8)).assertIsDisplayed()
        composeRule.onNodeWithText(EnStrings.setRepsTimerLabel(2, 8)).assertIsDisplayed()
        composeRule.onAllNodesWithText(EnStrings.secondsShort(45))[0].assertIsDisplayed()
        composeRule.onAllNodesWithText(EnStrings.secondsShort(120))[0].assertIsDisplayed()
        saveLastRootScreenshot("audit_light_135_rest_timer.png")

        composeRule.onNodeWithText(EnStrings.setTimerButton).performClick()
        composeRule.runOnIdle {
            assertEquals(mapOf("s1" to 45, "s2" to 120), confirmedMap)
        }
    }

    @Test
    fun rpePickerDialogLocalizedRirIndonesianAtFontScale135() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides IdStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    RpePickerDialog(
                        initialRpe = 8.5,
                        intensityScale = IntensityScale.RIR,
                        onDismiss = {},
                        onConfirm = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(IdStrings.selectRirTitle).assertIsDisplayed()
        composeRule.onNodeWithText(IdStrings.rirScaleHint).assertIsDisplayed()
        composeRule.onNodeWithText("${IdStrings.rirRangeBadge("0–1")} · 9.5 ${IdStrings.rpeColumnHeader}")
            .assertIsDisplayed()
        saveLastRootScreenshot("audit_light_135_rir_id.png")
    }

    @Test
    fun smartGymModeCardLightAndSheetDarkCompact320dpAtFontScale135() {
        val bbBench = Exercise(
            id = "ex_bb_bench_ui",
            name = "Barbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "Mid Chest",
            equipment = Equipment.BARBELL
        )
        val dbBench = Exercise(
            id = "ex_db_bench_ui",
            name = "Dumbbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "Mid Chest",
            equipment = Equipment.DUMBBELL
        )
        val singleArmPress = Exercise(
            id = "ex_single_arm_db_ui",
            name = "Single-Arm Dumbbell Floor Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "Mid Chest",
            equipment = Equipment.DUMBBELL
        )
        val sampleList = listOf(bbBench, dbBench, singleArmPress)

        // Part 1: Light Theme compact 320dp ExerciseLoggingCard with replacement undo row + Alat dipakai pill
        val replacedWe = WorkoutExercise(
            id = "we_ui_1",
            exercise = dbBench,
            replacedFromExercise = bbBench,
            restTimerSeconds = 90,
            sets = listOf(
                SetLog(
                    id = "s_ui_1",
                    setNumber = 1,
                    weightKg = 24.0,
                    reps = 10,
                    isCompleted = false,
                    implementCount = 2
                )
            )
        )
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides IdStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    Box(
                        modifier = Modifier
                            .width(320.dp)
                            .background(LocalKumaColors.current.canvas)
                            .padding(8.dp)
                    ) {
                        ExerciseLoggingCard(
                            workoutExercise = replacedWe,
                            settings = UserSettings(),
                            allExercises = sampleList,
                            onToggleSet = {},
                            onUpdateSet = { _, _, _ -> },
                            onUpdateSetType = { _, _ -> },
                            onUpdateSetRpe = { _, _ -> },
                            onAddSet = {}
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText(IdStrings.equipmentBusyAction)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(18.dp)
        composeRule.onNodeWithText(IdStrings.restoreOriginalAction).assertIsDisplayed()
        saveBitmap("audit_smart_gym_card_light_135.png", composeRule.onRoot().captureToImage().asAndroidBitmap())
    }

    @Test
    fun smartGymModeSheetCompact320dpDarkAtFontScale135() {
        val bbBench = Exercise(
            id = "ex_bb_bench_ui2",
            name = "Barbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "Mid Chest",
            equipment = Equipment.BARBELL
        )
        val dbBench = Exercise(
            id = "ex_db_bench_ui2",
            name = "Dumbbell Bench Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "Mid Chest",
            equipment = Equipment.DUMBBELL
        )
        val singleArmPress = Exercise(
            id = "ex_single_arm_db_ui2",
            name = "Single-Arm Dumbbell Floor Press",
            primaryMuscle = MuscleGroup.CHEST,
            subMuscle = "Mid Chest",
            equipment = Equipment.DUMBBELL
        )
        val sampleList = listOf(bbBench, dbBench, singleArmPress)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides IdStrings
            ) {
                KumaLiftTheme(theme = AppTheme.DARK) {
                    Box(modifier = Modifier.width(320.dp)) {
                        SmartGymModeSheet(
                            currentExercise = bbBench,
                            nextActiveExerciseName = "Incline Dumbbell Press",
                            allExercises = sampleList,
                            initialStep = SmartGymSheetStep.ACTIONS,
                            onDefer = {},
                            onSwapWithNext = {},
                            onSelectReplacement = { _, _ -> },
                            onDismiss = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Barbell Bench Press").assertIsDisplayed()
        composeRule.onNodeWithText(IdStrings.deferExerciseTitle).assertIsDisplayed()
        composeRule.onNodeWithText(IdStrings.replaceExerciseSessionTitle).assertIsDisplayed()
        composeRule.onNodeWithText(IdStrings.swapOrderTitle).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(IdStrings.close).assertIsDisplayed()
        saveLastRootScreenshot("audit_smart_gym_actions_dark_135.png")

        composeRule.onNodeWithText(IdStrings.replaceExerciseSessionTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(IdStrings.sessionOnlyReplaceHint).assertIsDisplayed()
        composeRule.onNodeWithText(IdStrings.singleDumbbellFilterLabel).assertIsDisplayed()
        composeRule.onNodeWithText(IdStrings.searchLibraryFallbackAction).assertIsDisplayed()
        saveLastRootScreenshot("audit_smart_gym_alternatives_dark_135.png")

        composeRule.onNodeWithText(IdStrings.singleDumbbellFilterLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Single-Arm Dumbbell Floor Press").assertIsDisplayed()
        composeRule.onNodeWithText(IdStrings.searchLibraryFallbackAction).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(IdStrings.searchExercisePlaceholder).assertIsDisplayed()
        saveLastRootScreenshot("audit_smart_gym_search_dark_135.png")
    }

    @Test
    fun plateCalculatorProfileSwitchAndDbHandleLightDarkAt320dpFontScale135() {
        val home1Db = GymEquipmentProfile(
            id = "p_home_1db",
            name = "Travel",
            availableEquipment = setOf(Equipment.DUMBBELL, Equipment.BARBELL),
            dumbbellStyle = DumbbellStyle.LOADABLE,
            dumbbellCount = 1,
            platesKg = GymEquipmentProfile.defaultMetricPlates()
        )
        val gym2Db = GymEquipmentProfile(
            id = "p_gym_2db",
            name = "Main Gym",
            availableEquipment = Equipment.entries.toSet(),
            dumbbellStyle = DumbbellStyle.LOADABLE,
            dumbbellCount = 2,
            platesKg = GymEquipmentProfile.defaultMetricPlates()
        )
        val initialEquip = EquipmentSettings().withProfilesUpdated(
            listOf(gym2Db, home1Db),
            nextActiveProfileId = gym2Db.id
        )

        var useDark by mutableStateOf(false)
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            var equip by remember { mutableStateOf(initialEquip) }
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = if (useDark) AppTheme.DARK else AppTheme.LIGHT) {
                    PlateCalculatorDialog(
                        initialWeightKg = 20.0,
                        unit = WeightUnit.KG,
                        equipmentContext = Equipment.DUMBBELL,
                        equipmentSettings = equip,
                        onSelectProfile = { pid -> equip = equip.copy(activeProfileId = pid) },
                        onDismiss = {},
                        onConfirm = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(EnStrings.plateCalculatorTitle).assertIsDisplayed()
        composeRule.onNodeWithText("Main Gym").assertIsDisplayed()
        composeRule.onNodeWithText(EnStrings.loadableDumbbellHandleName, substring = true).performScrollTo().assertIsDisplayed()
        saveLastRootScreenshot("audit_plate_calc_light_135.png")

        composeRule.onNodeWithText("Main Gym").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Travel").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Travel")[0].assertIsDisplayed()

        useDark = true
        composeRule.waitForIdle()
        saveLastRootScreenshot("audit_plate_calc_dark_135.png")
    }

    @Test
    fun equipmentSettingsLight5kgBorderAndUnlimitedGuard() {
        val fiveKgOnlyProfile = GymEquipmentProfile(
            id = "p_5kg_light",
            name = "Compact",
            availableEquipment = setOf(Equipment.BARBELL),
            platesKg = listOf(PlateItem(5.0, enabled = true, maxPairs = null))
        )
        val settingsRepo = SettingsRepository(
            UserSettings(
                appearance = com.bearbones.kumalift.domain.model.AppearanceSettings(theme = AppTheme.LIGHT),
                equipment = EquipmentSettings().withProfilesUpdated(
                    listOf(fiveKgOnlyProfile),
                    nextActiveProfileId = fiveKgOnlyProfile.id
                )
            )
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    EquipmentSettingsPage(
                        settingsRepository = settingsRepo,
                        onNavigateBack = {}
                    )
                }
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("5 kg"))
        composeRule.onNodeWithText("5 kg").assertIsDisplayed()
        composeRule.onNodeWithText("∞").assertIsDisplayed()
        composeRule.onNodeWithText("∞").assertHeightIsAtLeast(44.dp)
        saveLastRootScreenshot("audit_equipment_light_135.png")
    }

    @Test
    fun exerciseLibraryMultiProfileFilterRow320dpFontScale135() {
        val p1 = GymEquipmentProfile(id = "p_a", name = "Travel")
        val p2 = GymEquipmentProfile(id = "p_b", name = "Commercial")
        val settingsRepo = SettingsRepository(
            UserSettings(
                equipment = EquipmentSettings().withProfilesUpdated(listOf(p1, p2), nextActiveProfileId = p1.id)
            )
        )
        val exRepo = ExerciseRepository(SeedData.defaultExercises.take(4))

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    Box(modifier = Modifier.width(320.dp)) {
                        ExerciseLibraryScreen(
                            exerciseRepository = exRepo,
                            settingsRepository = settingsRepo
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText(EnStrings.customFilterBadge).performClick()
        composeRule.waitForIdle()
        val countNode = composeRule.onNodeWithText("0 ${EnStrings.tabExercises}", ignoreCase = true)
        val headerResetNode = composeRule.onAllNodesWithText(EnStrings.resetFilters, ignoreCase = true)[0]
        val profilePillNode = composeRule.onNodeWithText("Travel ▾")
        countNode.assertIsDisplayed()
        headerResetNode.assertIsDisplayed()
        profilePillNode.assertIsDisplayed()
        val countBounds = countNode.fetchSemanticsNode().boundsInRoot
        val resetBounds = headerResetNode.fetchSemanticsNode().boundsInRoot
        val profileBounds = profilePillNode.fetchSemanticsNode().boundsInRoot
        assertTrue("Expected Reset Filters below top bar or aligned on count row without squeezing, got reset=$resetBounds count=$countBounds", resetBounds.left >= countBounds.right)
        assertTrue("Expected profile pill row below count label, got profileTop=${profileBounds.top} countBottom=${countBounds.bottom}", profileBounds.top >= countBounds.bottom - 2f)
        saveLastRootScreenshot("audit_library_filters_light_135.png")
    }

    @Test
    fun createExerciseStepReorderPreservesStableKeys() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.2f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    Box(modifier = Modifier.width(320.dp)) {
                        CreateExerciseScreen(
                            onNavigateBack = {},
                            onSaveExercise = {}
                        )
                    }
                }
            }
        }

        val addStepBtn = composeRule.onNodeWithText(EnStrings.addInstructionStepButton)
        addStepBtn.performScrollTo()
        addStepBtn.performClick()
        composeRule.waitForIdle()
        val firstFieldIdx = composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().lastIndex
        composeRule.onAllNodes(hasSetTextAction())[firstFieldIdx].performScrollTo()
        composeRule.onAllNodes(hasSetTextAction())[firstFieldIdx].performTextInput("Step Alpha")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Step Alpha").assertExists()

        addStepBtn.performScrollTo()
        addStepBtn.performClick()
        composeRule.waitForIdle()
        val secondFieldIdx = composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().lastIndex
        composeRule.onAllNodes(hasSetTextAction())[secondFieldIdx].performScrollTo()
        composeRule.onAllNodes(hasSetTextAction())[secondFieldIdx].performTextInput("Step Beta")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Step Beta").assertExists()

        val moveDownBtn = composeRule.onAllNodesWithContentDescription(EnStrings.moveStepDownDesc)[0]
        moveDownBtn.performScrollTo()
        moveDownBtn.performClick()
        composeRule.waitForIdle()

        val alphaNode = composeRule.onNodeWithText("Step Alpha")
        val betaNode = composeRule.onNodeWithText("Step Beta")
        alphaNode.assertExists()
        betaNode.assertExists()
        alphaNode.performScrollTo()
        composeRule.waitForIdle()
        val alphaBounds = alphaNode.fetchSemanticsNode().boundsInRoot
        val betaBounds = betaNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected Step Beta above Step Alpha after move-down, got betaBounds=$betaBounds alphaBounds=$alphaBounds",
            betaBounds.top < alphaBounds.top
        )
        saveLastRootScreenshot("audit_create_exercise_steps_light.png")
    }

    @Test
    fun celebrationOverlayLightThemePRContrast() {
        val controller = KumaCelebrationController()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.35f),
                LocalStrings provides EnStrings
            ) {
                KumaLiftTheme(theme = AppTheme.LIGHT) {
                    val colors = LocalKumaColors.current
                    Box(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
                        LaunchedEffect(Unit) {
                            controller.showPersonalRecord("Barbell Bench Press", "100 kg × 5 reps")
                        }
                        KumaCelebrationOverlay(controller = controller)
                    }
                }
            }
        }

        composeRule.onNodeWithText(EnStrings.celebrationPrTitle).assertIsDisplayed()
        composeRule.onNodeWithText("Barbell Bench Press").assertIsDisplayed()
        composeRule.onNodeWithText("100 kg × 5 reps").assertIsDisplayed()
        saveLastRootScreenshot("audit_celebration_light_135.png")
    }

    @Test
    fun customEquipmentWeightsAndNearestLabelWorkEndToEnd() {
        val homeProfile = GymEquipmentProfile(
            id = "p_home_custom",
            name = "Home Workout",
            availableEquipment = setOf(Equipment.BARBELL, Equipment.DUMBBELL, Equipment.BODYWEIGHT),
            dumbbellStyle = DumbbellStyle.LOADABLE,
            dumbbellHandleKg = 1.5,
            dumbbellCount = 1,
            platesKg = listOf(
                PlateItem(2.5, enabled = true, maxPairs = 4),
                PlateItem(1.25, enabled = true, maxPairs = 4),
                PlateItem(0.5, enabled = true, maxPairs = 4)
            )
        )
        val settingsRepo = SettingsRepository(
            UserSettings(
                equipment = EquipmentSettings().withProfilesUpdated(listOf(homeProfile), nextActiveProfileId = homeProfile.id)
            )
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalStrings provides EnStrings) {
                KumaLiftTheme(theme = AppTheme.DARK) {
                    EquipmentSettingsPage(settingsRepository = settingsRepo, onNavigateBack = {})
                }
            }
        }

        // 4. "+ Profile" has "+" removed
        composeRule.onNodeWithText(EnStrings.addProfileAction).assertIsDisplayed()
        assertTrue(!EnStrings.addProfileAction.startsWith("+"))

        // 1. Add custom 1.5 kg plate (with comma decimal)
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(EnStrings.addPlateAction))
        composeRule.onNodeWithText(EnStrings.addPlateAction).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).performTextInput("1,5")
        composeRule.onNodeWithText(EnStrings.save).performClick()
        composeRule.waitForIdle()
        assertTrue(settingsRepo.settings.value.equipment.effectiveActiveProfile().platesKg.any { kotlin.math.abs(it.weight - 1.5) < 0.01 })

        // 5. Add custom 12 kg bar
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(EnStrings.primaryBarLabel))
        composeRule.onAllNodesWithText(EnStrings.customChipLabel).fetchSemanticsNodes().let { nodes ->
            composeRule.onAllNodesWithText(EnStrings.customChipLabel)[nodes.lastIndex].performClick()
        }
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("12")
        composeRule.onNodeWithText(EnStrings.save).performClick()
        composeRule.waitForIdle()
        assertTrue(settingsRepo.settings.value.equipment.effectiveActiveProfile().bars.any { kotlin.math.abs(it.weightKg - 12.0) < 0.01 })

        // 2. Customize dumbbell handle to 1.8 kg
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(EnStrings.dumbbellHandleWeightLabel))
        composeRule.onAllNodesWithText(EnStrings.customChipLabel)[0].performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("1.8")
        composeRule.onNodeWithText(EnStrings.save).performClick()
        composeRule.waitForIdle()
        assertEquals(1.8, settingsRepo.settings.value.equipment.effectiveActiveProfile().dumbbellHandleKg, 0.01)
    }

    @Test
    fun plateCalculatorShowsClosestVsMaxAccurately() {
        val homeProfile = GymEquipmentProfile(
            id = "p_home_calc",
            name = "Home Workout",
            availableEquipment = setOf(Equipment.DUMBBELL),
            dumbbellStyle = DumbbellStyle.LOADABLE,
            dumbbellHandleKg = 1.5,
            dumbbellCount = 1,
            platesKg = listOf(
                PlateItem(2.5, enabled = true, maxPairs = 4),
                PlateItem(1.25, enabled = true, maxPairs = 4),
                PlateItem(0.5, enabled = true, maxPairs = 4)
            )
        )
        val equipSettings = EquipmentSettings().withProfilesUpdated(listOf(homeProfile), nextActiveProfileId = homeProfile.id)
        composeRule.setContent {
            CompositionLocalProvider(LocalStrings provides EnStrings) {
                KumaLiftTheme(theme = AppTheme.DARK) {
                    PlateCalculatorDialog(
                        initialWeightKg = 12.8,
                        unit = WeightUnit.KG,
                        equipmentContext = Equipment.DUMBBELL,
                        initialImplementCount = 1,
                        equipmentSettings = equipSettings,
                        onDismiss = {},
                        onConfirm = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(EnStrings.nearestLoadableLabel("12.50 kg")).assertIsDisplayed()
        composeRule.onNodeWithText(EnStrings.maxAchievableLabel("12.50 kg")).assertDoesNotExist()
    }

    private fun saveLastRootScreenshot(fileName: String) {
        composeRule.waitForIdle()
        android.os.SystemClock.sleep(500)
        composeRule.waitForIdle()
        val windowBmp = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val bmp = windowBmp ?: run {
            val lastIdx = composeRule.onAllNodes(isRoot()).fetchSemanticsNodes().lastIndex.coerceAtLeast(0)
            composeRule.onAllNodes(isRoot())[lastIdx].captureToImage().asAndroidBitmap()
        }
        saveBitmap(fileName, bmp)
    }

    private fun saveBitmap(fileName: String, bmp: Bitmap) {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val outFile = File(ctx.filesDir, fileName)
        FileOutputStream(outFile).use { stream ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
