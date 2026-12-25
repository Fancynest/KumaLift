package com.bearbones.kumalift.core.localization

/**
 * Type-safe string contract for KumaLift UI and user-facing messages.
 * Missing translations in either English or Indonesian will trigger compile errors.
 */
interface AppStrings {
    // Common Actions & Words
    val appName: String
    val back: String
    val save: String
    val cancel: String
    val close: String
    val done: String
    val edit: String
    val delete: String
    val remove: String
    val add: String
    val search: String
    val finish: String
    val all: String
    val yes: String
    val no: String
    val custom: String
    val never: String
    val recorded: String
    val athleteDefault: String
    val athleteUsernameDefault: String
    val unitKg: String
    val unitLb: String
    val minAbbrev: String
    val daysAbbrev: String
    val repsAbbrev: String
    val setsAbbrev: String

    // Bottom Navigation & Mini-bar
    val tabHome: String
    val tabWorkouts: String
    val tabExercises: String
    val tabProgress: String
    val tabProfile: String
    val workoutInProgress: String
    val resume: String
    val pause: String
    val play: String
    val complete: String

    // Home Screen
    val greetingMorning: String
    val greetingAfternoon: String
    val greetingEvening: String
    val phaseHypertrophy: String
    val phaseStrength: String
    val phaseGeneral: String
    val phaseEndurance: String
    val phaseFatLoss: String
    val programEndurance: String
    val programFatLoss: String
    val goalEndurance: String
    val goalFatLoss: String
    val routineDetailTitle: String
    val editRoutineButton: String
    val editRoutineTitle: String
    val moveUpAction: String
    val moveDownAction: String
    val pauseWorkoutButton: String
    val resumeWorkoutButton: String
    val cancelWorkoutButton: String
    val cancelWorkoutDialogTitle: String
    val cancelWorkoutDialogMessage: String
    val trainingScheduleTitle: String
    val trainingGoalTitle: String
    val exerciseNotesLabel: String
    val exerciseNotesPlaceholder: String
    fun volumeThisWeek(vol: String): String
    fun goalProgress(pct: Int, current: Int, target: Int): String
    fun prRecordsCount(count: Int): String
    val backupReminderTitle: String
    val backupReminderBody: String
    val backupButton: String
    val thisWeekLabel: String
    fun workoutsTargetCount(current: Int, target: Int): String
    val daysMondayStart: List<String>
    val daysSundayStart: List<String>
    val daysSaturdayStart: List<String>
    val todaysSchedule: String
    val readyToTrain: String
    val customRoutine: String
    fun routineSubtitle(exercisesCount: Int, mins: Int): String
    val startEmptyOrPickHint: String
    val startWorkoutButton: String
    val freestyleWorkoutName: String
    val totalSessionsLabel: String
    val totalSessionsSubtext: String
    val totalVolumeLabel: String
    val totalVolumeSubtext: String
    val recordsPrLabel: String
    val recordsPrSubtext: String
    val recentWorkoutsLabel: String
    val noRecentWorkouts: String
    val freestyleWorkoutCardTitle: String
    val freestyleWorkoutCardSubtitle: String

    // Exercise Catalog & Detail
    val exercisesTitle: String
    val createExerciseButton: String
    val searchExerciseHint: String
    val allMusclesFilter: String
    val allEquipmentFilter: String
    val allTypesFilter: String
    fun exercisesCountHeader(count: Int): String
    val resetFilters: String
    val addExerciseToWorkout: String
    val summaryTab: String
    val howToTab: String
    fun targetMuscleLabel(muscle: String): String
    fun secondaryMusclesLabel(muscles: String): String
    val stabilizerMusclesDefault: String
    fun howToLogEquipmentTitle(equipment: String): String
    val noWorkoutLogsYet: String
    val heaviestWeightTab: String
    val oneRepMaxTab: String
    val bestSetVolumeTab: String
    val personalRecordsSection: String
    val pinnedNoteSection: String
    val pinnedNotePlaceholder: String
    val saveNoteButton: String
    val instructionsHeader: String
    fun howToLogDialogTitle(equipment: String): String
    fun howToLogDialogBody(equipment: String): String
    val strengthLevelTitle: String
    val strengthLevelHelpContentDesc: String
    val strengthLevelHelpDialog: String
    val strengthLevelHint: String
    fun strengthLevelReadyNoRecords(exerciseName: String): String
    fun strengthLevelSummary(tierLabel: String, oneRmFormatted: String, bwRatioFormatted: String): String
    val strengthLevelDialogTitle: String
    val strengthLevelDialogDesc: String
    val strengthTierBeginner: String
    val strengthTierNovice: String
    val strengthTierIntermediate: String
    val strengthTierAdvanced: String
    val strengthTierElite: String
    val birthYearInputHint: String
    val syncWeightFromHealthAction: String
    val stepByStepHeader: String
    fun pinnedNoteAutoHint(exerciseName: String): String
    val pinnedNoteInputPlaceholder: String
    val prHelpContentDesc: String
    val prHelpDialog: String
    val infoTitle: String
    val understandButton: String
    val defaultStep1: String
    val defaultStep2: String
    val defaultStep3: String
    val defaultStep4: String

    // Create Exercise Form
    val createExerciseTitle: String
    val editExerciseTitle: String
    val exerciseNameLabel: String
    val exerciseNamePlaceholder: String
    val exerciseNameRequiredError: String
    val equipmentLabel: String
    val equipmentSub: String
    val primaryMuscleLabel: String
    val primaryMuscleSub: String
    val secondaryMusclesLabel: String
    val secondaryMusclesSub: String
    val movementTypeLabel: String
    val movementTypeSub: String
    val movementCompoundDesc: String
    val movementIsolationDesc: String

    // Routines Screen & Create Routine
    val workoutRoutinesTitle: String
    val createRoutineButton: String
    val trainingProgramHeader: String
    val weeklyAdherenceLabel: String
    val allProgramsCategory: String
    val programHypertrophy: String
    val programHypertrophyDesc: String
    val programStrength: String
    val programGeneral: String
    fun adherenceProgress(current: Int, target: Int): String
    val startRoutineButton: String
    val newBadge: String
    fun lastPerformedDaysAgo(days: String): String
    val deleteRoutineContentDesc: String
    val deleteRoutineDialogTitle: String
    val deleteRoutineDialogMessage: String
    val createRoutineTitle: String
    val routineNameLabel: String
    val routineNamePlaceholder: String
    val routineNameRequiredError: String
    val routineCategoryLabel: String
    val targetRpeTierLabel: String
    val exercisesInRoutineHeader: String
    val addExerciseToRoutineButton: String
    val addAnotherExerciseButton: String
    val noExercisesInRoutineYet: String
    val reorderExercisesHint: String
    val customCategoryPlaceholder: String
    val targetRpeSub: String
    val deleteRoutineExerciseContentDesc: String
    val exercisePickerTitle: String
    val exercisePickerSearchPlaceholder: String
    val exercisePickerAddedBadge: String
    val estimatedDurationLabel: String
    val targetIntensityLabel: String
    val muscleFocusLabel: String
    val autoLabel: String
    val exercisesInRoutineRequiredError: String
    fun exercisesFoundCount(count: Int): String
    val rpeTiers: List<String>
    val presetRoutineCategories: List<String>
    val routineActiveDaysLabel: String
    val routineActiveDaysSubtitle: String

    // Multi Training Programs
    val trainingProgramsTitle: String
    val newProgramButton: String
    val createProgramTitle: String
    val editProgramTitle: String
    val programNameLabel: String
    val programNamePlaceholder: String
    val programNameRequiredError: String
    val programDescriptionLabel: String
    val programDescriptionPlaceholder: String
    val programCategoryLabel: String
    val programTargetDaysLabel: String
    val daysPerWeek: String
    val activeBadge: String
    val useProgramButton: String
    val switchProgramHint: String
    val switchProgramButton: String
    val activeProgramCardSubtitle: String
    val deleteProgramTitle: String
    fun deleteProgramMessage(name: String, routineCount: Int): String
    val cannotDeleteOnlyProgram: String
    fun routinesInProgramCount(count: Int): String
    val noRoutinesInProgramYet: String
    fun createRoutineForProgramHint(name: String): String
    val programActiveDaysLabel: String
    val maxDaysNotice: String
    val minDaysNotice: String
    val restDayTitle: String
    val restDayAllProgramsMessage: String
    fun restDayProgramMessage(name: String): String
    fun nextWorkoutScheduled(routineTitle: String, dayName: String): String

