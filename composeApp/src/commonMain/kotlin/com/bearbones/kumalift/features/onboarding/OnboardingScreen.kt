package com.bearbones.kumalift.features.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.designsystem.KumaColors
import com.bearbones.kumalift.core.designsystem.KumaFitText
import com.bearbones.kumalift.core.designsystem.KumaLottie
import com.bearbones.kumalift.core.designsystem.KumaLottieAsset
import com.bearbones.kumalift.core.designsystem.KumaMotion
import com.bearbones.kumalift.core.designsystem.KumaPrimaryButton
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import com.bearbones.kumalift.core.designsystem.LocalKumaReducedMotion
import com.bearbones.kumalift.core.designsystem.PillShape
import com.bearbones.kumalift.core.designsystem.kumaScale
import com.bearbones.kumalift.core.designsystem.rememberKumaPressScale
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import com.bearbones.kumalift.core.notification.syncPlatformNotificationChannels
import com.bearbones.kumalift.core.util.resolveIsEnglish
import com.bearbones.kumalift.data.repository.RoutineRepository
import com.bearbones.kumalift.data.repository.SettingsRepository
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.domain.model.ExperienceLevel
import com.bearbones.kumalift.domain.model.RoutineBlueprint
import com.bearbones.kumalift.domain.model.RpeTier
import com.bearbones.kumalift.domain.model.RoutineExerciseConfig
import com.bearbones.kumalift.domain.model.TrainingGoal
import com.bearbones.kumalift.domain.model.TrainingGoalConfig
import com.bearbones.kumalift.domain.model.skippedOnboardingSettings

