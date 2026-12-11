# KumaLift Feature Inventory (Phase 0 Baseline)

Generated read-only from `a955082` (`v1.0.12`, `versionCode=13`, `minSdk=26`, `targetSdk=35`, `compileSdk=35`) and `adb dumpsys` on `vivo 2019` (Android 12 / API 31, non-debuggable, `720x1560` @ `320dpi`, `font_scale=0.80`).

## 1. Screens, Overlays, Sub-Views, Routes & Modals
**Entry & Activities**
- `MainActivity` (`MainActivity.kt`): Launcher (`MAIN/LAUNCHER`), `kumalift://plan` deep link + `EXTRA_TEXT` (`WorkoutPlanDeepLinkBus`), Glance widget extras (`WorkoutWidgetLaunchBus`: `QUICK_START`/`RESUME_ACTIVE`/`OPEN_HOME`), `ACTION_SHOW_PERMISSIONS_RATIONALE`, alias `ViewPermissionUsageActivity` (`HEALTH_PERMISSIONS`). Only inspects launch intent when `savedInstanceState == null` (`MainActivity.kt:18`).
- `OnboardingScreen` (`App.kt:330`): Shown when `!profile.hasCompletedOnboarding` (or Wipe All Data). 4 steps: Language -> Goal -> Training Days -> Experience.
- `RestTimerExpiredActivity` / `RestTimerExpiredScreen`: Lock-screen full-screen alarm UI (`+1m`, `Dismiss/Done`).

**Top-Level Tabs (`AppNavigator.Tab`, `HorizontalPager` + `GlassNavBar`)**
1. `Tab.HOME` -> `HomeScreen`
2. `Tab.ROUTINES` -> `RoutinesScreen`
3. `Tab.LIBRARY` -> `ExerciseLibraryScreen`
4. `Tab.PROGRESS` -> `ProgressAnalyticsScreen`
5. `Tab.ME` -> `MeScreen`

**App-Level Overlays (`AppNavigator.Overlay` via `KumaOriginOverlayHost`)**
- `Overlay.ActiveLogger` -> `ActiveWorkoutLoggerScreen` (Home Start/Calendar/Freestyle, Routine Play, active resume pill, widget `QUICK_START`/`RESUME_ACTIVE`)
- `Overlay.Summary` -> `WorkoutSummaryScreen` (Finish Workout in `ActiveLogger`)
- `Overlay.Settings` -> `SettingsScreen` (Home Backup banner, Me gear icon, AI header gear -> opens `AI_ASSISTANT`): 14 sub-destinations (`MAIN`, `PROFILE`, `ACCOUNT_USERNAME`, `NOTIFICATIONS`, `WORKOUTS`, `UNITS`, `LANGUAGE`, `THEME`, `WIDGET_APPEARANCE`, `EXPORT_IMPORT`, `HEALTH`, `SMARTWATCH`, `AI_ASSISTANT`, `ABOUT`)
- `Overlay.AiChat` -> `KumaAiChatScreen` (Home AI banner, or `AI_ASSISTANT` -> Open Chat)
- `Overlay.ProgressPhotos` -> `ProgressPhotosScreen` (Me Dashboard -> Progress Photos; tabs `TIMELINE`/`COMPARE`)

**Screen-Local Sub-Views & Persistent Overlay**
- `RoutinesScreen`: `RoutineDetailScreen` (tap routine card), `CreateRoutineScreen` (`+`/empty CTA/Detail Edit).
- `ExerciseLibraryScreen`: `ExerciseDetailScreen` (tap exercise; `SUMMARY`/`HOW_TO`), `CreateExerciseScreen` (`+`).
- `ActiveWorkoutLoggerScreen`: `ExerciseDetailScreen` (tap exercise title).
- `FloatingTimerOverlay` (`App.kt:392`): Only when `currentOverlay == null`, no Routines/Library sub-view open, and `Tab.HOME` or `Tab.ROUTINES`. States: `COLLAPSED` <-> `SETUP` (+ manual Min/Sec editor) <-> `ACTIVE`.