    // Active Workout Logger
    val workoutLogTitle: String
    val finishWorkoutButton: String
    val activeWorkoutBadge: String
    val completedTargetLabel: String
    fun completedSetsProgress(completed: Int, total: Int, pct: Int): String
    val addExerciseButton: String
    val finishWorkoutModalTitle: String
    val finishWorkoutModalMessage: String
    val emptyWorkoutFinishDialogTitle: String
    val emptyWorkoutNoExercisesMessage: String
    val emptyWorkoutNoCompletedSetsMessage: String
    val discardWorkoutAction: String
    val minimizeWorkoutModalTitle: String
    val minimizeWorkoutModalMessage: String
    val stayButton: String
    val minimizeButton: String
    val noActiveSessionMessage: String
    val setColumnHeader: String
    val prevColumnHeader: String
    fun weightColumnHeader(unit: String): String
    val repsColumnHeader: String
    val timeColumnHeader: String
    val rpeColumnHeader: String
    val rirColumnHeader: String
    val checkColumnHeader: String
    val addSetButton: String
    val restTimerHeader: String
    val skipRestButton: String
    val replaceExerciseAction: String
    val removeExerciseAction: String

    // Workout Summary
    val workoutSummaryHeader: String
    val workoutCompletedTitle: String
    val workoutCompletedSubtitle: String
    val saveAndCloseButton: String
    val workoutDurationStat: String
    val activeSessionSubtext: String
    val totalVolumeStat: String
    val totalTonnageSubtext: String
    val totalSetsStat: String
    fun completedPercent(pct: Int): String
    val targetRestStat: String
    fun secondsShort(sec: Int): String
    val perSetIntervalSubtext: String
    val prsAchievedStat: String
    val newRecordPrBadge: String
    val trainedMuscleFocusHeader: String
    val noCompletedVolumeRecord: String
    val saveAndFinishSessionButton: String
    val todaySummaryPrefix: String
    val muscleDistributionHeader: String

    // Progress & Analytics
    val progressAndAnalyticsTitle: String
    val estimatedOneRepMaxHeader: String
    val noPrsLoggedYet: String
    val weeklyVolumeTonnageHeader: String
    val noVolumeHistoryYet: String
    val personalRecordsHeader: String
    val noPersonalRecordsYet: String
    val metricDurationLabel: String
    val metricVolumeLabel: String
    val metricRepsLabel: String
    val avgPrefix: String
    fun progressActualLiftLabel(liftSummary: String): String
    fun progressRecentSessionsCount(count: Int): String
    fun progressRecentWeeksCount(count: Int): String
    val todayShortLabel: String
    fun avgMinutesLabel(mins: Int): String
    val prRecordsStatLabel: String
    fun volumeStatLabel(unit: String): String
    val workoutDurationMetricLabel: String
    val totalVolumeLiftedMetricLabel: String
    val totalRepetitionsMetricLabel: String
    val profileDurationChartSubtitle: String
    val profileVolumeChartSubtitle: String
    val profileRepsChartSubtitle: String
    val noWorkoutDataChartMessage: String

    // Profile (Me) Screen
    val profileTitle: String
    val dashboardSection: String
    val statisticsCardTitle: String
    val statisticsCardSubtitle: String
    val exercisesCardTitle: String
    val exercisesCardSubtitle: String
    val measuresCardTitle: String
    val measuresCardSubtitle: String
    val calendarCardTitle: String
    fun trainingDaysSubtitle(days: Int): String
    val allWorkoutsHeader: String
    val viewAllButton: String
    val noWorkoutsCompletedYet: String
    val editProfileTitle: String
    val profileNameInputLabel: String
    val profileNamePlaceholder: String
    val usernameInputLabel: String
    val targetDaysInputLabel: String
    val trainingGoalLabel: String
    val bodyMeasuresTitle: String
    val bodyWeightMeasureLabel: String
    val bodyFatMeasureLabel: String
    val chestMeasureLabel: String
    val waistMeasureLabel: String
    val armsMeasureLabel: String
    val thighsMeasureLabel: String
    val saveMeasuresButton: String
    val adjustPhotoTitle: String
    val adjustPhotoDescription: String
    val zoomLabel: String
    val usePhotoButton: String
    val changePictureButton: String
    val publicProfileSection: String
    val profileBioLabel: String
    val profileBioFieldPlaceholder: String
    val profileBioPlaceholder: String
    val privateProfileSection: String
    val sexFieldLabel: String
    val sexMale: String
    val sexFemale: String
    val birthdayFieldLabel: String
    val birthdayFieldPlaceholder: String
    val bodyHeightMeasureLabel: String
    fun workoutSummaryMovements(count: Int): String
    val updateButton: String

    // Settings Screens
    val settingsTitle: String
    val accountGroupTitle: String
    val preferencesGroupTitle: String
    val systemGroupTitle: String
    val dangerZoneGroupTitle: String
    val profileSettingsRow: String
    val accountSettingsRow: String
    val notificationsSettingsRow: String
    val workoutsSettingsRow: String
    val unitsSettingsRow: String
    val languageSettingsRow: String
    val themeSettingsRow: String
    val exportImportSettingsRow: String
    val aboutLicensesSettingsRow: String

    // Settings - Account
    val memberStatusLabel: String
    val memberFreeOffline: String
    val offlineModeLabel: String
    val offlineModeDescription: String
    val userIdLabel: String
    val deviceIdLabel: String

    // Settings - Notifications
    val dailyWorkoutReminderTitle: String
    val dailyWorkoutReminderSubtitle: String
    val notificationPermissionRequiredTitle: String
    val notificationPermissionRequiredBody: String
    val openNotificationSettingsButton: String
    val reminderTimeLabel: String
    val activeDaysLabel: String
    val reminderDaysCount: String

    // Settings - Workouts & Logging
    val warmupsOptionTitle: String
    val warmupsOptionSubtitle: String
    val dropSetsOptionTitle: String
    val dropSetsOptionSubtitle: String
    val rpeOptionTitle: String
    val rpeOptionSubtitle: String
    val autoRestTimerTitle: String
    val autoRestTimerSubtitle: String
    val defaultRestTimeLabel: String
    val soundVibrationTitle: String
    val soundVibrationSubtitle: String
    val confirmFinishTitle: String
    val confirmFinishSubtitle: String
    val staleWorkoutHoursLabel: String
    val staleWorkoutHoursSubtitle: String

    // Settings - Units
    val weightUnitTitle: String
    val distanceUnitTitle: String
    val sizeUnitTitle: String
    val firstDayOfWeekTitle: String
    val dateFormatTitle: String
    val dateFormatAutoLabel: String
    val dateFormatDmyLabel: String
    val dateFormatMdyLabel: String
    val dateFormatYmdLabel: String

    // Settings - Language & Theme
    val selectLanguageTitle: String
    val systemDefaultLanguage: String
    val indonesianLanguage: String
    val englishLanguage: String
    val appearanceThemeTitle: String
    val themeSystem: String
    val themeDark: String
    val themeLight: String
    val dynamicColorTitle: String
    val dynamicColorSubtitle: String
    val dynamicColorUnavailableSubtitle: String
    val highContrastTitle: String
    val highContrastSubtitle: String
    val reduceMotionTitle: String
    val reduceMotionSubtitle: String

    // Settings - Export & Import
    val jsonBackupHeader: String
    val exportJsonBackupTitle: String
    val exportJsonBackupSubtitle: String
    val restoreBackupTitle: String
    val restoreBackupSubtitle: String
    val restoreSafetySnapshotTitle: String
    val restoreSafetySnapshotSubtitle: String
    val csvExportHeader: String
    val exportCsvTitle: String
    val exportCsvSubtitle: String
    val storageStatusHeader: String
    val storageUsedTitle: String
    fun storageUsedSubtitle(workouts: Int, sets: Int): String
    val lastBackupTitle: String
    val clearHistoryTitle: String
    val clearHistorySubtitle: String
    val deleteAllDataTitle: String
    val deleteAllDataSubtitle: String
    val restoreModeDialogTitle: String
    val restoreModeDialogMessage: String
    val mergeOptionButton: String
    val replaceOptionButton: String
    val clearHistoryConfirmTitle: String
    val clearHistoryConfirmMessage: String
    val deleteAllDataConfirmTitle: String
    val deleteAllDataConfirmMessage: String

