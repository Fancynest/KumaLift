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
    val weightKg: Double
)

@Serializable
data class PlateItem(
    val weight: Double,
    val enabled: Boolean
)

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
    val bars: List<BarEquipment> = listOf(
        BarEquipment("olympic", "Olympic Bar", 20.0),
        BarEquipment("women", "Women's Bar", 15.0),
        BarEquipment("ez", "EZ Bar", 10.0)
    ),
    val defaultBarId: String = "olympic",
    val platesKg: List<PlateItem> = listOf(
        PlateItem(25.0, true),
        PlateItem(20.0, true),
        PlateItem(15.0, true),
        PlateItem(10.0, true),
        PlateItem(5.0, true),
        PlateItem(2.5, true),
        PlateItem(1.25, true),
        PlateItem(0.5, true)
    ),
    val platesLb: List<PlateItem> = listOf(
        PlateItem(45.0, true),
        PlateItem(35.0, true),
        PlateItem(25.0, true),
        PlateItem(10.0, true),
        PlateItem(5.0, true),
        PlateItem(2.5, true)
    ),
    val showPlateCalculator: Boolean = true,
    val plateCalculatorRoundingKg: Boolean = true
)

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
    val lastBackupContentHash: String? = null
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