**Dialogs, Bottom Sheets & Dropdown Menus (65 triggers total)**
- **Home**: Replace active workout confirm (`KumaDeleteConfirmationDialog`), `WorkoutScheduleModal` (`ModalBottomSheet`), `MuscleRecoveryDetailDialog` (`AlertDialog`), `DailyReadinessDialog`, `NewMesocycleDialog`, `MesocycleQuickManageDialog`, `WorkoutScheduleDialog` (`ModalBottomSheet`) + delete event confirm.
- **Routines**: `TrainingProgramSelectorModal`, `CreateEditProgramModal`, `DeleteProgramConfirmationDialog`, routine card `DropdownMenu` (`...`), delete routine confirm (list & detail), replace active workout confirm, `ShareWorkoutPlanModal` (+ `ProgramQrBarcodeSection`), `ProgramShareEditorDialog`, `QrPlanScannerDialog`, `ImportWorkoutPlanModal`, `ExercisePickerModal`, plus per-exercise `CreateRoutineScreen` dialogs (Remove Exercise/Set, `SmartAlternativeDialog`, `PlateCalculatorDialog`, `WeightInputDialog`, `RepsInputDialog`, `RpePickerDialog`, `PrevInputDialog`, `CustomRestTimerDialog`, `ExerciseRestTimerDialog`, `DropdownMenu`s), `WorkoutScheduleModal` (also opened from `Settings(PROFILE)` & `Me`).
- **Library**: Equipment & Type `DropdownMenu`s; `ExerciseDetailScreen` Pinned Note, Help Info (`?`), How-To tip, and `StrengthProfileDialog`.
- **Active Logger**: Finish confirm, Leave options, Discard confirm, `CustomRestTimerDialog`, Remove Exercise/Last Set confirms, `SmartAlternativeDialog`, `ExerciseRestTimerDialog`, `PlateCalculatorDialog`, `Weight/Reps/Prev/Rpe` dialogs, `ExerciseOptionsMenuButton` & `SetTypeBadgeSelector` menus.
- **Summary / Share**: `WorkoutShareEditorDialog` (element picker `DropdownMenu`, custom slot editor `AlertDialog`, camera denied `AlertDialog`).
- **Me / Photos**: `ProfilePhotoPreviewDialog`, `ProfilePhotoCropDialog`, `EditProfileModal`, `MeasuresModal`, `FullMonthlyWorkoutHistoryDialog`, `AddProgressPhotoDetailsDialog`, `ProgressPhotoDetailDialog`, delete photo confirm, camera denied dialog.
- **AI Chat**: `ModalNavigationDrawer` (threads), attach `DropdownMenu`, `AiChatFullscreenImageViewer`, `ProposalDetailDialog`, delete thread confirm.
- **Settings**: Delete custom sound confirm, Custom Reminder Time keypad, Clear API Key / Clear AI Memories confirms, `HealthBodyMetricsConflictDialog`, Duplicate Backup warning, Restore Merge/Replace modal, Decrypt/Set Password modals, Clear Diagnostic Logs confirm, Clear History & Delete All Data confirms.

## 2. Settings Inventory & Wiring Audit (`UserSettings` in SQLite unless noted)
**`MAIN`** (`SettingsScreen.kt:377`): Navigates to 12 destinations (`PROFILE`, `ACCOUNT_USERNAME` [FLAG: Lock icon & `"Account"` title, exposes only Username], `NOTIFICATIONS`, `WORKOUTS`, `UNITS`, `LANGUAGE`, `THEME`, `EXPORT_IMPORT`, `HEALTH`, `SMARTWATCH`, `AI_ASSISTANT`, `ABOUT`). `WIDGET_APPEARANCE` hangs off `THEME`.