    // Settings - About
    val aboutTitle: String
    val mediaAttributionHeader: String
    val openSourceLicensesHeader: String
    val exerciseMediaAttributionTitle: String
    val exerciseMediaAttributionBody: String

    // Backup & Restore Messages
    fun backupInvalidJson(error: String): String
    fun backupNewerVersion(version: Int): String
    fun backupReplaceSuccess(exercises: Int, routines: Int, prs: Int, workouts: Int): String
    fun backupMergeSuccess(exercises: Int, routines: Int, prs: Int, workouts: Int): String
    val backupNoDataToExport: String
    val snapshotRestoredSuccess: String
    val noSnapshotAvailable: String
    val snapshotSavedSuccess: String

    // Notifications (Android OS)
    val notifChannelName: String
    val notifChannelDescription: String
    val notifReminderTitle: String
    val notifReminderBody: String
    val notificationVariations: List<Pair<String, String>>

    // Empty states & Dialogs
    val noRoutinesMessage: String
    val createFirstRoutineHint: String
    val noMeasuresRecorded: String
    val editWeightTitle: String
    val editRepsTitle: String
    val enterValidWeightHint: String
    fun enterValidHeightHint(isInches: Boolean): String
    val enterValidRepsHint: String

    // Enums - Muscle Groups
    val muscleChest: String
    val muscleBack: String
    val muscleLegs: String
    val muscleShoulders: String
    val muscleArms: String
    val muscleCore: String
    val muscleCardio: String
    val muscleNeck: String
    val muscleFullBody: String

    // Enums - Equipment
    val equipBarbell: String
    val equipDumbbell: String
    val equipCable: String
    val equipBodyweight: String
    val equipMachine: String
    val equipSmithMachine: String
    val equipBand: String
    val equipKettlebell: String
    val equipOther: String

    // Enums - Movement Types
    val movementCompound: String
    val movementIsolation: String

    // Enums - Experience Levels
    val levelBeginner: String
    val levelIntermediate: String
    val levelAdvanced: String

    // Sub-Muscles mapping (19 items from dataset)
    fun subMuscleLabel(code: String): String

    // Equipment Details mapping (28 items from dataset)
    fun equipmentDetailLabel(code: String): String

    // Secondary Muscle Details mapping (40 items from dataset)
    fun secondaryMuscleDetailLabel(code: String): String

    // Enums - Set Types
    val setTypeWarmup: String
    val setTypeNormal: String
    val setTypeDrop: String
    val setTypeFailure: String

    // Settings - Additional Strings
    val generalSectionTitle: String
    val monthlyReportTitle: String
    val monthlyReportSubtitle: String
    val selectCustomReminderTimeTitle: String
    val keepAwakeTitle: String
    val keepAwakeSubtitle: String
    val plateCalculatorTitle: String
    val plateCalculatorSubtitle: String
    val smartSupersetTitle: String
    val smartSupersetSubtitle: String
    val inlineTimerTitle: String
    val inlineTimerSubtitle: String
    val calculationsHeader: String
    val estimated1RmFormulaTitle: String
    val maxRepsFor1RmTitle: String
    val countWarmupInVolumeTitle: String
    val countWarmupInVolumeSubtitle: String
    val selectUnitsTitle: String
    val distanceUnitMiles: String
    val distanceUnitKm: String
    val sizeUnitIn: String
    val sizeUnitCm: String
    val selectThemeTitle: String
    val systemLanguageTitle: String
    val systemLanguageSubtitle: String
    val indonesianLanguageSubtitle: String
    val englishLanguageSubtitle: String
    val restoreDataDialogTitle: String
    val restoreDataDialogBody: String
    val replaceFullButton: String
    val mergeButton: String
    val deleteHistoryButton: String
    val deleteEverythingButton: String
    val clearHistoryDialogBody: String
    val deleteAllDataDialogBody: String
    val backupRestoreLocalHeader: String
    val exportBackupJsonTitle: String
    val exportBackupJsonSubtitle: String
    val includeProgressPhotosBackupTitle: String
    val includeProgressPhotosBackupSubtitle: String
    val restoreFromBackupTitle: String
    val restoreFromBackupSubtitle: String
    val restoreSafetySnapshotSub: String
    val exportWorkoutsCsvTitle: String
    val exportWorkoutsCsvSubtitle: String
    val clearWorkoutHistoryTitle: String
    val clearWorkoutHistorySubtitle: String
    val deleteAllDataActionTitle: String
    val deleteAllDataActionSubtitle: String

    // File Picker & Backup Extra
    val backupFileSavedSuccess: String
    val csvFileSavedSuccess: String
    fun failedToWriteBackupFile(error: String): String
    val backupFileSavingCancelled: String
    fun failedToOpenFilePicker(error: String): String
    val importCancelledOrNoFile: String
    val databaseRepoUnavailable: String
    val failedToRestoreBackup: String
    val failedToMergeBackup: String
    val workoutHistoryClearedSuccess: String
    val allDataDeletedSuccess: String

    // Diagnostic Logging & Set Management
    val diagnosticLogHeader: String
    val localLoggingTitle: String
    val localLoggingSubtitle: String
    val exportDiagnosticLogTitle: String
    val exportDiagnosticLogSubtitle: String
    val clearDiagnosticLogTitle: String
    val clearDiagnosticLogSubtitle: String
    val diagnosticLogCleared: String
    val noDiagnosticLogsYet: String
    val removeLastSetAction: String

    // Advanced Features: Plate Calc, Warm-up, Progression, Recovery, Superset, Onboarding, Backup
    val barWeight: String
    val totalWeight: String
    val loadEachSide: String
    val warmupSetsTitle: String
    val addWarmupSetsAction: String
    val warmupSetGenerated: String
    val progressionReady: String
    val progressionRepTarget: String
    val progressionConsolidate: String
    val progressionDeload: String
    val applyProgressionAction: String
    val applyRepTargetAction: String
    val estimatedOneRmLabel: String
    val muscleRecoveryTitle: String
    val recoveryFresh: String
    val recoveryRecovering: String
    val recoveryFatigued: String
    val recoveryDisclaimer: String
    val supersetLabel: String
    val onboardingSkip: String
    val onboardingStepLanguage: String
    val onboardingLanguageDescription: String
    val languageOptionIndonesian: String
    val languageOptionEnglish: String
    val onboardingStepGoal: String
    val onboardingStepDays: String
    val onboardingStepExp: String
    val onboardingFinish: String

    // E1 & E2 Backup & Encryption
    val autoBackupHeader: String
    val autoBackupToFolderTitle: String
    val autoBackupToFolderSubtitle: String
    val backupNowChooseLocation: String
    val backupNowChooseLocationSubtitle: String
    val restoreBackupChooseLocation: String
    val restoreBackupChooseLocationSubtitle: String
    val autoBackupFrequencyLabel: String
    val backupFrequencyDaily: String
    val backupFrequencyWeekly: String
    val backupFrequencyMonthly: String
    val autoBackupKeepLastLabel: String
    val autoBackupFolderLabel: String
    val autoBackupSelectFolder: String
    val autoBackupNoFolderSelected: String
    fun autoBackupStatusOk(timestamp: String): String
    fun autoBackupStatusFailed(error: String): String
    val autoBackupNeedsAttention: String
    val autoBackupChannelName: String
    val autoBackupChannelDescription: String
    val autoBackupFailureNotificationTitle: String
    val autoBackupFailureNotificationBody: String
    val autoBackupRunNow: String
    val manualExportGoogleDriveNote: String
    val autoBackupFolderInaccessible: String
    val autoBackupFolderNotConfigured: String
    val encryptBackupsTitle: String
    val encryptBackupsSubtitle: String
    val setBackupPasswordTitle: String
    val changeBackupPasswordTitle: String
    val backupPasswordWarning: String
    val passwordFieldLabel: String
    val confirmPasswordFieldLabel: String
    val passwordMismatchError: String
    val enterPasswordPrompt: String
    val decryptionFailedError: String

