package com.bearbones.kumalift.domain.model

import com.bearbones.kumalift.core.backup.BackupErrorCode
import com.bearbones.kumalift.core.localization.AppStrings
import kotlinx.serialization.Serializable

@Serializable
enum class AthleteSex {
    UNSPECIFIED,
    MALE,
    FEMALE
}

@Serializable
enum class TrainingGoal {
    HYPERTROPHY,
    STRENGTH,
    ENDURANCE,
    FAT_LOSS,
    GENERAL
}

@Serializable
enum class WeightUnit {
    KG,
    LB
}

@Serializable
enum class DistanceUnit {
    KILOMETERS,
    MILES
}

@Serializable
enum class BodyMeasurementUnit {
    CM,
    IN
}

@Serializable
enum class LengthUnit {
    CM,
    IN
}

@Serializable
enum class FirstDayOfWeek {
    MONDAY,
    SUNDAY,
    SATURDAY
}

@Serializable
enum class TimeFormatPreference {
    SYSTEM,
    H12,
    H24
}

@Serializable
enum class DateFormatPreference {
    SYSTEM,
    DMY,
    MDY,
    YMD
}

@Serializable
enum class WorkoutTimerStart {
    ON_START,
    ON_FIRST_SET
}

@Serializable
enum class PrefillSource {
    LAST_SESSION,
    BEST_SET,
    NONE
}

@Serializable
enum class IntensityScale {
    RPE,
    RIR
}

@Serializable
data class BarEquipment(
    val id: String,
    val name: String,
    val weightKg: Double,
    val weightLb: Double? = null
) {
    fun displayWeight(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> weightKg
        WeightUnit.LB -> weightLb ?: when (id) {
            "olympic" -> 45.0
            "women" -> 35.0
            "ez" -> 25.0
            else -> ((weightKg * 2.20462262185 * 2.0).toInt() / 2.0).coerceAtLeast(1.0)
        }
    }
}

@Serializable
data class PlateItem(
    val weight: Double,
    val enabled: Boolean,
    val maxPairs: Int? = null
) {
    val effectiveMaxPairs: Int?
        get() = if (!enabled) 0 else maxPairs?.coerceAtLeast(0)
}

@Serializable
enum class DumbbellStyle {
    FIXED,
    LOADABLE,
    BOTH
}