**`PROFILE`** (`:602`, buffered until TopBar `"Done"`, *except* Schedule modal):
- Avatar / `"Change Picture"` -> `profile.avatarUri` (`MeScreen` reads; old `profile_avatar_*` pruned on save).
- `Name`, `Bio`, `Birthday` -> `profile.{name, bio, birthday, birthYear}` **[FLAG: `:751-754` passes `explicitBirthYear = current.profile.birthYear`, blocking updates/clearing of existing `birthYear`]**.
- `Sex` (`Male`/`Female`) -> `profile.sex` **[FLAG: no UI way to revert to `UNSPECIFIED`]**.
- `Bodyweight`, `Height` -> `profile.{bodyweightKg, heightCm}` **[FLAG: `MeScreen` writes HC metrics, `PROFILE` skips HC write; `:955` formats `"Height (cm) (in)"` double unit; `:967` shows `"Enter weight"` hint on height error]**.
- `Training Goal` -> `profile.goal` (Home, ExerciseDetail, ProgressionAdvisor, Share, AI).
- `Workout Schedule & Days` -> `WorkoutScheduleModal` -> saves `profile.{trainingDaysPerWeek, selectedTrainingDays}` immediately (not buffered with `Done`).

**`ACCOUNT_USERNAME`** (`:1105`): `Username` + `Update` -> `profile.username` (Home, Me, AI, Share).

**`NOTIFICATIONS`** (`:1193`, SQLite + mirrors into `SharedPreferences("kumalift_reminders")`):
- `Sound Profile` (`KUMA`/`SILENT_VIBRATE`/`SILENT`) -> `notifications.soundProfile` + `"sound_profile"`.
- `In-App Sound Volume` (0..100%) -> `notifications.soundVolume` **[FLAG: stays interactive & previews sound when `SILENT`/`SILENT_VIBRATE`]**.
- `Rest Timer Sound` (`BUILTIN`/`SYSTEM_DEFAULT`/`CUSTOM`) + Upload/Preview/Replace/Delete -> `notifications.{restTimerSoundSource, customRestTimerSoundPath, customRestTimerSoundName}` **[FLAG: `SoundManager.preview*` bypasses `SoundPolicy` silence rules]**.
- `In-App Audio Feedback` -> `logging.soundAlerts` **[FLAG: exact duplicate of `WORKOUTS` `"Sound & Vibration"`; only gates `SET_DONE`/`PR`/`WORKOUT_DONE` audio, NOT vibration or rest timer]**.
- `REST TIMER` -> `notifications.restTimerAlert`.
- `Tick during last 3s` -> `notifications.countdownBeeps`.
- `Ongoing Workout Notification` -> `notifications.ongoingWorkout` **[FLAG: `RestTimer.android.kt:247,269,304,424` keeps FGS active if `ongoingWorkout || restTimerAlert`, masking OFF when `restTimerAlert == true`]**.
- `Preview Sounds` (7 chips) -> `SoundManager.previewSound` (bypasses `SoundPolicy`).
- `Daily Workout Reminder` -> `notifications.workoutReminders` + `"reminders_enabled"` + `POST_NOTIFICATIONS` request + `AlarmManager`. Warning cards (`:1951-1974`) **[FLAG: `POST_NOTIFICATIONS` banner hidden if `workoutReminders == false` even when `restTimerAlert == true`; FullScreen/ExactAlarm warnings nested under Reminder card]**.
- `Reminder Time` (presets + Custom keypad) & `Active Days` (1..7) -> `notifications.{reminderTime, reminderDays}` + prefs + reschedule.

**`WORKOUTS`** (`:2363`):
- `Sound & Vibration` -> `logging.soundAlerts` **[FLAG: duplicate/mislabeled]**.
- `Default Rest Time` (`60s/90s/120s/3m`) -> `logging.restTimerDefaultSec`.
- `First Day of Week` (`M/S`) -> `units.firstDayOfWeek` **[FLAG: placed on `WORKOUTS` instead of `UNITS`; omits `SATURDAY` despite calendar/widget/reminder support]**.
- `Keep Awake During Workout` -> `logging.keepScreenOn` (`View.keepScreenOn`).
- **`Plate Calculator` switch -> `logging.plateCalculatorEnabled` [DEAD/UNWIRED: 0 behavior reads]**.
- `RPE Logging` -> `logging.trackIntensity` **[FLAG: toggles both `RPE` & `RIR`]**.
- **`Smart Superset Scrolling` switch -> `logging.smartSupersetScrolling` [DEAD/UNWIRED: 0 behavior reads]**.
- `Auto Rest Timer` (`restTimerAutoStart`), `Confirm Finish` (`confirmFinish`) -> wired to Active Logger.
- `Estimated 1RM Formula` (`calculations.oneRepMaxFormula`), `Max reps for 1RM estimate` (`calculations.maxRepsForEstimate`), `Count Warm-up in Volume` (`calculations.includeWarmupInVolume`) -> call `recomputeDerivedStats()` **[FLAG: recompute refreshes PRs only; `Workout.totalVolumeKg` ignores `includeWarmupInVolume`]**.