    // E3 Language Cleanup Additions
    val dayNamesFull: List<String>
    val dayNamesShort: List<String>
    val onboardingGoalDescription: String
    val onboardingDaysDescription: String
    val onboardingPickTrainingDays: String
    val onboardingExpDescription: String
    val onboardingHypertrophyDesc: String
    val onboardingStrengthDesc: String
    val onboardingEnduranceDesc: String
    val onboardingFatLossDesc: String
    val onboardingGeneralDesc: String
    val popularBadge: String
    val onboardingExpBeginnerDesc: String
    val onboardingExpIntermediateDesc: String
    val onboardingExpAdvancedDesc: String
    fun onboardingNextStep(step: Int): String
    val routinePushDayTitle: String
    val routinePullDayTitle: String
    val routineLegDayTitle: String
    val routineFullBodyTitle: String
    val routineUpperLowerTitle: String

    val scheduleFrequencyDescription: String
    val scheduleQuickPatterns: String
    fun schedulePickDaysHeader(count: Int): String
    val scheduleSummaryHeader: String
    fun scheduleDaysPerWeekSummary(count: Int): String

    val setTypeWarmupBadge: String
    val setTypeDropBadge: String
    val setTypeFailureBadge: String
    fun setTypeNormalBadge(setNumber: Int): String
    val setTypeWarmupMenuLabel: String
    val setTypeDropMenuLabel: String
    val setTypeFailureMenuLabel: String
    fun setTypeNormalMenuLabel(setNumber: Int): String

    val bareBarbellLabel: String
    fun supersetBadge(id: String): String
    fun supersetShortBadge(id: String): String
    val addSupersetButton: String
    val supersetGroupAction: String
    val supersetUngroupAction: String
    val dragToReorder: String
    fun exerciseCountLabel(count: Int): String
    val progressiveLabel: String
    fun secondsRestLabel(seconds: Int): String
    val customRestLabel: String

    val restTimerNotificationTitle: String
    val restTimerNotificationText: String
    val restTimerChannelName: String
    val restTimerChannelDescription: String
    val restTimerRestingSubtitle: String
    val restTimerActionAdd30: String
    val restTimerActionSkip: String

    val recoveryWindow72h: String
    val recoveryDialogSubtitle: String
    fun recoveryStatusFormat(status: String, pct: Int): String
    fun recoveryTrainedAgo(hours: Int, sets: Int): String
    val recoveryNotTrainedIn72h: String

    val editProfileContentDesc: String
    val settingsContentDesc: String
    val targetLabel: String
    val hoursLabel: String
    val minutesLabel: String
    fun diagnosticLogEntriesCount(count: Int): String
    fun prCountLabel(count: Int): String
    val prBadge: String

    val muscleFocusPush: String
    val muscleFocusPull: String
    val muscleFocusCompound: String
    val muscleFocusConditioning: String

    val progressionHypertrophy: String
    val guidelineHypertrophy: String
    val progressionStrength: String
    val guidelineStrength: String
    val progressionEndurance: String
    val guidelineEndurance: String
    val progressionFatLoss: String
    val guidelineFatLoss: String
    val progressionGeneral: String
    val guidelineGeneral: String

    val customRestTimerTitle: String
    val setTimerButton: String
    val editPreviousTitle: String
    val previousWeightLabel: String
    val previousRepsLabel: String
    val selectRpeTitle: String
    val selectRirTitle: String
    val rpeScaleHint: String
    val rirScaleHint: String
    fun rirRangeBadge(range: String): String
    val clearValueButton: String
    val customRestTimerMinutes: String
    val customRestTimerSeconds: String
    val deleteSetAction: String
    val restTimerAllSetsTab: String
    val restTimerPerSetTab: String
    fun setRestTimerMenuLabel(setNum: Int): String
    fun setRestTimerTitleWithNumber(setNum: Int): String
    val applyToAllSetsPrompt: String
    fun setRepsTimerLabel(setNum: Int, reps: Int): String
    fun timerBadgeSeconds(sec: Int): String

    val backupErrorFolderNotConfigured: String
    val backupErrorFolderInaccessible: String
    val backupErrorWriteFailed: String
    val backupErrorWrongPasswordOrCorrupted: String
    val backupErrorUnsupportedFormat: String
    val backupErrorInvalidFile: String
    val backupErrorPermissionLost: String
    val backupErrorUnknown: String
    val backupFolderConfiguredSuccess: String

    // Sound & Notification Identity
    val soundProfileTitle: String
    val soundProfileSubtitle: String
    val soundProfileKuma: String
    val soundProfileSilentVibrate: String
    val soundProfileSilent: String

    val soundVolumeTitle: String
    val soundVolumeSubtitle: String
    val soundVolumeLow: String
    val soundVolumeMedium: String
    val soundVolumeNormal: String

    val countdownTicksTitle: String
    val countdownTicksSubtitle: String

    val ongoingWorkoutNotifTitle: String
    val ongoingWorkoutNotifSubtitle: String

    val inAppSoundAlertsTitle: String
    val inAppSoundAlertsSubtitle: String

    val previewSoundsTitle: String
    val previewSoundsSubtitle: String
    val soundPreviewRestEnd: String
    val soundPreviewTick: String
    val soundPreviewSetDone: String
    val soundPreviewPr: String
    val soundPreviewWorkoutDone: String
    val soundPreviewReminder: String
    val soundPreviewError: String

    val restTimerSoundSourceTitle: String
    val restTimerSoundBuiltin: String
    val restTimerSoundSystemDefault: String
    val restTimerSoundCustom: String
    val uploadCustomSound: String
    val replaceCustomSound: String
    val removeCustomSound: String
    val customSoundPlaying: String
    val customSoundReady: String
    val customSoundNoFileSelected: String
    val customSoundSupportedFormats: String
    val customSoundInvalidFormat: String
    val customSoundSuccess: String

    val restTimerActionAdd15: String

    val channelRestTimerAlertName: String
    val channelRestTimerAlertDesc: String
    val channelWorkoutReminderName: String
    val channelWorkoutReminderDesc: String
    val channelBackupErrorName: String
    val channelBackupErrorDesc: String
    val channelRestTimerOngoingName: String
    val channelRestTimerOngoingDesc: String

    // Workout Calendar Strings
    val monthNamesFull: List<String>
    val workoutCalendarTitle: String
    val prevMonth: String
    val nextMonth: String
    val todayLabel: String
    val completedStatus: String
    val scheduledStatus: String
    val restDayStatus: String
    val monthlyOverviewTitle: String
    val workoutDaysLabel: String
    val totalDurationLabel: String
    val noActivityOnDate: String
    fun sessionsCount(count: Int): String
    val addScheduleWorkout: String
    val rescheduleWorkout: String
    val cancelSchedule: String
    val restoreSchedule: String
    val deleteSchedule: String
    val selectRoutineToSchedule: String
    val scheduleNotesPlaceholder: String
    val scheduleDateLabel: String
    val noRoutinesAvailable: String
    val startScheduledWorkout: String
    val cancelledStatus: String
    val scheduleRoutineTitle: String

    // Mesocycle & Deload Program Management
    val mesocycleTitle: String
    val mesocycleActiveBlock: String
    fun mesocycleWeekFormat(current: Int, total: Int): String
    val phaseIntroductory: String
    val phaseAccumulation: String
    val phasePeakOverload: String
    val phaseDeload: String
    val advanceWeekAction: String
    val startNewMesocycleAction: String
    val toggleDeloadAction: String
    val deloadActiveBanner: String
    val completeMesocycleAction: String
    val noActiveMesocycle: String
    val newMesocycleDialogTitle: String
    val mesocycleNameLabel: String
    val mesocycleTotalWeeksLabel: String
    val mesocycleDeloadWeekLabel: String
    fun mesocycleDeloadScheduleHint(week: Int): String