@Serializable
data class GymEquipmentProfile(
    val id: String,
    val name: String,
    val availableEquipment: Set<Equipment> = Equipment.entries.toSet(),
    val dumbbellStyle: DumbbellStyle = DumbbellStyle.FIXED,
    val dumbbellHandleKg: Double = 2.0,
    val dumbbellHandleLb: Double = 5.0,
    val dumbbellHandle2Kg: Double? = null,
    val dumbbellHandle2Lb: Double? = null,
    val dumbbellCount: Int = 2,
    val kettlebellCount: Int = 2,
    val bars: List<BarEquipment> = defaultStandardBars(),
    val defaultBarId: String = "olympic",
    val platesKg: List<PlateItem> = defaultMetricPlates(),
    val platesLb: List<PlateItem> = defaultImperialPlates(),
    val dumbbellPlatesKg: List<PlateItem>? = null,
    val dumbbellPlatesLb: List<PlateItem>? = null,
    val resistanceBandsKg: List<Double> = DEFAULT_RESISTANCE_BANDS_KG
) {
    val hasBarbell: Boolean
        get() = Equipment.BARBELL in availableEquipment

    val hasResistanceBand: Boolean
        get() = Equipment.BAND in availableEquipment

    val hasDumbbell: Boolean
        get() = Equipment.DUMBBELL in availableEquipment

    val hasKettlebell: Boolean
        get() = Equipment.KETTLEBELL in availableEquipment

    val hasLoadableDumbbell: Boolean
        get() = hasDumbbell && dumbbellStyle != DumbbellStyle.FIXED

    val needsPlateInventory: Boolean
        get() = hasBarbell || hasLoadableDumbbell

    fun handleWeight(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> dumbbellHandleKg.coerceIn(0.05, 30.0)
        WeightUnit.LB -> dumbbellHandleLb.coerceIn(0.1, 65.0)
    }

    fun secondaryHandleWeight(unit: WeightUnit): Double? = when (unit) {
        WeightUnit.KG -> dumbbellHandle2Kg?.coerceIn(0.05, 30.0)
        WeightUnit.LB -> dumbbellHandle2Lb?.coerceIn(0.1, 65.0)
    }

    fun effectiveHandleWeight(unit: WeightUnit, stickIndex: Int = 0): Double {
        if (stickIndex == 1 && dumbbellCount.coerceIn(1, 2) == 2) {
            return secondaryHandleWeight(unit) ?: handleWeight(unit)
        }
        return handleWeight(unit)
    }

    fun hasDistinctSecondHandle(unit: WeightUnit): Boolean {
        val h2 = secondaryHandleWeight(unit) ?: return false
        return kotlin.math.abs(h2 - handleWeight(unit)) >= 0.0005
    }

    fun platesForUnit(unit: WeightUnit): List<PlateItem> = when (unit) {
        WeightUnit.KG -> platesKg
        WeightUnit.LB -> platesLb
    }

    fun dumbbellPlatesForUnit(unit: WeightUnit): List<PlateItem> = when (unit) {
        WeightUnit.KG -> dumbbellPlatesKg ?: platesKg
        WeightUnit.LB -> dumbbellPlatesLb ?: platesLb
    }

    fun platesForEquipment(unit: WeightUnit, isDumbbell: Boolean): List<PlateItem> =
        if (isDumbbell) dumbbellPlatesForUnit(unit) else platesForUnit(unit)

    fun maxImplementCountFor(equipment: Equipment): Int = when (equipment) {
        Equipment.DUMBBELL -> dumbbellCount.coerceIn(1, 2)
        Equipment.KETTLEBELL -> kettlebellCount.coerceIn(1, 2)
        else -> 1
    }

    fun calculatorImplements(unit: WeightUnit): List<BarEquipment> = buildList {
        if (hasBarbell) {
            addAll(bars.ifEmpty { defaultStandardBars() })
        }
        if (hasLoadableDumbbell) {
            add(
                BarEquipment(
                    id = LOADABLE_DUMBBELL_BAR_ID,
                    name = LOADABLE_DUMBBELL_DEFAULT_NAME,
                    weightKg = dumbbellHandleKg,
                    weightLb = dumbbellHandleLb
                )
            )
        }
        if (isEmpty()) {
            addAll(bars.ifEmpty { defaultStandardBars() })
        }
    }

    companion object {
        const val DEFAULT_PROFILE_ID = "default_gym"
        const val DEFAULT_PROFILE_NAME = "Full Gym"
        const val LOADABLE_DUMBBELL_BAR_ID = "db_handle"
        const val LOADABLE_DUMBBELL_DEFAULT_NAME = "DB Handle"
        val DEFAULT_RESISTANCE_BANDS_KG = listOf(5.0, 10.0, 15.0, 25.0, 35.0)

        fun defaultStandardBars(): List<BarEquipment> = listOf(
            BarEquipment("olympic", "Olympic Bar", 20.0, 45.0),
            BarEquipment("women", "Women's Bar", 15.0, 35.0),
            BarEquipment("ez", "EZ Bar", 10.0, 25.0)
        )

        fun defaultMetricPlates(stockPairs: Map<Double, Int?> = emptyMap()): List<PlateItem> =
            listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25, 0.5).map { w ->
                val pairs = stockPairs[w]
                PlateItem(
                    weight = w,
                    enabled = pairs != 0,
                    maxPairs = pairs
                )
            }

        fun defaultImperialPlates(stockPairs: Map<Double, Int?> = emptyMap()): List<PlateItem> =
            listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5, 1.25).map { w ->
                val pairs = stockPairs[w]
                PlateItem(
                    weight = w,
                    enabled = pairs != 0,
                    maxPairs = pairs
                )
            }
    }
}

@Serializable
enum class SoundProfile {
    KUMA,
    SILENT_VIBRATE,
    SILENT
}

@Serializable
enum class RestTimerSoundSource {
    BUILTIN,
    SYSTEM_DEFAULT,
    CUSTOM
}

@Serializable
enum class SoundVolume(val multiplier: Float, val percent: Int = (multiplier * 100).toInt()) {
    MUTE(0.00f, 0),
    LOW(0.30f, 30),
    MEDIUM(0.50f, 50),
    NORMAL(1.00f, 100)
}

@Serializable
enum class OneRepMaxFormula {
    EPLEY,
    BRZYCKI,
    LOMBARDI,
    OCONNER
}

@Serializable
enum class PrMetricType {
    WEIGHT,
    E1RM,
    SET_VOLUME
}

@Serializable
enum class BodyweightVolumeMode {
    ADDED_ONLY,
    BODYWEIGHT_PLUS_ADDED
}

@Serializable
enum class AppTheme {
    DARK,
    LIGHT,
    SYSTEM
}

@Serializable
enum class WidgetGlassStyle {
    FROSTED,
    CLEAR
}

@Serializable
enum class AppLanguage {
    SYSTEM,
    ID,
    EN
}