**`UNITS`** (`:2817`): `Weight Unit` (`units.weightUnit`), **`Distance Unit` (`units.distanceUnit`) [DEAD/UNWIRED: 0 behavior reads]**, `Size Unit` (`units.bodyMeasurementUnit`). TopBar says `"Select Units"` vs menu `"Units & Formatting"` (`dateFormat`/`timeFormat` absent).

**`LANGUAGE`** (`:2952`): `appearance.language` (`SYSTEM`/`ID`/`EN`) + `"language_code"` pref + channel sync.

**`THEME` & `WIDGET_APPEARANCE`** (`:3036`, `:3176`): `appearance.theme` (`SYSTEM`/`DARK`/`LIGHT`), `appearance.dynamicColor` (disabled API <31), `Widget Appearance` -> `appearance.widgetGlassStyle` (`FROSTED`/`CLEAR`). *(Note `SettingsScreen.kt:3199` uses hardcoded `KumaColors.CanvasLowest`.)*

**`EXPORT_IMPORT`** (`:3436`): `Auto-Backup to Folder` (`dataBackup.autoBackupEnabled`), `Destination Folder` (`autoBackupFolderUri/Name`), `Frequency` (`DAILY/WEEKLY/MONTHLY`), `Keep Last Files` (`3/5/10`), `Run Backup Now` **[FLAG: subtitle wrongly says `"Pick a storage location..."` even when configured]**, `Last Backup` **[FLAG: shown twice on same page]**, `Export JSON`, `Encrypt Backups (Password)`, `Restore from Backup` (Merge/Replace), `Restore Safety Snapshot`, `Export Workouts CSV` **[FLAG: drops 5 of 6 generated CSVs]**, `Local Diagnostic Log` (`security.localLogging` + Export/Clear), `Storage Used`, `Clear Workout History`, `Delete All Data` **[FLAG: does NOT wipe `AndroidAiSecretStore` Gemini key or avatar/custom sound files]**.

**`HEALTH`** (`HealthSettingsPage.kt`): `Grant Health Permissions`, `Enable Health Integration` (`health.healthEnabled`), `Write Workouts` (`health.writeWorkouts`), `Weight & Height Sync` (`health.syncBodyMetrics` **[FLAG: mutates 3 flags `syncBodyMetrics/readBodyWeight/writeBodyWeight`]**), `Sync Weight & Height Now` **[FLAG: enabled & works even when `healthEnabled == false` & `syncBodyMetrics == false`; read-only vs desc; silent startup/resume sync also runs when profile weight/height is null regardless of toggles]**.

**`SMARTWATCH`** (`SmartwatchSettingsPage.kt`): `Enable Smartwatch Sync` (`smartwatch.companionEnabled`), `Mirror Rest Timers` (`liveTimerSync`), `Wrist Haptic Alerts` (`hapticAlertsOnWatch`), `Send Test Buzz`, `Connect/Disconnect Watch` **[FLAG: connects Wear OS even when `companionEnabled == false`, though sync is gated by it]**, BLE Scan/Connect/Disconnect (transient, unpersisted).

**`AI_ASSISTANT`** (`AiSettingsPage.kt`): `Gemini API Key` (`AndroidAiSecretStore`), `Save Key`, `Clear Key`, `Test Connection` **[FLAG: saves unsaved key first & silently switches `ai.modelId` if missing]**, `Get API Key`, Model accordions (`ai.modelId`), Constraints note (`ai.preferencesNote`), Autonomy (`ai.autonomyMode`), Proactive Suggestions (`ai.proactiveSuggestionsEnabled`), `Clear Memories`, `Open Kuma AI`.