    // Muscle Volume Intelligence (P2)
    val muscleVolumeIntelligenceTitle: String
    val volumeLandmarkMevDescription: String
    val volumeLandmarkMavDescription: String
    val volumeLandmarkMrvDescription: String
    val volumeStatusRecovering: String
    val volumeStatusMaintenance: String
    val volumeStatusOptimal: String
    val volumeStatusOverreaching: String
    val volumeStatusOvertrained: String
    val bodyViewFront: String
    val bodyViewBack: String
    val weeklySetsCountLabel: String
    val directVsIndirectSetsLabel: String
    val targetVolumeLandmarkLabel: String
    val topExercisesContributingLabel: String
    val tapMuscleToInspectLabel: String
    fun volumeRecommendationHint(statusCode: String, setsNeeded: Int): String
    fun landmarkValuesFormat(mev: Int, mavMin: Int, mavMax: Int, mrv: Int): String

    // Smart Exercise Alternatives (P2)
    val smartAlternativesTitle: String
    val smartAlternativesSubtitle: String
    val matchReasonSamePattern: String
    val matchReasonSameMuscle: String
    val matchReasonSecondary: String
    val allEquipmentLabel: String
    val swapExerciseButton: String

    // Daily Readiness Check (P2)
    val dailyReadinessTitle: String
    val dailyReadinessCardSubtitle: String
    val checkInTodayAction: String
    val todayReadinessScore: String
    val readinessScoreFullIntensity: String
    val readinessScoreModerate: String
    val readinessScoreLightRecovery: String
    val sleepQualityLabel: String
    val muscleSorenessLabel: String
    val energyLevelLabel: String
    val stressLevelLabel: String
    val readinessNotesLabel: String
    val readinessNotesPlaceholder: String
    val autoRegulatePromptTitle: String
    val autoRegulatePromptMessage: String
    val readinessLevelLow: String
    val readinessLevelModerate: String
    val readinessLevelHigh: String
    val readinessSleepPoor: String
    val readinessSleepGreat: String
    val readinessSorenessSore: String
    val readinessSorenessFresh: String
    val readinessStressHigh: String
    val readinessStressCalm: String

    // Ecosystem & Companion (P3)
    val healthSettingsTitle: String
    val healthSettingsSubtitle: String
    val healthConnectLabel: String
    val appleHealthLabel: String
    val healthSyncEnabled: String
    val healthSyncWorkouts: String
    val healthSyncWorkoutsDesc: String
    val healthSyncCaloriesDesc: String
    val healthConnectedStatus: String
    val healthPermissionRequiredStatus: String
    val healthUnavailableStatus: String
    val requestHealthPermissionButton: String

    val smartwatchSettingsTitle: String
    val smartwatchSettingsSubtitle: String
    val smartwatchCompanionEnabled: String
    val smartwatchLiveTimerSync: String
    val smartwatchLiveTimerSyncDesc: String
    val smartwatchHaptics: String
    val smartwatchHapticsDesc: String
    val smartwatchConnectedStatus: String
    val smartwatchDisconnectedStatus: String
    val smartwatchConnectAction: String
    val smartwatchDisconnectAction: String

    val bleHeartRateTitle: String
    val bleHeartRateSubtitle: String
    val bleScanAction: String
    val bleScanningStatus: String
    val bleDisconnectAction: String
    val bleNoDevicesFound: String
    val bleConnectedDeviceFormat: (String, Int) -> String
    val bleBroadcastTip: String
    val bleStopScanAction: String
    val bleReadyToPair: String
    val bleLiveHeartRate: String
    val bleBroadcastingStatus: String
    val bleBpmUnit: String
    val smartwatchConnectingStatus: String
    val bluetoothTurnOnPrompt: String
    val bluetoothPermissionRequired: String
    val wearOsNoticeText: String
    val smartbandBridgeTitle: String
    val smartbandBridgeActiveStatus: String
    val smartbandBridgeGuide: String
    val smartwatchTestAlertAction: String
    val smartwatchTestAlertSent: String
    val smartwatchTestAlertTitle: String
    val smartwatchTestAlertBody: String
    fun smartbandRestMirrorTitle(exerciseName: String?, timeStr: String): String
    val smartbandRestMirrorBody: String

    // Compact Timeframe, Mesocycle & Media Accessibility Labels
    val hourAbbrev: String
    val defaultMesocycleName: String
    fun mesocycleWeekShort(week: Int): String
    fun timeframeMonthShort(months: Int): String
    fun timeframeYearShort(years: Int): String
    val pauseAnimationDesc: String
    val playAnimationDesc: String

    // Kuma AI Assistant & Gemini BYOK
    val aiTitle: String
    val aiOpenChatTooltip: String
    val aiNewChatAction: String
    val aiSettingsTitle: String
    val aiSettingsSubtitle: String
    val aiApiKeyLabel: String
    val aiApiKeyPlaceholder: String
    val aiApiKeyHelper: String
    val aiApiKeyConfiguredBadge: String
    val aiApiKeyMissingBadge: String
    val aiSaveApiKeyAction: String
    val aiClearApiKeyAction: String
    val aiTestConnectionAction: String
    val aiTestingConnectionStatus: String
    val aiConnectionSuccessStatus: String
    fun aiConnectionSuccessSwitched(modelId: String): String
    val aiGetApiKeyAction: String
    val aiGetApiKeySubtitle: String
    val aiModelLabel: String
    val aiModelGroupRecommended: String
    val aiModelGroupRecommendedDesc: String
    val aiModelGroupFree: String
    val aiModelGroupFreeDesc: String
    val aiModelGroupPaid: String
    val aiModelGroupPaidDesc: String
    fun aiModelCountBadge(count: Int): String
    fun aiActiveModelSummary(modelId: String): String
    val aiPreferencesLabel: String
    val aiPreferencesPlaceholder: String
    val aiPreferencesHelper: String
    val aiSetupNeededTitle: String
    val aiSetupNeededDesc: String
    val aiOpenSettingsAction: String
    fun aiEmptyGreeting(index: Int, name: String): String
    val aiComposerPlaceholder: String
    val aiSendDesc: String
    val aiStopDesc: String
    val aiAttachMediaDesc: String
    val aiCameraDesc: String
    val aiGalleryDesc: String
    val aiRemoveAttachmentDesc: String
    val aiQuickChipRoutine: String
    val aiQuickChipProgress: String
    val aiQuickChipSwap: String
    val aiQuickChipMeal: String
    val aiRunningInBackground: String
    val aiThinkingStatus: String
    fun aiStepsCompletedLabel(count: Int): String
    val aiReviewProposalBadge: String
    val aiAppliedBadge: String
    val aiCancelledBadge: String
    val aiFailedBadge: String
    val aiProposalApproveAction: String
    val aiProposalCancelAction: String
    val aiNutritionBadge: String
    val aiNutritionCaloriesLabel: String
    val aiNutritionProteinLabel: String
    val aiNutritionCarbsLabel: String
    val aiNutritionFatLabel: String
    val aiErrorInvalidKey: String
    val aiErrorQuotaExceeded: String
    val aiErrorModelUnavailable: String
    val aiErrorLocationUnsupported: String
    val aiErrorBadRequest: String
    val aiErrorOffline: String
    val aiErrorTimeout: String
    val aiErrorServerBusy: String
    val aiErrorNetwork: String
    val aiErrorEmptyResponse: String
    val aiErrorCancelled: String
    fun aiHttpStatusCodeLabel(statusCode: Int): String
    val aiHomeCardSubtitle: String
    val aiHomeCardAction: String
    val aiWebSourcesPrefix: String
    val aiSectionConnection: String
    val aiSectionModel: String
    val aiSectionNotes: String
    val aiApiKeyStatusLabel: String
    val aiStepReadingRoutines: String
    val aiStepReadingSchedule: String
    val aiStepReadingProgress: String
    val aiStepReadingExercises: String
    val aiStepStagingDraft: String
    val aiStepPreparingNutrition: String
    val aiStepCallingGemini: String
    val aiStepSearchingHistory: String
    val aiCommitSuccessPrefix: String
    val aiHistoryTitle: String
    val aiHistoryOpenDesc: String
    val aiHistoryEmpty: String
    val aiTempChatToggleDesc: String
    val aiTempChatBadge: String
    val aiTempChatDesc: String
    val aiDeleteThreadDesc: String
    val aiDeleteThreadTitle: String
    fun aiDeleteThreadMessage(title: String): String
    fun aiSelectedImagesCount(count: Int, max: Int): String
    fun aiPhotoPageIndicator(current: Int, total: Int): String
    val aiMaxPhotosHint: String
    val deleteScheduleConfirmTitle: String
    val deleteScheduleConfirmMessage: String
    val aiClearKeyConfirmTitle: String
    val aiClearKeyConfirmMessage: String
    val removeCustomSoundConfirmTitle: String
    val removeCustomSoundConfirmMessage: String
    val clearDiagnosticLogConfirmTitle: String
    val clearDiagnosticLogConfirmMessage: String
    val removeExerciseConfirmTitle: String
    fun removeExerciseConfirmMessage(name: String): String
    val removeLastSetConfirmTitle: String
    val removeLastSetConfirmMessage: String
    val removeRoutineExerciseConfirmTitle: String
    fun removeRoutineExerciseConfirmMessage(name: String): String
    val deleteRoutineSetConfirmTitle: String
    fun deleteRoutineSetConfirmMessage(setNumber: Int): String
    val aiClearChatConfirmTitle: String
    val aiClearChatConfirmMessage: String
    val aiClearChatConfirmAction: String
    val aiDisclaimerText: String
    val aiCopyMessageDesc: String
    val aiCopiedFeedback: String
    val aiEditMessageDesc: String
    val aiEditSaveAction: String
    val aiRegenerateDesc: String
    val aiPreviewInspectHint: String
    val aiPreviewModalTitle: String
    val aiPreviewBeforeLabel: String
    val aiPreviewAfterLabel: String
    val aiPreviewChangesSection: String
    val aiPreviewCompleteListSection: String
    val aiPreviewDiffAdded: String
    val aiPreviewDiffModified: String
    val aiPreviewDiffReplaced: String
    val aiPreviewDiffRemoved: String
    fun aiPreviewSetsRepsFormat(sets: Int, reps: Int): String
    fun aiPreviewRestSeconds(seconds: Int): String
    fun aiPreviewDurationMinutes(minutes: Int): String
    fun aiPreviewSetLine(setNumber: Int, reps: Int, weightText: String?): String
    val aiPreviewFieldRoutineName: String
    val aiPreviewFieldSplit: String
    val aiPreviewFieldDuration: String
    val aiPreviewFieldScheduleDays: String
    val aiPreviewFieldBodyweight: String
    val aiPreviewFieldGoal: String
    val aiPreviewFieldScheduleDate: String
    val aiPreviewFieldEventStatus: String
    val aiPreviewFieldWeeks: String
    val aiPreviewFieldDeloadWeek: String
    val aiPreviewFieldExercise: String
    val aiPreviewFieldCategory: String
    val aiPreviewFieldEquipment: String
    val aiPreviewFieldNotes: String
    val aiPreviewNoChangesDetail: String
    val aiStatusRestDay: String
    val aiStatusScheduled: String
    val aiCommitErrorGeneric: String
    val aiCommitErrorRoutineMissing: String
    val aiCommitErrorNoActiveWorkout: String
    val aiCommitErrorNoValidExercises: String
    val duplicateBackupDialogTitle: String
    fun duplicateBackupDialogBody(backupInfo: String): String