@Composable
fun OnboardingScreen(
    settingsRepository: SettingsRepository,
    routineRepository: RoutineRepository,
    onComplete: () -> Unit
) {
    val s = LocalStrings.current
    val colors = LocalKumaColors.current

    val initialAppLanguage = settingsRepository.settings.value.appearance.language
    val systemDefaultLang = remember {
        if (initialAppLanguage != AppLanguage.SYSTEM) {
            initialAppLanguage
        } else if (resolveIsEnglish(AppLanguage.SYSTEM)) {
            AppLanguage.EN
        } else {
            AppLanguage.ID
        }
    }
    var selectedLanguage by rememberSaveable { mutableStateOf(systemDefaultLang) }

    var currentStep by rememberSaveable { mutableStateOf(1) } // 1: Language, 2: Goal, 3: Days, 4: Experience

    var selectedGoal by rememberSaveable { mutableStateOf<TrainingGoal?>(TrainingGoal.HYPERTROPHY) }
    var selectedDaysCount by rememberSaveable { mutableStateOf(4) }
    var selectedDays by rememberSaveable(
        stateSaver = listSaver<List<Int>, Int>(save = { it }, restore = { it })
    ) { mutableStateOf(listOf(1, 3, 5, 6)) }
    var selectedExperience by rememberSaveable { mutableStateOf<ExperienceLevel?>(ExperienceLevel.INTERMEDIATE) }

    KumaBackHandler(enabled = currentStep > 1) {
        currentStep--
    }

    fun skipOnboarding() {
        selectedLanguage = if (resolveIsEnglish(AppLanguage.SYSTEM)) AppLanguage.EN else AppLanguage.ID
        selectedGoal = null
        selectedDaysCount = 0
        selectedDays = emptyList()
        selectedExperience = null
        settingsRepository.update(::skippedOnboardingSettings)
        syncPlatformNotificationChannels(AppLanguage.SYSTEM)
        onComplete()
    }

    fun finishOnboarding() {
        val effectiveGoal = selectedGoal ?: TrainingGoal.HYPERTROPHY
        val effectiveDays = selectedDays.ifEmpty { listOf(1, 3, 5, 6) }
        val effectiveDaysCount = selectedDaysCount.takeIf { it > 0 } ?: effectiveDays.size
        val effectiveExperience = selectedExperience ?: ExperienceLevel.INTERMEDIATE

        settingsRepository.update { current ->
            current.copy(
                profile = current.profile.copy(
                    goal = effectiveGoal,
                    trainingDaysPerWeek = effectiveDaysCount,
                    selectedTrainingDays = effectiveDays,
                    experienceLevel = effectiveExperience,
                    hasCompletedOnboarding = true
                )
            )
        }

        val starterRoutines = buildOnboardingStarterRoutines(
            goal = effectiveGoal,
            experienceLevel = effectiveExperience,
            s = s
        )
        starterRoutines.forEach { routineRepository.addRoutine(it) }

        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KumaColors.CanvasLowest)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            // Header with Skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Step Indicator Pills
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4).forEach { stepIndex ->
                        val pillWidth by animateDpAsState(
                            targetValue = if (stepIndex == currentStep) 28.dp else 10.dp,
                            animationSpec = KumaMotion.spatialSpec(dampingRatio = 0.88f, stiffness = 520f)
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (stepIndex <= currentStep) colors.accentFill else KumaColors.SurfaceContainerHigh,
                            animationSpec = KumaMotion.effectsSpec(180)
                        )
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(6.dp)
                                .clip(PillShape)
                                .background(pillColor)
                        )
                    }
                }

                // Skip button
                val (skipInteraction, skipScale) = rememberKumaPressScale(targetScale = 0.94f)
                Text(
                    text = s.onboardingSkip,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = KumaColors.TextMuted
                    ),
                    modifier = Modifier
                        .kumaScale(skipScale)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = skipInteraction,
                            indication = null
                        ) { skipOnboarding() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Step Content
            val reducedMotion = LocalKumaReducedMotion.current
            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    KumaMotion.subtleStepTransform(
                        forward = targetState >= initialState,
                        reducedMotion = reducedMotion
                    )
                }
            ) { animatedStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                when (animatedStep) {
                    1 -> {
                        // Step 1: Language Calibration Hero + Language Picker
                        OnboardingStepHero(asset = KumaLottieAsset.ONBOARDING_LANGUAGE)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = s.onboardingStepLanguage,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = s.onboardingLanguageDescription,
                                style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(
                                Triple(AppLanguage.ID, s.languageOptionIndonesian, "Bahasa Indonesia"),
                                Triple(AppLanguage.EN, s.languageOptionEnglish, "English")
                            ).forEach { (lang, title, subtitle) ->
                                val isSelected = selectedLanguage == lang
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) colors.accentFill.copy(alpha = 0.12f) else KumaColors.SurfaceContainer)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) colors.accentFill else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            selectedLanguage = lang
                                            settingsRepository.update { current ->
                                                current.copy(appearance = current.appearance.copy(language = lang))
                                            }
                                            syncPlatformNotificationChannels(lang)
                                        }
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) colors.accentText else colors.textPrimary
                                                )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.TextMuted)
                                            )
                                        }

                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accentFill),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = colors.onAccentFill,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Step 2: Training Goal Hero + Goal Picker
                        OnboardingStepHero(asset = KumaLottieAsset.ONBOARDING_GOAL, size = 88.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = s.onboardingStepGoal,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = s.onboardingGoalDescription,
                                style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(
                                TrainingGoal.HYPERTROPHY to Triple(
                                    s.programHypertrophy,
                                    s.onboardingHypertrophyDesc,
                                    s.popularBadge
                                ),
                                TrainingGoal.STRENGTH to Triple(
                                    s.programStrength,
                                    s.onboardingStrengthDesc,
                                    null
                                ),
                                TrainingGoal.ENDURANCE to Triple(
                                    s.programEndurance,
                                    s.onboardingEnduranceDesc,
                                    null
                                ),
                                TrainingGoal.FAT_LOSS to Triple(
                                    s.programFatLoss,
                                    s.onboardingFatLossDesc,
                                    null
                                ),
                                TrainingGoal.GENERAL to Triple(
                                    s.programGeneral,
                                    s.onboardingGeneralDesc,
                                    null
                                )
                            ).forEach { (goal, info) ->
                                val isSelected = selectedGoal == goal
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) colors.accentFill.copy(alpha = 0.12f) else KumaColors.SurfaceContainer)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) colors.accentFill else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { selectedGoal = goal }
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = info.first,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    maxLines = 2,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) colors.accentText else colors.textPrimary
                                                    )
                                                )
                                                if (info.third != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(PillShape)
                                                            .background(colors.accentFill.copy(alpha = 0.2f))
                                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = info.third!!,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = colors.accentText,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = info.second,
                                                style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.TextMuted)
                                            )
                                        }

                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accentFill),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = colors.onAccentFill,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // Step 3: Weekly Cadence Hero + Training Days
                        OnboardingStepHero(asset = KumaLottieAsset.ONBOARDING_DAYS)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = s.onboardingStepDays,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = s.onboardingDaysDescription,
                                style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                            )
                        }

                        // Day count selection row (1 to 7)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (1..7).forEach { days ->
                                val isSelected = selectedDaysCount == days
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) colors.accentFill else KumaColors.SurfaceContainer)
                                        .clickable {
                                            selectedDaysCount = days
                                            selectedDays = when (days) {
                                                1 -> listOf(1)
                                                2 -> listOf(1, 4)
                                                3 -> listOf(1, 3, 5)
                                                4 -> listOf(1, 3, 5, 6)
                                                5 -> listOf(1, 2, 3, 5, 6)
                                                6 -> listOf(1, 2, 3, 4, 5, 6)
                                                else -> (1..7).toList()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$days",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) colors.onAccentFill else colors.textPrimary
                                        )
                                    )
                                }
                            }
                        }

                        // Day Toggle Pills
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = s.onboardingPickTrainingDays,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = KumaColors.TextSecondary
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val dayNames = s.dayNamesShort
                                (1..7).forEach { dayNum ->
                                    val isPicked = selectedDays.contains(dayNum)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(if (isPicked) colors.accentFill else KumaColors.SurfaceContainer)
                                        .clickable {
                                            selectedDays = if (isPicked) {
                                                if (selectedDays.size > 1) selectedDays - dayNum else selectedDays
                                            } else {
                                                (selectedDays + dayNum).sorted()
                                            }
                                            selectedDaysCount = selectedDays.size
                                        },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        KumaFitText(
                                            text = dayNames[dayNum - 1],
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                            maxLines = 1,
                                            minFontSize = 6.sp,
                                            allowTighterTracking = true,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.sp,
                                                color = if (isPicked) colors.onAccentFill else colors.textPrimary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        // Step 4: Experience Rank Hero + Experience & Completion
                        OnboardingStepHero(asset = KumaLottieAsset.ONBOARDING_LEVEL)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = s.onboardingStepExp,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = s.onboardingExpDescription,
                                style = MaterialTheme.typography.bodyMedium.copy(color = KumaColors.TextSecondary)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(
                                Triple(
                                    ExperienceLevel.BEGINNER,
                                    s.levelBeginner,
                                    s.onboardingExpBeginnerDesc
                                ),
                                Triple(
                                    ExperienceLevel.INTERMEDIATE,
                                    s.levelIntermediate,
                                    s.onboardingExpIntermediateDesc
                                ),
                                Triple(
                                    ExperienceLevel.ADVANCED,
                                    s.levelAdvanced,
                                    s.onboardingExpAdvancedDesc
                                )
                            ).forEach { (exp, title, desc) ->
                                val isSelected = selectedExperience == exp
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) colors.accentFill.copy(alpha = 0.12f) else KumaColors.SurfaceContainer)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) colors.accentFill else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { selectedExperience = exp }
                                        .padding(16.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) colors.accentText else colors.textPrimary
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall.copy(color = KumaColors.TextMuted)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            // Bottom Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                if (currentStep < 4) {
                    KumaPrimaryButton(
                        text = s.onboardingNextStep(currentStep),
                        onClick = { currentStep += 1 }
                    )
                } else {
                    KumaPrimaryButton(
                        text = s.onboardingFinish,
                        onClick = { finishOnboarding() }
                    )
                }
            }
        }
    }
}