**`ABOUT`** (`:4793`): Logo, dataset/OSS attributions, formatted version.

**Unexposed `UserSettings` fields with NO UI**: `units.{lengthUnit, timeFormat, dateFormat}`, `equipment.{bars, plates, showPlateCalculator, plateCalculatorRoundingKg}`, `notifications.{streakReminder*, quietHours*}`, `calculations.{prMetrics, repRangePrs, includeDropSetsInVolume, includeFailureSetsInVolume, bodyweightVolumeMode, weeklyVolumeTargetKg}`, `appearance.{highContrast, textScale, reduceMotion, haptics, leftHandedMode, show*}`, `dataBackup.{autoBackupToGoogleDrive, backupReminderDays}`, `security.{appLock, pinHash, lockTimeout, hideInAppSwitcher}` (`FLAG_SECURE` unimplemented!), `smartwatch.autoConnectOnWorkoutStart`.

## 3. Android Components, Channels, PendingIntents & Permissions
**Components (`AndroidManifest.xml`)**: App `KumaApplication`; Activities `MainActivity` (`exported=true`, `singleTop`, `kumalift://plan`), `RestTimerExpiredActivity` (`exported=false`, `showWhenLocked|turnScreenOn`), alias `ViewPermissionUsageActivity`; Service `RestTimerForegroundService` (`specialUse`, `START_NOT_STICKY`, notif ID `2002`); Receivers `WorkoutReminderReceiver` (still has dead boot branch), `BootReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`), `RestTimerNotificationReceiver` (8 actions; `ACTION_REST_TIMER_ADD_15` has no sender), `KumaWorkoutWidgetReceiver` (`APPWIDGET_UPDATE`, 30m period, Glance `SizeMode.Exact`); `FileProvider` (`${applicationId}.fileprovider`).
**WorkManager Workers**: `AutoBackupWorker` (`kumalift_local_auto_backup`, `UPDATE`, 24h/168h/720h, `RequiresBatteryNotLow`); `KumaWidgetMidnightWorker` (`kuma_widget_midnight_refresh`, `REPLACE`, `OneTimeWork` 00:01 next day, `Constraints.NONE`, scheduled in `KumaApplication.onCreate` even with no pinned widget).
**NotificationChannels (verified on device `dumpsys notification`)**:
`rest_timer_ongoing_v2` (LOW, no sound/vibe, `FgServiceShown=true`), `rest_timer_alert_kuma_v2` (HIGH, raw `kumalift_rest_end` / `USAGE_NOTIFICATION_EVENT`, vibe `[0,100]`), `rest_timer_alert_vibrate_v2` (HIGH, no sound, vibe), `rest_timer_alert_silent_v2` (LOW, silent), `workout_reminder_kuma_v2` (HIGH, raw `kumalift_reminder`, vibe), `workout_reminder_vibrate_v2` (HIGH, no sound, vibe), `workout_reminder_silent_v2` (LOW, silent), `backup_error_v2` (DEFAULT, raw `kumalift_error`), `smartband_mirror_v1` (DEFAULT, no sound/vibe), `smartband_alert_v1` (HIGH, no sound, vibe `[0,180,90,180]`). **Finding**: On API 31 device, `mBypassDnd=false` on all 10 and `mLockscreenVisibility=-1000` (system no-override even where code sets `VISIBILITY_PUBLIC`).
**PendingIntents (all `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`)**: `0` (**COLLISION** `AutoBackupService` vs `WorkoutReminderReceiver`), `100` (`MainActivity`), `101` (`ADD_30`), `102` (`SKIP`), `103` (`DISMISS`), `104` (`PAUSE`), `105` (ID reuse: `PlatformSoundPlayer` Activity vs `RestTimer` `RESUME` Broadcast), `106` (`EXPIRED`), `107` (`RestTimerExpiredActivity`), `108` (`ADD_60`), `109` (`MainActivity`), `110` (`MainActivity`), `4001` (`WorkoutReminderReceiver`), Glance `actionStartActivity` (widget actions).
**Permissions (Manifest vs Runtime)**: `POST_NOTIFICATIONS` (API 33+; missing prompt in `AutoBackupWorker` & `SmartwatchTestAlert`; no `shouldShowRequestPermissionRationale`); `SCHEDULE_EXACT_ALARM` (API 31+; warning hidden if `restTimerAlert == false` while `workoutReminders == true`); `USE_FULL_SCREEN_INTENT` (API 34+); `CAMERA` (`AiChatMediaHelper` passes empty `onPermissionDenied`); `READ_EXTERNAL_STORAGE` (`maxSdk=32`, **never requested** -> `KumaWidgetWallpaper` `WallpaperManager.drawable` fails on API <= 32, and API 33+ lacks read permission); BLE (`BLUETOOTH_SCAN`/`CONNECT` API 31+, `FINE_LOCATION` <= 30; API <= 30 doesn't verify Location toggle ON); Health Connect (`READ_EXERCISE`, `READ_TOTAL_CALORIES_BURNED` declared in manifest, never requested/used).

## 4. Database Schema, Migrations & Main-Thread I/O
**22 Tables (`KumaDatabase.sq`, `version = 1`, zero `.sqm` files)**: `workouts`, `workout_exercises`, `sets`, `personal_records`, `bodyweight_log` (unused except wipe), `custom_exercises`, `training_programs`, `routines`, `routine_exercises`, `active_workout_state`, `user_settings_storage`, `safety_snapshots`, `workout_schedule_events`, `mesocycles`, `daily_readiness`, `exercise_notes`, `ai_chat_threads`, `ai_chat_messages`, `ai_long_term_memories`, `ai_task_runs`, `ai_audit_logs`, `progress_photos` + **13 indices**.
**Migrations**: Ad-hoc `DatabaseDriverFactory.migrateIfNeeded` runs ~27 `CREATE IF NOT EXISTS` / `ALTER TABLE ADD COLUMN` / `UPDATE` inside silent `try/catch {}` on EVERY driver init; `PRAGMA foreign_keys` is **never enabled** (`OFF` default, cascading done manually). Legacy 1st-run pref/JSON migrations run in `SettingsStorage.android.kt`.
**Main-Thread DB / File I/O**: `KumaApplication.onCreate` prunes `shared_images` on main thread; initial Compose startup (`App.kt:117-183`) opens SQLite, runs ~27 DDL/DML statements, decodes `exercises.json` (~1,324 items), runs N+1 routine/workout/set queries, and initializes `AndroidAiSecretStore` synchronously on Main thread; every active set/settings/AI/photo mutation writes SQLite / deletes files on Main thread; `SettingsScreen` backup storage/hash runs synchronously (`:3572,3468`) and heavy backup/restore/CSV jobs run on `Dispatchers.Default` instead of `Dispatchers.IO`.

## 5. Persisted External State vs In-Memory State
**Outside DB**: Prefs `kumalift_ai_secrets` (AES-GCM key in Keystore `kumalift_gemini_byok_key`), `kumalift_reminders` (reminders, sound profile, pending timer), `kumalift_user_settings` (legacy), `kumalift_legacy_migrations`; Keystore `kumalift_auto_backup_key`; `filesDir/{custom_sounds, profile_avatar_*, ai_chat_images, progress_photos, share_card_photos, custom_*.json}`; `cacheDir/{image_cache, ai_chat_camera, kuma_camera_capture, shared_images}`; SAF backup folder & `Pictures/KumaLift`; Glance/WorkManager stores.
**Lost on Process Death (high impact)**: `RestTimerCoordinator` / `FloatingTimerOverlay` live timer (SharedPreferences backup only triggers on alarm expiry, never rehydrated in UI; `START_NOT_STICKY`), `AndroidCameraGalleryHelper.pendingCameraFile`, `DataFilePicker` `pendingContent`/`pendingBytes`, `ProgressPhotosScreen.pendingNewPhotoPath` (orphans file!), `RoutinesScreen.selectedRoutineForDetail`, `KumaAiChatService` active streaming/tool job + temp chat + `currentThreadId`, `MessageBubble` `draftField`, `StrengthProfileDialog` inputs (dialog reopens empty), active workout unsaved notes & open set-edit modals, `WorkoutPlanDeepLinkBus` & `WorkoutWidgetLaunchBus` if killed before consumption.

## 6. Derived Metrics & Cross-Screen Discrepancies
- **Weekly Workouts / Adherence**: `HomeScreen` & `WorkoutWidgetSnapshot` count total sessions (`>= startOfWeekMs`, **no `< weekEndMs` upper bound** -> future workouts count) over `resolveWeeklyTargetDays` across ALL programs/routines + schedule events. **`RoutinesScreen` disagrees**: counts distinct calendar days, omits schedule events, restricts to `activeProgram` + `programRoutines`.
- **Volume**: `VolumeCalculator` respects `includeWarmupInVolume`, `includeDropSetsInVolume`, `includeFailureSetsInVolume`, and `bodyweightVolumeMode`. **`Workout.totalVolumeKg`** (used in `WorkoutCalendarSection` `SelectedDayDetailCard`, `KumaAiToolExecutor`, and `WorkoutRepository` HealthSync) hardcodes `!= WARMUP` raw `weightKg * reps`. `MuscleVolumeCalculator` also ignores `CalculationSettings` / bodyweight mode. `ProgressAnalyticsScreen` `"Weekly Volume & Tonnage"` actually plots the **last 6 individual workouts**, not weekly totals. `HomeScreen`/`MeScreen`/`ProgressAnalytics` use `toDisplayWeight` (0.1 rounding) for LB volume while Share/Summary use `toDisplayVolume` (`roundToLong`).
- **PRs & e1RM**: `PersonalRecordRepository` (`pr_${exerciseId}_${reps}` overwrites per rep count) vs `ExerciseDetailScreen` (ignores live PRs, reads static `exercises.json`, renders `"0 kg"` when `currentPrReps > maxRepsForEstimate`) vs `recomputePersonalRecordsForExercise` (drops static PR baseline & leaves `SetLog.isPr` stale in memory until reload). `ProgressionAdvisor` (`maxOf(10, upperRep)`) & `SetLog.estimated1RmEpley` ignore `maxRepsForEstimate`.
- **Strength Level**: `StrengthLevelEvaluator` hardcodes `currentYear = 2026` (UI omits param).
- **Duration / Calories**: Summary/Share show `mm:ss`; Home/Me/AI clamp `(dur / 60).coerceAtLeast(1)` (`1m` min); Calendar/Me detail omit clamp (`0m`). HealthSync defaults unset BW to `70 kg`; Share displays `—`.

## 7. Time, Units, L10n, System State & Network/AI
- **Time/TZ/Locale**: `RoutinesScreen` caches `tz` and `todayDayOfWeek` via `remember {}` (stale across midnight/TZ change); `ProgressAnalyticsScreen` `cutoffEpochMs` stale across midnight. `workouts` filtered by `startTimeEpochMs` in Home/Routines/Calendar/Progress/Widget vs `endTimeEpochMs ?: startTimeEpochMs` in `MuscleRecovery`/`MuscleVolume`/Prefill. `TimeFormatPreference` unused (hardcoded 24h); `DateFormatPreference` ignored by `TimeUtils`, `KumaDatabaseRepository.formatDateEpoch` (hardcoded English `"Today"`/`"Jan..Dec"`), and `FitnessHistoryOrganizer`.
- **Units**: `LengthUnit` unused (`bodyMeasurementUnit` used everywhere); `"Height (cm) (in)"` double-unit bug (`SettingsScreen:955`, `MeScreen:1576`); `PlateCalculatorDialog` passes LB values into `*Kg` API; `ProgressionAdvisor`/`WorkoutPlanShare` hardcode `"kg"`; decimals parsed cleanly via `,` -> `.` except Settings edit fields use `.toString()`.
- **System State & AI/Security**: `AudioManager` reads alarm/music volume & ringer mode, requests `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` (single overwriteable handle), never mutates system volume. `PartialWakeLock` (3.5s/5s timeouts), `view.keepScreenOn`, high refresh rate. Network: `OkHttpClient` to Gemini REST API (sends `<live_kuma_snapshot>` + images), DuckDuckGo, Wikipedia, plus **unfiltered `fetch_web_page` (`http`/`https`, unbounded `body.string()`)**. **Critical security**: `AutoBackupRunner` writes **unencrypted** `KLBK` plaintext backups to SAF (`password = null`); `UserSettings.security.pinHash` is exported in plaintext JSON/`.kumalift`; `safety_snapshots` stores plaintext JSON in SQLite; `allowBackup="false"` lacks `dataExtractionRules`.

## 8. Recent High-Churn Commits
`a955082` Floating Timer, `Motion.kt` origin transitions, Glance Liquid Glass widget + `WidgetAppearanceSettingsPage`; `13da38d` Kinetic K logo (`v1.0.11`); `130e25a` `ResponsiveMetrics` (`v1.0.10`); `503ec5e` tab bounce & Kuma AI footer; `1badff4` `GlassNavBar` droplet, Strength Level, Health body sync, Smartband/BLE HR; `6cb6694` math/nav clearance fixes; `76e13bb` themes & AI UI; `cc3ff96` share cards, QR, photos, pure-agent AI.

## 9. Phase 1 Coverage Matrix Skeleton
| ID | Area | Scope / Key Risk | Planned Env | Phase 1 Status |
|---|---|---|---|---|
| INV-01 | Onboarding & Navigation | Deep links (`savedInstanceState`), origin transitions, pager sync, back stack | Real + `.qa` | `[PENDING]` |
| INV-02 | Active Logger & Sets | Set CRUD, DB persistence, notes, plate calc (KG/LB), alternatives, supersets | `.qa` | `[PENDING]` |
| INV-03 | Rest Timer & Floating Timer | Background/FGS, screen-off/lockscreen, loop sound, audio focus, Doze, kill | Real + `.qa` | `[PENDING]` |
| INV-04 | Sound & Notifications | 10 channels, profiles (`KUMA/VIBRATE/SILENT`), DND, previews, permissions, PendingIntents | Real + `.qa` | `[PENDING]` |
| INV-05 | Workout Reminders & Boot | Exact alarm fallback, day-of-week (`SAT`), reboot/replace reschedule | `.qa` | `[PENDING]` |
| INV-06 | Home, Calendar & Routines | Weekly target/adherence mismatch, midnight/TZ stale state, future dates | `.qa` | `[PENDING]` |
| INV-07 | Library, Progress & Profile | Static vs live PRs, `"0 kg"`, 6-workout `"Weekly"` chart, Height `(cm)(in)`, `birthYear` lock | `.qa` | `[PENDING]` |
| INV-08 | Derived Metrics Engine | Volume (`WARMUP/DROP/FAILURE/BW`), 1RM `maxReps`, Strength Level `2026`, Recovery 72h | `.qa` | `[PENDING]` |
| INV-09 | Backup, Restore & Wipe | Unencrypted auto-backup, `.kumalift` PBE/JSON/CSV, safety snapshot, wipe leftovers | `.qa` | `[PENDING]` |
| INV-10 | DB Migrations & Main I/O | Startup StrictMode, `foreign_keys=OFF`, legacy migration, large history perf | `.qa` | `[PENDING]` |
| INV-11 | Kuma AI & Security | Secret storage/wipe, offline handling, `fetch_web_page` caps, temp/edit process death | `.qa` | `[PENDING]` |
| INV-12 | Health Connect & Smartwatch | Body metric auto-fill bypass, silent sync toggles, HC perms, Wear OS / BLE HR perms | Real + `.qa` | `[PENDING]` |
| INV-13 | Home Screen Widget & Liquid Glass | Glance `SizeMode.Exact`, wallpaper `READ_EXTERNAL_STORAGE`, real-time sync, Android 12 navbar | Real + `.qa` | `[PENDING]` |
| INV-14 | Media, Photos & Share Studio | Camera process kill (`Don't keep activities`), QR scan, PNG export, orphan files | `.qa` | `[PENDING]` |
| INV-15 | Responsive UI, Theme, Units & L10n | `360dp` width, `font_scale` (0.8-1.5), light/dark, EN/ID live switch, TalkBack, landscape | Real + `.qa` | `[PENDING]` |