@Serializable
enum class AppTextScale {
    SYSTEM,
    SMALL,
    DEFAULT,
    LARGE,
    XLARGE
}

@Serializable
enum class BackupFrequency {
    DAILY,
    WEEKLY,
    MONTHLY
}

@Serializable
enum class AppLockType {
    NONE,
    BIOMETRIC,
    PIN
}

@Serializable
enum class LockTimeout {
    IMMEDIATE,
    ONE_MIN,
    FIVE_MIN,
    FIFTEEN_MIN
}

@Serializable
data class ProfileSettings(
    val name: String = "",
    val username: String = "",
    val bio: String = "",
    val link: String = "",
    val birthday: String = "",
    val avatarUri: String? = null,
    val bodyweightKg: Double? = null,
    val heightCm: Double? = null,
    val birthYear: Int? = null,
    val sex: AthleteSex = AthleteSex.UNSPECIFIED,
    val experienceLevel: ExperienceLevel? = ExperienceLevel.INTERMEDIATE,
    val goal: TrainingGoal? = TrainingGoal.HYPERTROPHY,
    val trainingDaysPerWeek: Int = 4,
    val selectedTrainingDays: List<Int> = listOf(1, 3, 5, 6),
    val hasCompletedOnboarding: Boolean = false,
    val activeProgramId: String = DEFAULT_PROGRAM_ID
)

/**
 * Resets all onboarding-configurable fields back to a clean neutral state when the user skips.
 */
fun skippedOnboardingSettings(current: UserSettings): UserSettings = current.copy(
    appearance = current.appearance.copy(language = AppLanguage.SYSTEM),
    profile = current.profile.copy(
        goal = null,
        trainingDaysPerWeek = 0,
        selectedTrainingDays = emptyList(),
        experienceLevel = null,
        hasCompletedOnboarding = true
    )
)

@Serializable
data class UnitSettings(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val bodyMeasurementUnit: BodyMeasurementUnit = BodyMeasurementUnit.CM,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.MONDAY,
    val timeFormat: TimeFormatPreference = TimeFormatPreference.SYSTEM,
    val dateFormat: DateFormatPreference = DateFormatPreference.SYSTEM
)

@Serializable
data class LoggingSettings(
    val restTimerDefaultSec: Int = 90,
    val restTimerSeparateByType: Boolean = false,
    val restTimerCompoundSec: Int = 150,
    val restTimerIsolationSec: Int = 75,
    val restTimerAutoStart: Boolean = true,
    val restTimerAddStepSec: Int = 30,
    val restTimerSubtractStepSec: Int = 15,
    val workoutTimerStart: WorkoutTimerStart = WorkoutTimerStart.ON_START,
    val weightStepKgBarbell: Double = 2.5,
    val weightStepKgDumbbell: Double = 2.0,
    val weightStepKgCable: Double = 2.5,
    val weightStepKgMachine: Double = 2.5,
    val weightStepKgBodyweight: Double = 0.5,
    val repStep: Int = 1,
    val defaultSetCount: Int = 3,
    val prefillSource: PrefillSource = PrefillSource.LAST_SESSION,
    val showPreviousColumn: Boolean = true,
    val trackIntensity: Boolean = true,
    val intensityScale: IntensityScale = IntensityScale.RPE,
    val enabledSetTypes: Set<SetType> = SetType.entries.toSet(),
    val compactSetRows: Boolean = false,
    val keepScreenOn: Boolean = true,
    val confirmFinish: Boolean = true,
    val staleWorkoutHours: Int = 6,
    val soundAlerts: Boolean = true,
    val plateCalculatorEnabled: Boolean = true,
    val smartSupersetScrolling: Boolean = false,
    val implementCountOverrides: Map<String, Int> = emptyMap()
)