internal fun buildOnboardingStarterRoutines(
    goal: TrainingGoal,
    experienceLevel: ExperienceLevel,
    s: com.bearbones.kumalift.core.localization.AppStrings
): List<RoutineBlueprint> {
    val byId = com.bearbones.kumalift.data.local.ExerciseDataset.allExercises.associateBy { it.id }
    val setDelta = when (experienceLevel) {
        ExperienceLevel.BEGINNER -> -1
        ExperienceLevel.INTERMEDIATE -> 0
        ExperienceLevel.ADVANCED -> 1
    }
    val restDeltaSec = when (experienceLevel) {
        ExperienceLevel.BEGINNER -> 15
        ExperienceLevel.INTERMEDIATE -> 0
        ExperienceLevel.ADVANCED -> -15
    }

    fun starterConfigs(ids: List<String>, baseReps: Int, baseSets: Int): List<RoutineExerciseConfig> {
        val adjSets = (baseSets + setDelta).coerceIn(2, 5)
        val adjReps = when {
            goal == TrainingGoal.STRENGTH -> when (experienceLevel) {
                ExperienceLevel.BEGINNER -> 6
                ExperienceLevel.INTERMEDIATE -> baseReps
                ExperienceLevel.ADVANCED -> 4
            }
            else -> when (experienceLevel) {
                ExperienceLevel.BEGINNER -> (baseReps + 2).coerceAtMost(15)
                ExperienceLevel.INTERMEDIATE -> baseReps
                ExperienceLevel.ADVANCED -> (baseReps - 2).coerceAtLeast(6)
            }
        }
        return ids.mapNotNull { id ->
            byId[id]?.let { ex ->
                val baseRest = if (ex.movementType == com.bearbones.kumalift.domain.model.MovementType.COMPOUND) 120 else 75
                RoutineExerciseConfig(
                    exercise = ex,
                    targetSets = adjSets,
                    targetReps = adjReps,
                    restTimerSeconds = (baseRest + restDeltaSec).coerceIn(45, 180)
                )
            }
        }
    }

    fun resolvedRpe(baseTier: RpeTier): String = when (experienceLevel) {
        ExperienceLevel.BEGINNER -> RpeTier.MODERATE.code
        ExperienceLevel.INTERMEDIATE -> baseTier.code
        ExperienceLevel.ADVANCED -> if (goal == TrainingGoal.STRENGTH) RpeTier.MAXIMAL.code else RpeTier.HEAVY.code
    }

    return when (goal) {
        TrainingGoal.HYPERTROPHY -> {
            val pushConfigs = starterConfigs(listOf("0025", "0047", "0091", "0334", "0201"), baseReps = 10, baseSets = 3)
            val pullConfigs = starterConfigs(listOf("0652", "0818", "0027", "0380", "0294"), baseReps = 10, baseSets = 3)
            val setsPerEx = pushConfigs.firstOrNull()?.targetSets ?: 3
            val durDelta = setDelta * 10
            listOf(
                RoutineBlueprint(
                    id = "starter_push",
                    title = s.routinePushDayTitle,
                    splitCategory = "PPL Split",
                    muscleFocus = "focus_push",
                    estimatedDurationMinutes = (55 + durDelta).coerceAtLeast(35),
                    targetRpeTier = resolvedRpe(RpeTier.HEAVY),
                    exerciseTemplates = pushConfigs.map { it.exercise },
                    exerciseConfigs = pushConfigs,
                    plannedSetsPerExercise = setsPerEx,
                    presetKey = "starter_push",
                    isUserRenamed = false
                ),
                RoutineBlueprint(
                    id = "starter_pull",
                    title = s.routinePullDayTitle,
                    splitCategory = "PPL Split",
                    muscleFocus = "focus_pull",
                    estimatedDurationMinutes = (50 + durDelta).coerceAtLeast(35),
                    targetRpeTier = resolvedRpe(RpeTier.HEAVY),
                    exerciseTemplates = pullConfigs.map { it.exercise },
                    exerciseConfigs = pullConfigs,
                    plannedSetsPerExercise = setsPerEx,
                    presetKey = "starter_pull",
                    isUserRenamed = false
                )
            )
        }
        TrainingGoal.STRENGTH -> {
            val strengthConfigs = starterConfigs(listOf("0043", "0025", "0027", "0091", "0032"), baseReps = 5, baseSets = 4)
            val setsPerEx = strengthConfigs.firstOrNull()?.targetSets ?: 4
            listOf(
                RoutineBlueprint(
                    id = "starter_strength_a",
                    title = s.routineFullBodyTitle,
                    splitCategory = "Full Body",
                    muscleFocus = "focus_compound",
                    estimatedDurationMinutes = (65 + setDelta * 10).coerceAtLeast(45),
                    targetRpeTier = resolvedRpe(RpeTier.HEAVY),
                    exerciseTemplates = strengthConfigs.map { it.exercise },
                    exerciseConfigs = strengthConfigs,
                    plannedSetsPerExercise = setsPerEx,
                    presetKey = "starter_strength_a",
                    isUserRenamed = false
                )
            )
        }
        else -> {
            val generalConfigs = starterConfigs(listOf("0025", "0027", "0043", "0085", "0091"), baseReps = 10, baseSets = 3)
            val setsPerEx = generalConfigs.firstOrNull()?.targetSets ?: 3
            listOf(
                RoutineBlueprint(
                    id = "starter_general_full",
                    title = s.routineUpperLowerTitle,
                    splitCategory = "Upper / Lower",
                    muscleFocus = "focus_conditioning",
                    estimatedDurationMinutes = (45 + setDelta * 10).coerceAtLeast(30),
                    targetRpeTier = resolvedRpe(RpeTier.MODERATE),
                    exerciseTemplates = generalConfigs.map { it.exercise },
                    exerciseConfigs = generalConfigs,
                    plannedSetsPerExercise = setsPerEx,
                    presetKey = "starter_general_full",
                    isUserRenamed = false
                )
            )
        }
    }
}

@Composable
private fun OnboardingStepHero(
    asset: KumaLottieAsset,
    size: androidx.compose.ui.unit.Dp = 116.dp
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        KumaLottie(
            asset = asset,
            modifier = Modifier.size(size),
            isPlaying = true,
            loop = false
        )
    }
}