    // Personal Records Grouping
    fun prRecordsCountBadge(count: Int): String
    fun prBestOneRmSummary(oneRmText: String): String
    fun prWeightGroupHeader(weightText: String, count: Int): String
    fun prRepAchievementBadge(reps: Int): String
    val prExpandDetailsDesc: String
    val prCollapseDetailsDesc: String

    // Home Recent Workouts 1-Month Filter
    val recentWorkoutsMonthWindowTag: String
    val noRecentWorkoutsLastMonth: String

    // Profile Monthly Workout History
    val workoutHistoryFullTitle: String
    fun monthlyWorkoutCountSummary(sessions: Int, totalDurationMinutes: Int, volumeText: String): String
    val historyMonthCollapsedHint: String
    val expandMonthActionDesc: String
    val collapseMonthActionDesc: String

    // Health Connect Weight & Height Sync
    val healthSyncBodyMetricsTitle: String
    val healthSyncBodyMetricsDesc: String
    val healthSyncBodyMetricsNowButton: String
    val healthSyncFromHealthConnectAction: String
    val healthSyncDisabledHint: String
    val healthBodyPermissionsPartialTitle: String
    val healthPermWorkoutsLabel: String
    val healthPermWeightLabel: String
    val healthPermHeightLabel: String
    val healthPermGrantedBadge: String
    val healthPermMissingBadge: String
    val healthSyncNoNewBodyRecords: String
    val healthSyncAlreadyUpToDate: String
    fun healthSyncAutoFilledSummary(weightText: String?, heightText: String?): String
    val healthSyncConflictTitle: String
    val healthSyncConflictSubtitle: String
    val healthConflictKeepKumaAction: String
    val healthConflictUseHealthAction: String
    val healthConflictApplyAllHealth: String
    val healthConflictKeepAllKuma: String
    val healthSyncLimitationNote: String
    fun healthConflictWeightLine(currentText: String, hcText: String, dateText: String): String
    fun healthConflictHeightLine(currentText: String, hcText: String, dateText: String): String

    // Workout Plan Sharing & Import
    val sharePlanAction: String
    val sharePlanDesc: String
    val importPlanAction: String
    val sharePlanModalTitle: String
    val copyShareCodeAction: String
    val copyShareMessageAction: String
    val shareViaAppAction: String
    val exportPlanFileAction: String
    val planCodeCopiedToast: String
    val planSummaryCopiedToast: String
    val importPlanModalTitle: String
    val importPlanPasteHint: String
    val importPlanFromFileAction: String
    val importPlanInvalidPayload: String
    val importPreviewHeaderTitle: String
    fun importPreviewMetaSummary(routinesCount: Int, exercisesCount: Int, daysPerWeek: Int): String
    val importSavePersonalCopyButton: String
    val importPlanSuccessToast: String
    val sharedPlanCopyNote: String
    fun sharedByCreatorBadge(creator: String): String
    fun setsRepsPreviewChip(sets: Int, reps: Int): String
    val kumasSharedBrandingTag: String

    // Progress Photos
    val progressPhotosTitle: String
    fun progressPhotosDashboardSubtitle(count: Int): String
    val progressPhotosPrivacyBanner: String
    val takePhotoAction: String
    val chooseFromGalleryAction: String
    val comparePhotosTab: String
    val timelinePhotosTab: String
    val progressPhotosEmptyTitle: String
    val progressPhotosEmptyBody: String
    val addProgressPhotoDetailsTitle: String
    val progressPhotoDateOffsetLabel: String
    val progressPhotoDateTodayOption: String
    val progressPhotoDatePickDaysAgoHint: String
    val progressPhotoNotesHint: String
    val progressPhotoSaveAction: String
    val progressPhotoDeleteTitle: String
    val progressPhotoDeleteMessage: String
    val progressPhotoShareAction: String
    val progressPhotoBeforeLabel: String
    val progressPhotoAfterLabel: String
    val progressPhotoChangePhotoLabel: String
    val progressPhotoWeightLabel: String
    val progressPhotoFillFrameLabel: String
    val progressPhotoFullFrameLabel: String
    val progressPhotoAdjustFrameLabel: String
    val progressPhotoResetFrameLabel: String
    val progressPhotoSelectOlderLabel: String
    val progressPhotoSelectNewerLabel: String
    val progressPhotoNeedTwoCompare: String
    val cameraPermissionDeniedTitle: String
    val cameraPermissionDeniedMessage: String
    val openSettingsAction: String
    val waistMeasurementLabel: String
    val chestMeasurementLabel: String
    val armsMeasurementLabel: String
    fun daysElapsedLabel(days: Int): String
    val weightDeltaLabel: String
    val privateOnlyBadge: String