@Serializable
data class EquipmentSettings(
    val bars: List<BarEquipment> = GymEquipmentProfile.defaultStandardBars(),
    val defaultBarId: String = "olympic",
    val platesKg: List<PlateItem> = GymEquipmentProfile.defaultMetricPlates(),
    val platesLb: List<PlateItem> = GymEquipmentProfile.defaultImperialPlates(),
    val showPlateCalculator: Boolean = true,
    val plateCalculatorRoundingKg: Boolean = true,
    val profiles: List<GymEquipmentProfile> = emptyList(),
    val activeProfileId: String? = null
) {
    fun resolvedProfiles(): List<GymEquipmentProfile> =
        if (profiles.isNotEmpty()) {
            profiles
        } else {
            listOf(
                GymEquipmentProfile(
                    id = GymEquipmentProfile.DEFAULT_PROFILE_ID,
                    name = GymEquipmentProfile.DEFAULT_PROFILE_NAME,
                    bars = bars.ifEmpty { GymEquipmentProfile.defaultStandardBars() },
                    defaultBarId = defaultBarId,
                    platesKg = platesKg.ifEmpty { GymEquipmentProfile.defaultMetricPlates() },
                    platesLb = platesLb.ifEmpty { GymEquipmentProfile.defaultImperialPlates() }
                )
            )
        }

    fun effectiveActiveProfile(): GymEquipmentProfile {
        val list = resolvedProfiles()
        return list.firstOrNull { it.id == activeProfileId } ?: list.first()
    }

    fun withProfilesUpdated(
        updatedProfiles: List<GymEquipmentProfile>,
        nextActiveProfileId: String? = activeProfileId
    ): EquipmentSettings {
        val safeList = updatedProfiles.ifEmpty { resolvedProfiles() }
        val active = safeList.firstOrNull { it.id == nextActiveProfileId } ?: safeList.first()
        return copy(
            profiles = safeList,
            activeProfileId = active.id,
            bars = active.bars.ifEmpty { GymEquipmentProfile.defaultStandardBars() },
            defaultBarId = active.defaultBarId,
            platesKg = active.platesKg,
            platesLb = active.platesLb
        )
    }

    fun withActiveProfileUpdated(transform: (GymEquipmentProfile) -> GymEquipmentProfile): EquipmentSettings {
        val list = resolvedProfiles()
        val currentActive = effectiveActiveProfile()
        val transformed = transform(currentActive)
        val normalized = transformed.copy(
            availableEquipment = transformed.availableEquipment.ifEmpty { setOf(Equipment.BODYWEIGHT) },
            dumbbellCount = transformed.dumbbellCount.coerceIn(1, 2),
            kettlebellCount = transformed.kettlebellCount.coerceIn(1, 2),
            bars = transformed.bars.ifEmpty { GymEquipmentProfile.defaultStandardBars() },
            defaultBarId = transformed.bars.firstOrNull { it.id == transformed.defaultBarId }?.id
                ?: transformed.bars.firstOrNull()?.id
                ?: "olympic"
        )
        val nextList = list.map { if (it.id == currentActive.id) normalized else it }
        return withProfilesUpdated(nextList, normalized.id)
    }
}

@Serializable
data class NotificationSettings(
    val soundProfile: SoundProfile = SoundProfile.KUMA,
    val soundVolume: Int = 50,
    val restTimerSoundSource: RestTimerSoundSource = RestTimerSoundSource.BUILTIN,
    val customRestTimerSoundPath: String? = null,
    val customRestTimerSoundName: String? = null,
    val restTimerAlert: Boolean = true,
    val countdownBeeps: Boolean = false,
    val ongoingWorkout: Boolean = true,
    val workoutReminders: Boolean = false,
    val reminderDays: Set<Int> = setOf(1, 2, 4, 5), // Mon, Tue, Thu, Fri
    val reminderTime: String = "17:00",
    val streakReminder: Boolean = false,
    val streakReminderTime: String = "20:00",
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "06:00"
) {
    val soundVolumeMultiplier: Float
        get() = if (soundVolume <= 0) 0f else (soundVolume / 100f).coerceIn(0f, 1f)
}

@Serializable
data class CalculationSettings(
    val oneRepMaxFormula: OneRepMaxFormula = OneRepMaxFormula.EPLEY,
    val maxRepsForEstimate: Int = 10,
    val prMetrics: Set<PrMetricType> = setOf(PrMetricType.WEIGHT, PrMetricType.E1RM),
    val repRangePrs: Boolean = true,
    val includeWarmupInVolume: Boolean = false,
    val includeDropSetsInVolume: Boolean = true,
    val includeFailureSetsInVolume: Boolean = true,
    val bodyweightVolumeMode: BodyweightVolumeMode = BodyweightVolumeMode.ADDED_ONLY,
    val weeklyVolumeTargetKg: Double? = null
)

@Serializable
data class AppearanceSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val dynamicColor: Boolean = false,
    val highContrast: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val textScale: AppTextScale = AppTextScale.SYSTEM,
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    val leftHandedMode: Boolean = false,
    val showWeeklyHorizon: Boolean = true,
    val showWorkoutCalendar: Boolean = true,
    val showMonthlyGlance: Boolean = true,
    val showRecentWorkouts: Boolean = true,
    val recentWorkoutsCount: Int = 5,
    val widgetGlassStyle: WidgetGlassStyle = WidgetGlassStyle.FROSTED
)