    // Workout & Program Image Sharing
    val shareWorkoutCardAction: String
    val shareWorkoutCardTitle: String
    val shareProgramImageAction: String
    val shareProgramImageTitle: String
    val shareAsImageSubtitle: String
    val sharePhotoSourceSection: String
    val shareNoPhotoOption: String
    val sharePanZoomHint: String
    val shareResetPhotoPosition: String
    val shareAspectRatioSection: String
    val shareAspectSquare: String
    val shareAspectPortrait: String
    val shareAspectStory: String
    val shareAspectTallList: String
    val shareTemplateStyleSection: String
    val shareTemplateHevyClassic: String
    val shareTemplateBoldCenter: String
    val shareTemplateMinimalCorner: String
    val shareTemplateDarkKuma: String
    val shareTemplateCleanLight: String
    val shareBackgroundSection: String
    val shareBackgroundSolid: String
    val shareBackgroundGradient: String
    val shareAccentColorSection: String
    val shareStatsSectionTitle: String
    fun shareStatsSelectedCount(selected: Int, max: Int): String
    val shareStatDurationLabel: String
    val shareStatVolumeLabel: String
    val shareStatSetsLabel: String
    val shareStatExercisesLabel: String
    val shareStatPrCountLabel: String
    val shareStatAvgRestLabel: String
    val shareStatCaloriesLabel: String
    val shareStatSessionRpeLabel: String
    val shareStatWorkoutTypeLabel: String
    val shareStatDateLabel: String
    val shareStatMusclesLabel: String
    val shareStatWeeklyStreakLabel: String
    val shareStatTopSetLabel: String
    val shareStatPrHighlightsLabel: String
    fun shareStreakWeeksValue(weeks: Int): String
    val shareExportToAppsButton: String
    val shareSaveToGalleryButton: String
    val shareDownloadBlankTemplateButton: String
    val shareDownloadPngButton: String
    val shareSavedToGalleryToast: String
    val shareFailedToast: String
    val shareUnsupportedOsToast: String
    val shareTemplateSavedToast: String
    val shareScopeSection: String
    val shareScopeWholeProgram: String
    val shareScopeSingleRoutine: String
    val shareScopeCustomSelection: String
    val shareSelectRoutineLabel: String
    val shareSelectExercisesHint: String
    val shareSelectedExercisesEmpty: String
    val shareShowWeightRpeToggle: String
    val shareShowMuscleEquipmentToggle: String
    val shareTallBudgetWarning: String
    fun shareRoutineSetsRepsLine(sets: Int, reps: Int): String
    fun shareExerciseCountSummary(count: Int): String
    val sharePreviewTitle: String
    val shareStudioCardTitle: String
    val shareStudioCardSubtitle: String
    val shareTabData: String
    val shareTabBackground: String
    val shareTabStyle: String
    val shareDragLayoutHint: String
    val shareResetLayoutAction: String
    val shareBrandWatermarkToggle: String
    fun shareMaxStatsReachedNotice(max: Int): String
    val shareSelectSessionLabel: String
    val scanBarcodeAction: String
    val scanBarcodeTitle: String
    val scanBarcodeHint: String
    val scanFromGalleryAction: String
    val scanBarcodeInvalidError: String
    val generateBarcodeAction: String
    val shareBarcodeProgramTitle: String
    val shareBarcodeProgramDesc: String
    val saveBarcodePngAction: String
    val barcodeSavedToast: String
    val aiStepLoadingVisuals: String
    val aiStepGeneratingImage: String
    val aiStepReadingProgressPhotos: String
    val aiOpenLinkDesc: String
    val qrPayloadTooLargeError: String
    val shareItemSizeLabel: String
    val shareItemTitleLabel: String
    val shareItemWatermarkLabel: String
    val shareItemTapHint: String
    val aiStepSearchingWeb: String
    val aiStepReadingWebPage: String
    val aiStepRememberingMemory: String
    val aiStepPlanningTask: String
    val aiStepVerifyingExecution: String
    val aiStepStartingWorkout: String
    val aiSectionAutonomy: String
    val aiAutonomyAutoSafeTitle: String
    val aiAutonomyAutoSafeDesc: String
    val aiAutonomyAskTitle: String
    val aiAutonomyAskDesc: String
    val aiProactiveToggleTitle: String
    val aiProactiveToggleDesc: String
    val aiAutoExecutedBadge: String
    val aiTaskStatusCompleted: String
    val aiTaskStatusFailed: String
    val aiTaskStatusWaiting: String
    val aiTaskStatusRunning: String
    fun aiTaskExecutionHeader(completed: Int, total: Int): String
    val aiProactiveHeader: String
    fun aiProactiveScheduledTodayTitle(routineTitle: String): String
    val aiProactiveScheduledTodaySubtitle: String
    fun aiProactiveScheduledTodayPrompt(routineTitle: String): String
    fun aiProactiveDeloadTitle(name: String, week: Int): String
    val aiProactiveDeloadSubtitle: String
    val aiProactiveDeloadPrompt: String
    val aiProactiveReadinessTitle: String
    val aiProactiveReadinessSubtitle: String
    val aiProactiveReadinessPrompt: String
    fun aiProactiveContinueThreadTitle(title: String): String
    val aiProactiveContinueThreadSubtitle: String
    fun aiProactiveContinueThreadPrompt(title: String): String
    val aiActionUpdateProgram: String
    val aiActionRescheduleWorkout: String
    val aiActionAdvanceMesocycle: String
    val aiActionToggleDeload: String
    val aiActionStartWorkout: String
    val aiClearMemoriesAction: String
    val shareResetItemAction: String
    val shareAlignTopAction: String
    val shareAlignCenterAction: String
    val shareAlignBottomAction: String
    val shareDismissNotice: String
    val shareItemNudgeLabel: String
    fun shareCustomStyleDefaultName(slotNumber: Int): String
    val shareSaveCustomStyleTitle: String
    val shareManageCustomStyleTitle: String
    val shareCustomStyleNameLabel: String
    val shareUpdateCustomStyleAction: String
    val shareDeleteCustomStyleAction: String
    val shareSolidColorSection: String
    val shareOpacityLabel: String
    val shareHexColorLabel: String

    // Lock-screen / full-screen expired Rest Timer screen
    val timerExpiredChip: String
    val timerDismissedChip: String
    val timerRunningChip: String
    val timerDoneSubtitle: String
    val timerAddedOneMinuteSubtitle: String
    fun timerPresetDurationLabel(formattedDuration: String): String
    val timerDismissAction: String
    val timerAddOneMinuteAction: String
    fun timerOvertimeA11yLabel(secondsOver: Long): String
    fun timerRemainingA11yLabel(secondsRemaining: Long): String
    val timerFullScreenPermissionTitle: String
    val timerFullScreenPermissionBody: String
    val timerOpenExactAlarmSettingsTitle: String
    val timerOpenExactAlarmSettingsBody: String
    val timerOpenSpecialPermissionAction: String

    // Editorial Redesign Strings
    fun moreExercisesCount(count: Int): String
    fun homeSessionsTarget(completed: Int, target: Int): String
    val weeklyGoalShortLabel: String
    val overflowMenuDesc: String
    fun routineMetaSummary(count: Int, mins: Int, programTitle: String): String
    fun optimalCountSummary(totalSets: Int, optimalCount: Int): String
    val thisWeekShortLabel: String
    val bestSetLabel: String
    val unscheduledLabel: String
    val manageMesocycleAction: String
    fun repRecordSummary(reps: Int, tier: String, date: String): String

    // Floating Contextual Timer
    val floatingTimerTriggerLabel: String
    val floatingTimerStartAction: String
    val floatingTimerActivityRest: String
    val floatingTimerActivityPlank: String
    val floatingTimerActivityStretching: String
    val floatingTimerActivityHiit: String
    val floatingTimerActivityCardio: String
    val floatingTimerActivityCustom: String
    val floatingTimerCustomPlaceholder: String
    val decreaseTimerDurationDesc: String
    val increaseTimerDurationDesc: String