@Serializable
data class DataBackupSettings(
    val autoBackupEnabled: Boolean = false,
    val autoBackupToGoogleDrive: Boolean = false,
    val autoBackupFrequency: BackupFrequency = BackupFrequency.WEEKLY,
    val autoBackupFolderUri: String? = null,
    val autoBackupFolderName: String? = null,
    val autoBackupKeepLast: Int = 5,
    val backupReminderDays: Int = 30,
    val lastBackupEpochMs: Long? = null,
    val lastReminderDismissedEpochMs: Long? = null,
    val lastBackupResultSuccess: Boolean? = null,
    val lastBackupResultError: String? = null,
    val lastBackupFileName: String? = null,
    val lastBackupContentHash: String? = null,
    val includeProgressPhotosInBackup: Boolean = false
) {
    fun localizedError(s: AppStrings): String? {
        val err = lastBackupResultError ?: return null
        return BackupErrorCode.fromCode(err).localizedMessage(s)
    }
}

@Serializable
data class SecuritySettings(
    val appLock: AppLockType = AppLockType.NONE,
    val pinHash: String? = null,
    val lockTimeout: LockTimeout = LockTimeout.IMMEDIATE,
    val hideInAppSwitcher: Boolean = false,
    val localLogging: Boolean = false
)

@Serializable
data class HealthSettings(
    val healthEnabled: Boolean = false,
    val writeWorkouts: Boolean = true,
    val writeBodyWeight: Boolean = false,
    val readBodyWeight: Boolean = false,
    val syncBodyMetrics: Boolean = false,
    val lastWeightSyncRecordId: String? = null,
    val lastWeightSyncEpochMs: Long? = null,
    val lastHeightSyncRecordId: String? = null,
    val lastHeightSyncEpochMs: Long? = null
)

@Serializable
data class SmartwatchSettings(
    val companionEnabled: Boolean = false,
    val liveTimerSync: Boolean = true,
    val hapticAlertsOnWatch: Boolean = true,
    val autoConnectOnWorkoutStart: Boolean = true
)

@Serializable
enum class AiAutonomyMode {
    ASK_EVERY_TIME,
    AUTO_SAFE_ACTIONS
}

@Serializable
data class AiSettings(
    val modelId: String = "gemini-2.5-flash",
    val preferencesNote: String = "",
    val autonomyMode: AiAutonomyMode = AiAutonomyMode.AUTO_SAFE_ACTIONS,
    val proactiveSuggestionsEnabled: Boolean = true
)

@Serializable
data class ShareItemOffset(
    val x: Float,
    val y: Float
)

@Serializable
data class ShareCustomStyleSlot(
    val slotIndex: Int,
    val name: String,
    val templateStyleName: String,
    val aspectRatioName: String,
    val backgroundModeName: String,
    val solidBackgroundColorArgb: Long,
    val accentColorArgb: Long,
    val selectedWorkoutStatIds: List<String> = emptyList(),
    val customItemPositions: Map<String, ShareItemOffset> = emptyMap(),
    val customItemScales: Map<String, Float> = emptyMap(),
    val showBrandWatermark: Boolean = true
)

@Serializable
data class ShareSettings(
    val selectedWorkoutStatIds: List<String> = DEFAULT_WORKOUT_SHARE_STAT_IDS,
    val customItemPositions: Map<String, ShareItemOffset> = emptyMap(),
    val customItemScales: Map<String, Float> = emptyMap(),
    val showBrandWatermark: Boolean = true,
    val customSolidBackgroundArgb: Long = 0xFF0C0E12L,
    val customAccentArgb: Long = 0xFFC6FF3DL,
    val customStyleSlots: List<ShareCustomStyleSlot> = emptyList()
) {
    companion object {
        val DEFAULT_WORKOUT_SHARE_STAT_IDS = listOf("DURATION", "VOLUME", "PR_COUNT")
    }
}

@Serializable
data class UserSettings(
    val settingsVersion: Int = 1,
    val profile: ProfileSettings = ProfileSettings(),
    val units: UnitSettings = UnitSettings(),
    val logging: LoggingSettings = LoggingSettings(),
    val equipment: EquipmentSettings = EquipmentSettings(),
    val notifications: NotificationSettings = NotificationSettings(),
    val calculations: CalculationSettings = CalculationSettings(),
    val appearance: AppearanceSettings = AppearanceSettings(),
    val dataBackup: DataBackupSettings = DataBackupSettings(),
    val security: SecuritySettings = SecuritySettings(),
    val health: HealthSettings = HealthSettings(),
    val smartwatch: SmartwatchSettings = SmartwatchSettings(),
    val ai: AiSettings = AiSettings(),
    val share: ShareSettings = ShareSettings()
)