    // Android Home Screen Widget
    val widgetQuickStartAction: String
    val widgetResumeWorkoutAction: String
    val widgetOpenAppAction: String
    val widgetWeeklyProgressTitle: String
    val widgetTodayScheduleLabel: String
    val widgetRestDayLabel: String
    val widgetFreestyleLabel: String
    val widgetLatestPrLabel: String
    val widgetNoPrYetLabel: String
    val widgetActiveWorkoutBadge: String
    val widgetPausedWorkoutBadge: String
    val widgetRestTimerActive: String
    val widgetCurrentExerciseLabel: String
    val widgetNoExerciseYet: String
    val widgetElapsedLabel: String
    val widgetSessionsShortLabel: String
    val widgetSetsShortLabel: String
    val widgetResumeHintLabel: String
    val widgetAppearanceMenuTitle: String
    val widgetAppearanceMenuSubtitle: String
    val widgetGlassEffectHeader: String
    val widgetGlassFrostedTitle: String
    val widgetGlassFrostedSubtitle: String
    val widgetGlassClearTitle: String
    val widgetGlassClearSubtitle: String
    val widgetBehaviorInfoTitle: String
    val widgetBehaviorInfoBody: String
    fun widgetWeeklySessionsSummary(completed: Int, target: Int): String
    fun widgetCompletedSetsSummary(completed: Int, total: Int): String
    fun widgetRestRemainingCompact(formattedTime: String): String

    // Bodyweight PR & Isometric Duration Tracking
    val durationSecColumnHeader: String
    val editDurationSecTitle: String
    val enterValidDurationHint: String
    val startHoldCountdownAction: String
    val trackingModeLabel: String
    val trackingWeightRepsTitle: String
    val trackingWeightRepsDesc: String
    val trackingIsometricSecTitle: String
    val trackingIsometricDesc: String
    val maxRepsPrLabel: String
    val bestDurationPrLabel: String
    fun holdTimerSetLabel(setNumber: Int): String
    fun completeHoldNowAction(elapsedSec: Int): String
    fun targetHoldLabel(durationText: String): String
    val holdStartAction: String
    fun holdStopDoneAction(elapsedText: String): String
    val holdTargetReachedBadge: String
    fun durationRecordSummary(sec: Int, tier: String, date: String): String
    fun implementCountChip(count: Int, isKettlebell: Boolean): String
    fun implementCountChoiceDesc(count: Int, equipmentLabel: String): String
    fun totalLoadCaption(formattedTotalWeight: String): String

    // Personal Exercise Library & Custom Exercise Media
    val customExerciseMediaLabel: String
    val customExerciseMediaSub: String
    val uploadMediaAction: String
    val replaceMediaAction: String
    val removeMediaAction: String
    val animatedGifBadge: String
    val mediaErrorUnsupported: String
    val mediaErrorTooLarge: String
    val mediaErrorReadFailed: String
    val customEquipmentLabel: String
    val customEquipmentPlaceholder: String
    val customPrimaryMuscleLabel: String
    val customPrimaryMusclePlaceholder: String
    val customPrimaryMuscleSubPlaceholder: String
    val customSecondaryMusclesPlaceholder: String
    val exerciseDescriptionLabel: String
    val exerciseDescriptionPlaceholder: String
    val howToPerformSectionLabel: String
    val howToPerformSectionSub: String
    val addInstructionStepButton: String
    val instructionStepPlaceholder: String
    val moveStepUpDesc: String
    val moveStepDownDesc: String
    val removeStepDesc: String
    val customInstructionsHeader: String
    val noCustomInstructionsTitle: String
    val noCustomInstructionsSubtitle: String
    val addInstructionsButton: String
    val exerciseDescriptionHeader: String
    val customFilterBadge: String
    val deleteExerciseTitle: String
    val deleteExerciseMessage: String
    val deleteExerciseButton: String
    val backupErrorMediaProcessing: String
    val audioBlockedSoundProfile: String
    val audioBlockedDeviceStreamsZero: String

    // Lottie Celebrations & Streak Milestones
    val celebrationPrTitle: String
    fun celebrationPrWeightedDetail(weightText: String, reps: Int): String
    fun celebrationPrBodyweightDetail(reps: Int): String
    fun celebrationPrDurationDetail(seconds: Int): String
    val celebrationStreakTitle: String
    fun celebrationStreakDaysHeadline(days: Int): String
    val celebrationStreakSubtitle: String
    val celebrationTapToDismiss: String

    // Smart Gym Mode (Session-only gym crowd handling)
    val equipmentBusyAction: String
    val equipmentBusySubtitle: String
    val deferExerciseTitle: String
    val deferExerciseSubtitle: String
    val replaceExerciseSessionTitle: String
    val replaceExerciseSessionSubtitle: String
    val swapOrderTitle: String
    fun swapOrderSubtitle(nextExerciseName: String): String
    val swapOrderLastHint: String
    val sessionOnlyReplaceHint: String
    val singleDumbbellFilterLabel: String
    val searchLibraryFallbackAction: String
    val backToSuggestionsAction: String
    val searchExercisePlaceholder: String
    val noMatchingExercisesLabel: String
    val resetFilterAction: String
    fun replacingExerciseLabel(originalName: String): String
    val restoreOriginalAction: String
    fun deferredSectionHeader(count: Int): String
    fun deferredBannerTitle(exerciseName: String): String
    val deferredBannerSubtitle: String
    val resumeDeferredAction: String
    val continueDeferredAction: String
    val replaceShortAction: String

    // Gym Equipment Profile & Bounded Plate Stock
    val gymEquipmentSettingsRow: String
    fun gymEquipmentSummaryWithDb(equipCount: Int, dbCount: Int): String
    fun gymEquipmentSummaryNoDb(equipCount: Int): String
    val equipmentProfilesSection: String
    val addProfileAction: String
    val availableEquipmentSection: String
    val dumbbellKettlebellSection: String
    val barbellAndPlatesSection: String
    val unlimitedShortAction: String
    val dumbbellStyleLabel: String
    val dumbbellStyleFixed: String
    val dumbbellStyleLoadable: String
    val dumbbellStyleBoth: String
    val dumbbellCountLabel: String
    val dumbbellHandleWeightLabel: String
    val kettlebellCountLabel: String
    val primaryBarLabel: String
    fun platePairsCount(pairs: Int): String
    val plateEmptyLabel: String
    val chooseActiveProfileTitle: String
    val addProfileFromTemplateTitle: String
    val customProfileNameHint: String
    val renameProfileAction: String
    val deleteProfileAction: String
    val createProfileAction: String
    val templateCommercialName: String
    val templateCommercialDesc: String
    val templateHomeGymName: String
    val templateHomeGymDesc: String
    val templateSingleDbName: String
    val templateSingleDbDesc: String
    val templateHotelName: String
    val templateHotelDesc: String
    val templateCalisthenicsName: String
    val templateCalisthenicsDesc: String
    val loadableDumbbellHandleName: String
    fun maxAchievableLabel(formattedWeight: String): String
    fun nearestLoadableLabel(formattedWeight: String): String
    val customChipLabel: String
    val addPlateAction: String
    val customPlateDialogTitle: String
    val customBarDialogTitle: String
    val customHandleDialogTitle: String
    fun weightInputLabel(unitLabel: String): String
    val optionalBarNameHint: String
    val initialPairsLabel: String
    val removeCustomBarDesc: String
    val removeCustomPlateDesc: String
    val dumbbellPlateStockHeader: String
    val secondHandleWeightLabel: String
    val sameHandleLabel: String
    fun dumbbellStickChip(index: Int, formattedWeight: String): String
    val resistanceBandSectionHeader: String
    val resistanceBandTensionLabel: String
    val customBandDialogTitle: String
    val removeCustomBandDesc: String
    val autoModeLabel: String
    val customModeLabel: String
    val leftSideLabel: String
    val rightSideLabel: String
    val tapPlateToAddHint: String
    fun stockPairsUsage(used: Int, maxPairs: Int): String
    val stockUnlimitedLabel: String
    fun countPerSideFormat(count: Int): String
    val unmountMountReplayAction: String
    val remountingStatusAction: String
    fun loadableDbRecipeCaption(handleFormatted: String, recipe: String): String
    val bareHandleShort: String
    val perSideSuffix: String
    val myGymFilterBadge: String
    fun smartGymMatchesProfile(profileName: String): String
    val smartGymAllEquipmentToggle: String
    val prioritizeSingleDbBadge: String
}

fun AppStrings.routineRestBadgeLabel(uniformSeconds: Int?): String =
    if (uniformSeconds != null) secondsRestLabel(uniformSeconds) else customRestLabel
