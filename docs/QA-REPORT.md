# KumaLift Phase 1 Audit & QA Report

## 1. Test Scope, Data Safety & Environment
- **Target**: `com.bearbones.kumalift` (`a955082`, `v1.0.12`, `versionCode=13`, `minSdk=26`, `targetSdk=35`).
- **Device**: `vivo 2019` (Android 12 / API 31, `720x1560`, `320dpi`).
- **Data Safety Compliance**:
  1. Owner export confirmed (`KumaLift-backup-20261211-111047.kumalift`) and pulled off-device to local host outside repo before testing.
  2. Best-effort `run-as com.bearbones.kumalift` DB dump rejected safely (`package not debuggable`); zero destructive commands run against `com.bearbones.kumalift` (`versionCode=13`, `lastUpdateTime=2026-12-11 11:06:42` verified untouched at end).
  3. Destructive restore, wipe, strict-mode, process-kill, Doze, theme, font-scale, and language tests executed exclusively against side-by-side `com.bearbones.kumalift.qa`.
  4. All temporary device seed/export files cleaned (`/sdcard/Download/` clean), no personal metrics printed/stored in repo, and all modified device settings reverted to exact baseline (`font_scale=0.79999`, `auto_time=1`, `auto_time_zone=1`, `tz=Asia/Jakarta`, `uimode night=yes`, `always_finish_activities=0`, `low_power=0`, `zen_mode=0`, `Ringer=VIBRATE`, `log.tag.StrictMode=""`, `SCHEDULE_EXACT_ALARM=default`).

## 2. Phase 1 Testability / Harness Changes (No Production Fixes)
Only the following non-functional QA harness changes exist before Phase 2 approval:
1. `composeApp/build.gradle.kts:108-111`: Added `applicationIdSuffix = ".qa"` and `versionNameSuffix = "-qa"` to `debug` build type for side-by-side installation (`com.bearbones.kumalift.qa`).
2. `composeApp/src/debug/res/values/strings.xml`, `.../widget_strings.xml`, `composeApp/src/debug/res/values-in/widget_strings.xml`: Distinct launcher/widget labels (`"KumaLift QA"`).
3. `composeApp/src/androidMain/kotlin/com/bearbones/kumalift/KumaApplication.kt:22-31`: Debuggable-only `StrictMode.ThreadPolicy` (`detectDiskReads`, `detectDiskWrites`, `detectNetwork`, `penaltyLog`).
4. Regression test suites: `composeApp/src/commonTest/kotlin/com/bearbones/kumalift/qa/BugRegressionCommonTests.kt` and `composeApp/src/androidUnitTest/kotlin/com/bearbones/kumalift/qa/BugRegressionAndroidTests.kt` (12 runnable unit tests verified failing before `@Ignore`, plus `@Ignore` device-only placeholders).

---

## 3. Confirmed Bugs

### BUG-001 (P0) — Blocking Main-Thread Disk I/O & Startup Frame Jank
- **Steps to Reproduce**: Cold launch `com.bearbones.kumalift.qa` with `StrictMode` enabled (`am force-stop`, `am start -W`), or toggle Night mode (`cmd uimode night no`) forcing Activity recreation.
- **Expected vs Actual**: App renders initial frame within ~500-1000ms with zero main-thread SQLite/JSON/file I/O. Actually, `TotalTime` measured `7305–9393 ms` (empty vs seeded `.qa`), `StrictMode` logged 24+ `DiskReadViolation`/`DiskWriteViolation` peaking at `~6330 ms`, `dumpsys gfxinfo` during Home scroll/tab switches recorded `85` frames with `27` janky (`31.76%`, `90th=300ms`, `99th=3700ms`, `Slow UI thread=22`), and `cmd uimode night no` stalled `UiTestAutomationBridge` recreation.
- **Root Cause**: `App.kt:117-183` synchronously opens SQLite via `AndroidDatabaseProvider.getRepository` (`DatabaseDriverFactory.android.kt:420`), runs ~27 `migrateIfNeeded` statements (`:17`), decodes `exercises.json`, runs N+1 reads, and initializes Keystore; `KumaApplication.onCreate` (`KumaApplication.kt:37`) runs `cleanupOldSharedImages` (`~19-181ms` StrictMode); `App.kt:294` runs `syncPlatformNotificationChannels` on main thread; `SettingsScreen.kt:3468,3572` performs storage/hash work synchronously.
- **Blast Radius**: Every cold launch, config change, dark/light switch, and settings load on all Android devices; high ANR risk on budget hardware.
- **Minimal Proposed Fix**: Move DB open, migration, seed JSON decoding, Keystore init, and `cleanupOldSharedImages` to `Dispatchers.IO` before splash dismiss, and shift backup hashing off composition.
- **Regression Test**: `BugRegressionAndroidTests.bug001_coldStartup_mustNotPerformBlockingDiskIoOnMainThread` (`@Ignore`).

### BUG-002 (P0) — Disabled SQLite Foreign Keys & Missing Versioned `.sqm` Migrations
- **Steps to Reproduce**: Open in-memory `KumaDatabase` via `JdbcSqliteDriver` or `DatabaseDriverFactory.android.kt`; query `PRAGMA foreign_keys;` and inspect `KumaDatabase.sq` / `sqldelight` directory.
- **Expected vs Actual**: `PRAGMA foreign_keys = 1` enforces `ON DELETE CASCADE` at engine level, and schema evolution uses `.sqm` files (`schemaVersion > 1`). Actually `PRAGMA foreign_keys` returns `0` (`AssertionError: expected <1>, actual <0>`), 0 `.sqm` files exist despite `verifyMigrations = true` (`composeApp/build.gradle.kts`), and `migrateIfNeeded` runs DDL inside empty/silent `try/catch` blocks on every driver init.
- **Root Cause**: `DatabaseDriverFactory.android.kt:15-407` never calls `connection.execSQL("PRAGMA foreign_keys = ON")` and relies on silent `try/catch {}` `ALTER TABLE` statements instead of `.sqm` migrations.
- **Blast Radius**: Direct SQL queries or partial failures leave orphaned `workout_exercises`/`sets`/`routine_exercises` rows; upgrade migrations are unverified by SQLDelight.
- **Minimal Proposed Fix**: Enable `PRAGMA foreign_keys = ON` in driver creation callbacks, establish `.sqm` migration files incrementing `schemaVersion`, and remove silent DDL `catch` swallowing.
- **Regression Test**: `BugRegressionAndroidTests.bug002_sqliteForeignKeysPragma_mustNotCascadeOrphanChildWhenDisabled`.

### BUG-003 (P0) — Unencrypted Auto-Backup Output, Plaintext `pinHash`, & Missing API 31+ Backup Exclusion
- **Steps to Reproduce**: Configure `SecuritySettings(pinHash = ...)` and execute `DataBackupManager.exportPackage(settings, password = null)` (called by `AutoBackupRunner.executeBackup`).
- **Expected vs Actual**: Automatic background backups in shared SAF storage are encrypted via `BackupCrypto.encryptWithKeystore`, sensitive `pinHash`/auth secrets are stripped from portable backups, `safety_snapshots` is protected, and `dataExtractionRules` blocks cloud/D2D extraction. Actually, `exportPackage(..., password = null)` produces plaintext `KLBK` JSON containing `pinHash` verbatim, `safety_snapshots` stores plaintext JSON, `AndroidManifest.xml:44` lacks `android:dataExtractionRules`, and `security.hideInAppSwitcher` (`FLAG_SECURE`) is unimplemented.
- **Root Cause**: `AutoBackupService.android.kt:108` invokes `dataBackupManager.exportPackage(settings)` without Keystore encryption; `DataBackupManager.kt:106,248-255` exports full `UserSettings` (including `pinHash`) in plaintext; `AndroidManifest.xml:44` omits `dataExtractionRules`.
- **Blast Radius**: Full workout/bodyweight/PIN-hash exposure on shared storage or Android 12+ device-transfer/cloud surfaces.
- **Minimal Proposed Fix**: Encrypt auto-backups using `BackupCrypto.encryptWithKeystore` (with documented restore), omit `pinHash` from backups, wire `FLAG_SECURE` when `hideInAppSwitcher` is enabled, and add XML `dataExtractionRules`.
- **Regression Test**: `BugRegressionAndroidTests.bug003_autoBackupDefaultExportPackage_mustNotExposePlaintextPinHash`.

### BUG-004 (P0) — "Delete All Data" Retains Encrypted AI Key, Reminder Prefs & Custom Sound Files
- **Steps to Reproduce**: Save an API key in `Settings > Kuma AI & Gemini Key`, place custom audio in `files/custom_sounds/`, schedule reminders, then execute `Settings > Export & Import Data > Delete All Data` (`HAPUS SEMUA`).
- **Expected vs Actual**: All user data, credentials, preferences, and user-created files are permanently wiped. On `vivo 2019` (`com.bearbones.kumalift.qa`), `shared_prefs/kumalift_ai_secrets.xml` (containing `gemini_api_key_enc`), `shared_prefs/kumalift_reminders.xml` (`reminder_time`, `reminder_days`, `sound_profile`, `pending_rest_timer_*`), and `files/custom_sounds/qa_test.mp3` all remained on disk after wipe.
- **Root Cause**: `KumaDatabaseRepository.wipeAllUserData()` (`KumaDatabaseRepository.kt:677-713`) and `SettingsScreen.kt:3979` only truncate SQLite tables/DataStore, omitting `AndroidAiSecretStore.clearGeminiApiKey()`, reminder SharedPreferences/alarms, and app media directories (`custom_sounds`, `progress_photos`, `ai_chat_images`, avatars).
- **Blast Radius**: Privacy/security residual secrets when selling/handing off device or resetting identity.
- **Minimal Proposed Fix**: Inject a platform wipe hook alongside `wipeAllUserData()` that clears `kumalift_ai_secrets`, cancels scheduled alarms/FGS, clears `kumalift_reminders`, and deletes app-owned user media directories.
- **Regression Test**: `BugRegressionAndroidTests.bug004_wipeAllUserData_mustClearAiSecretsReminderPrefsAndCustomMediaFiles` (`@Ignore`).

### BUG-005 (P0) — `TrainingProgram.activeDays` Silently Truncated to 3 Days (`.take(3)`)
- **Steps to Reproduce**: Create/save a `TrainingProgram` with 4–7 `activeDays` (e.g., `listOf(1, 2, 3, 4, 5, 6)`) via `KumaDatabaseRepository.saveTrainingProgram`, then reload via `getAllTrainingPrograms()`.
- **Expected vs Actual**: All 6 active days persist cleanly. Actually reloads `listOf(1, 2, 3)` (`AssertionError: expected:<[1, 2, 3, 4, 5, 6]> but was:<[1, 2, 3]>`).
- **Root Cause**: `KumaDatabaseRepository.kt:556-563` hardcodes `.take(3)` inside both `parseActiveDays` and `formatActiveDays`.
- **Blast Radius**: Every 4, 5, 6, or 7-day program loses scheduled training days on every save/load and backup round-trip, corrupting Home/Widget schedules and weekly target resolution.
- **Minimal Proposed Fix**: Remove `.take(3)` from both `parseActiveDays` and `formatActiveDays` (allow `1..7` distinct sorted days).
- **Regression Test**: `BugRegressionAndroidTests.bug005_trainingProgramActiveDays_mustNotTruncatePastThreeDays`.

### BUG-006 (P0) — Unfiltered SSRF & Unbounded Memory Allocation in AI `fetch_web_page`
- **Steps to Reproduce**: Inspect `KumaAiAgentService.executeFetchWebPageCall` and `AiHttpClient.android.kt`.
- **Expected vs Actual**: External URL fetches validate scheme/host (blocking localhost, loopback, link-local metadata `169.254.169.254`, RFC1918 IPs) and cap response bytes. Actually, arbitrary `http://`/`https://` URLs pass straight to `OkHttpClient`, and `body.string()` reads unbounded payloads into heap RAM. (`GeminiApiClient.searchBlockedKeys` also retains raw rejected keys in memory.)
- **Root Cause**: `KumaAiAgentService.kt:892-929` and `AiHttpClient.android.kt:112` perform no DNS/IP validation or byte limit before calling `body.string()`.
- **Blast Radius**: Prompt-injected or AI-generated URLs can probe local network sockets or OOM-crash the app via large responses.
- **Minimal Proposed Fix**: Restrict URLs to public `https://` after DNS/IP validation against private/loopback/link-local ranges, cap body reads (e.g. 512 KB), and hash blocked key tokens instead of storing plaintext keys.
- **Regression Test**: `BugRegressionAndroidTests.bug006_fetchWebPage_mustRejectPrivateIpsAndCapResponseSize` (`@Ignore`).

### BUG-007 (P0) — Active Timer UI Lost on Process Death While Alarm Stays Armed; Exact-Alarm Denial Kills Timer
- **Steps to Reproduce**: Start a 60s timer (`Plank · 01:00`), press Home, execute `am crash com.bearbones.kumalift.qa`, check `dumpsys alarm`, then relaunch `.qa`. Separately revoke `SCHEDULE_EXACT_ALARM` (`cmd appops set ... ignore`).
- **Expected vs Actual**: Relaunching while alarm is armed rehydrates the running Floating Timer countdown (or cancels orphan alarm cleanly); denying exact alarm falls back cleanly. On `vivo 2019`, `kumalift_reminders.xml` saved `pending_rest_timer_*` and `dumpsys alarm` kept `RTC_WAKEUP ACTION_REST_TIMER_EXPIRED` armed, yet cold relaunch rendered only the idle `"Timer"` FAB (`qa_postcrash.xml`) leaving an uncancellable ghost alarm that fires late. Revoking `SCHEDULE_EXACT_ALARM` triggered immediate OS process termination and `reason=exact_alarm_permission_revoked` alarm loss.
- **Root Cause**: `RestTimerCoordinator` keeps active timer in memory only, `RestTimerForegroundService` uses `START_NOT_STICKY` (`stopIfKilled=true`), and startup never reads `pending_rest_timer_*` from `kumalift_reminders.xml` (`RestTimer.android.kt`); no UI warning or inexact fallback handles revoked exact alarms cleanly when `workoutReminders == false`.
- **Blast Radius**: Any LMK background kill mid-rest leaves the user seeing no timer while the phone suddenly fires an orphan notification; denying exact alarm loses active timers.
- **Minimal Proposed Fix**: Persist start/end monotonic+wall checkpoints on timer start/update and rehydrate `RestTimerCoordinator` on startup when valid, or clear orphan alarms on start; check exact-alarm capability directly before scheduling and provide inexact fallback/banner.
- **Regression Test**: `BugRegressionAndroidTests.bug007_restTimerProcessDeathAndExactAlarmRevoke_mustRehydrateOrCancelCleanly` (`@Ignore`).

### BUG-008 (P0) — `PendingIntent` `requestCode=0` Collision & Missing `READ_EXTERNAL_STORAGE` Permission Request
- **Steps to Reproduce**: Inspect `AutoBackupService.android.kt:229`, `WorkoutReminderReceiver.kt:95`, and `KumaWidgetWallpaper.kt` against `AndroidManifest.xml`.
- **Expected vs Actual**: Every `PendingIntent` uses a unique request code; widget wallpaper reads request required storage permissions before accessing `WallpaperManager`. Actually, `AutoBackupService` error notification and `WorkoutReminderReceiver` tap `PendingIntent` both pass request code `0`, risking intent reuse/clobbering; `KumaWidgetWallpaper` accesses `WallpaperManager.drawable` without requesting `READ_EXTERNAL_STORAGE` (`maxSdk=32`), failing silently with `SecurityException` or fallback.
- **Root Cause**: Shared `requestCode = 0` in `AutoBackupService.android.kt:229` & `WorkoutReminderReceiver.kt:95` (`PlatformSoundPlayer` & `RestTimer` `RESUME` also reuse `105` across types); missing runtime storage permission flow in `KumaWidgetWallpaper.kt` / `ThemeAppearance` settings.
- **Blast Radius**: Wrong notification tap navigation when both notifications post; broken live-blur wallpaper tint on glance widgets.
- **Minimal Proposed Fix**: Assign unique constants in a central `NotificationRequestCodes` registry and gate live wallpaper tint on granted storage permission with user prompt / clean fallback.
- **Regression Test**: `BugRegressionAndroidTests.bug008_pendingIntentCollisionsAndWallpaperStoragePermission_requiresAndroidHarness` (`@Ignore`).

### BUG-009 (P1) — PR Recomputation Drops `e1RM`/`Set Vol PR` Records, Ignores Static Baselines, & Leaves `SetLog.isPr` Stale
- **Steps to Reproduce**: Call `PersonalRecordRepository.recomputePersonalRecordsForExercise` with `prMetrics = setOf(WEIGHT, E1RM, SET_VOLUME)` under either `repRangePrs = false` (sets `100kg x 1` and `70kg x 12`) or `repRangePrs = true` (with `Exercise.currentPrWeightKg = 110.0`).
- **Expected vs Actual**: Enabled metric PRs (`e1RM`, `Set Vol PR`) persist accurately, `currentPrWeightKg` baselines are respected, `SetLog.isPr` updates in DB/state, and `ExerciseDetailScreen` shows live PRs. Actually, BOTH unit tests failed (`repRangePrs=false` dropped `Set Vol PR`; `repRangePrs=true` omitted `e1RM PR`/`Set Vol PR`), `sets.isPr` stays stale until manual reload, and `ExerciseDetailScreen.kt:692-778` ignores live PRs and displays `"0 kg"` if `currentPrReps > maxRepsForEstimate`.
- **Root Cause**: `WorkoutRepository.kt:438-450` drops `bestSetVolPr`/`bestE1rmPr` via single `overallBest` fallback (`repRangePrs=false`) and skips non-rep records (`repRangePrs=true`); `ExerciseDetailScreen.kt:692-778` reads static `Exercise` JSON fields and passes over-threshold reps to `OneRepMaxCalculator`.
- **Blast Radius**: Editing/deleting workouts or toggling PR settings corrupts PR badges, profile PR totals, and Exercise Detail displays.
- **Minimal Proposed Fix**: Emit per-metric best PRs independently of `repRangePrs`, reconcile `sets.isPr` inside recompute, and wire `ExerciseDetailScreen` to `PersonalRecordRepository`.
- **Regression Test**: `BugRegressionAndroidTests.bug009_recomputePr_withAllMetricsAndSinglePrMode_mustRetainSetVolumePr`, `bug009_recomputePr_withRepRangePrsTrue_mustPreserveE1rmAndSetIsPrFlag`.

### BUG-010 (P1) — Future Workouts Inflate Current Week Count & Home/Routines Adherence Disagree
- **Steps to Reproduce**: Call `WorkoutWidgetSnapshotCalculator.calculate(...)` with a completed workout dated `+14 days` from `nowEpochMs`, or compare `HomeScreen` vs `RoutinesScreen` weekly progress formulas.
- **Expected vs Actual**: Only workouts within `[startOfWeekMs, weekEndMs)` count toward this week, and Home/Widget/Routines compute consistent weekly targets & adherence. Actually `BugRegressionCommonTests` failed (`expected:<0> but was:<1>` sessions and weekday dot marked complete), while `HomeScreen` counts raw sessions across all programs/schedule events vs `RoutinesScreen` (`:212-226`) counting distinct days inside `activeProgram` only.
- **Root Cause**: `WorkoutWidgetSnapshot.kt:167` & `HomeScreen.kt:270-307` compute `weekEndDate` then filter solely `>= startOfWeekMs` omitting `< endOfWeekMs`; `RoutinesScreen.kt:212-226` uses an incompatible adherence algorithm.
- **Blast Radius**: Any future-dated workout corrupts current week metrics on Home & Widget; users see mismatched `X of Y` numbers across adjacent tabs.
- **Minimal Proposed Fix**: Extract one shared `WeeklyAdherenceCalculator` filtering `[startOfWeekMs, endOfWeekMs)` used identically by Home, Routines, and Glance Widget.
- **Regression Test**: `BugRegressionCommonTests.bug010_weeklyWidgetSnapshot_mustExcludeFutureWorkouts`.

### BUG-011 (P1) — Cross-Screen Volume Discrepancy, 6-Session "Weekly" Chart & Hardcoded `maxReps`
- **Steps to Reproduce**: Toggle `includeWarmupInVolume = true`, `includeDropSetsInVolume = false`, or `bodyweightVolumeMode = BODYWEIGHT_PLUS_ADDED`; inspect Calendar detail card, HealthSync payload, AI snapshot, `MuscleVolumeCalculator`, and `ProgressAnalyticsScreen` `"Weekly Volume & Tonnage"`.
- **Expected vs Actual**: Volume honors `CalculationSettings` everywhere, and the `"Weekly"` chart aggregates by calendar week. Actually `Workout.totalVolumeKg` (used in `WorkoutCalendarSection.kt:1080`, `WorkoutRepository.kt:1365`, `KumaAiToolExecutor.kt:789`) returns `400.0` instead of `600.0`; `ProgressAnalyticsScreen.kt:352-406` renders the last 6 individual workouts instead of weekly totals; `SetLog.estimated1RmEpley` (`SetLog.kt:30`) returns `166.67` for 20 reps while `OneRepMaxCalculator` (`maxReps=10`) returns `0.0` (verified in unit tests).
- **Root Cause**: Multiple inline calculators duplicate volume and e1RM math without accepting `CalculationSettings`; Analytics chart groups raw sessions instead of ISO/calendar weeks.
- **Blast Radius**: Analytics, AI coaching, Health Connect calories/work, Calendar, and Summary show contradictory numbers for identical workouts.
- **Minimal Proposed Fix**: Route all volume/e1RM call sites through `VolumeCalculator.calculateWorkoutVolumeKg` and `OneRepMaxCalculator.calculate(..., calcSettings)`, and aggregate Analytics weekly bars by calendar week.
- **Regression Test**: `BugRegressionCommonTests.bug011_workoutTotalVolumeKg_mustMatchVolumeCalculatorSettings`, `bug011_setLogEstimated1Rm_mustMatchConfiguredMaxRepsThreshold`.

### BUG-012 (P1) — Hardcoded Year `2026`, English Date/`"kg"` Strings & CSV Exports `.csv.json` (1 of 6)
- **Steps to Reproduce**: Call `StrengthLevelEvaluator.extractBirthYear("2022-05-01")` or `ProgressionAdvisor.advise(...)` (imperial unit user); inspect PR/DB date formatting; execute `Export Workouts CSV` on `com.bearbones.kumalift.qa`.
- **Expected vs Actual**: Birth-year bounds resolve live year, advice respects selected `WeightUnit`, dates honor Indonesian/DateFormat settings, and CSV export outputs proper `.csv` files cleanly. Actually `StrengthLevelEvaluator` rejected `2022` (`currentYear=2026` hardcoded), `ProgressionAdvisor.advise` baked `" kg"` into `messageEn`/`messageId`, `KumaDatabaseRepository.formatDateEpoch` hardcodes `"Today"`/`"Jan..Dec"`, and live `.qa` CSV export created **`kumalift_workouts_1796965608086.csv.json`** (`1125 B`, header `id,title,...`, discarding 5 of 6 generated CSVs) while displaying toast `"File cadangan berhasil disimpan."`.
- **Root Cause**: `StrengthLevelEvaluator.kt:26,41` hardcodes `2026`; `ProgressionAdvisor.kt:25,37,49,61` & `WorkoutPlanShare.kt` interpolate `"kg"`; `KumaDatabaseRepository.kt:296-303` omits locale; `DataSettingsPage` / `DataFilePicker` appends `.json` and writes only `workouts.csv`.
- **Blast Radius**: Strength level math breaks starting Jan 2027; Indonesian/LB users see mixed English/`kg`; CSV users lose routine/exercise/PR tables and get broken `.csv.json` extensions.
- **Minimal Proposed Fix**: Inject current year from clock, format units via `WeightUnit`, route date formatting via localized formatter, and export either zipped CSV bundle or `.csv` MIME/extension with dedicated toast.
- **Regression Test**: `BugRegressionCommonTests.bug012_progressionAdvice_mustNotHardcodeKgUnitString`, `bug012_strengthLevelEvaluator_defaultCurrentYearMustWorkPast2026`.

### BUG-013 (P1) — Wall-Clock Rest Timer Drift, Frozen Header (`+30s`), & Manual Input Clobber
- **Steps to Reproduce**: Start `"Plank · 00:15"` Floating Timer on device and tap `+30s`; separately test manual time editor (`00:15`) in SETUP; analyze `RestTimer.kt:123,145` clock source.
- **Expected vs Actual**: Timer tracks monotonic elapsed time across NTP/TZ shifts; `+30s` refreshes pill header and notifications to `"Plank · 00:45"`; manual typing stays stable. On `vivo 2019` (`wd_running.xml`) and in unit test (`BugRegressionCommonTests`), tapping `+30s` kept header & notification text frozen at `"Plank · 00:15"` even past expiry (`-02:12` overtime); `remember(configuredSeconds)` (`FloatingTimerOverlay.kt:556-557`) overrides edited digits when state syncs; `RestTimer` uses mutable `currentEpochMillis()`.
- **Root Cause**: `RestTimer.startInternal` bakes initial formatted duration into `exerciseName`; `RestTimer.kt:123,145` uses wall clock instead of `elapsedRealtime`; `FloatingTimerOverlay.kt:556-557` keys text state directly on `configuredSeconds`.
- **Blast Radius**: Wrong timer labels after `+30s`/`-15s`, frustrating manual duration typing, and timer jumps on timezone change.
- **Minimal Proposed Fix**: Store activity name separately from duration or rebuild title on duration update, compute countdown delta via monotonic `SystemClock.elapsedRealtime()`, and keep manual draft text unkeyed until commit.
- **Regression Test**: `BugRegressionCommonTests.bug013_restTimerAddTime_mustRefreshHeaderDurationLabel`.

### BUG-014 (P1) — Notification Channel Downgrade, `ongoingWorkout` Masking, & Sound Preview Bypass
- **Steps to Reproduce**: Trigger rest timer completion on Vivo Android 12 in `VIBRATE` / `SILENT` profile and inspect `dumpsys notification --noredact`; toggle `ongoingWorkout` OFF while `restTimerAlert` is ON; preview sound chips in `SILENT` profile.
- **Expected vs Actual**: Timer alert uses high/default visibility honoring lockscreen visibility, `ongoingWorkout` toggle controls foreground ongoing notification independently, and sound previews obey `SoundPolicy`. Actually `dumpsys notification` showed `channel=rest_timer_alert_silent_v2`, `naturalImportance=2` (`LOW`), `mLockscreenVisibility=-1000`, `fullscreenIntent=null`; `RestTimer.android.kt:247,269,304,424` masks `ongoingWorkout=false` whenever `restTimerAlert=true`; `SoundManager.preview*` plays loudly even in `SILENT`/`SILENT_VIBRATE` modes; `POST_NOTIFICATIONS` / `SCHEDULE_EXACT_ALARM` Settings warnings hide behind wrong parent toggle (`workoutReminders`).
- **Root Cause**: Combined `ongoingWorkout || restTimerAlert` condition in `RestTimer.android.kt`; `SoundManager` skips `SoundPolicy`; `SettingsScreen.kt:1951-1974` nests warnings under Reminder toggle.
- **Blast Radius**: Silent notifications suppressed on lockscreen, disabled ongoing notification still appearing, unexpected audio bursts in silent mode, and hidden missing-permission warnings.
- **Minimal Proposed Fix**: Decouple FGS `ongoingWorkout` from `restTimerAlert`, route `preview*` through `SoundPolicy`, and hoist permission warning banners to top of Notification Settings.
- **Regression Test**: `BugRegressionAndroidTests.bug014_notificationChannelAndSoundPolicy_requiresAndroidContext` (`@Ignore`).

### BUG-015 (P1) — Unwired Settings Controls, Locked `birthYear`, Missing `SATURDAY`, & Health Sync Bypass
- **Steps to Reproduce**: Inspect `WORKOUTS`, `UNITS`, `PROFILE`, and `HEALTH` settings behavior (`SettingsScreen.kt`, `HealthBodyMetricsSyncHelper.kt`).
- **Expected vs Actual**: Every visible toggle/selector affects behavior cleanly, `birthYear` can be updated, `SATURDAY` is selectable, and Health sync respects OFF toggles. Actually, `logging.plateCalculatorEnabled`, `logging.smartSupersetScrolling`, and `units.distanceUnit` have zero runtime behavior reads; `logging.soundAlerts` is duplicated on two Settings pages (`"Sound & Vibration"` vs `"In-App Audio Feedback"`); `SettingsScreen.kt:751-754` passes `explicitBirthYear = current.profile.birthYear` locking changes; `FirstDayOfWeek.SATURDAY` is omitted from UI; `HealthBodyMetricsSyncHelper.kt:110-168` executes `Sync Now` & startup auto-sync whenever `bodyweightKg == null || heightCm == null` even with `healthEnabled=false` & `syncBodyMetrics=false`.
- **Root Cause**: Unwired settings flags left from earlier UI additions; wrong `explicitBirthYear` arg in `PROFILE`; missing `SATURDAY` chip; unguarded `||` condition in `wantsAutoSync` and missing toggle check in `executeSync()`.
- **Blast Radius**: Users flip toggles expecting calculator/superset/distance/privacy control with no effect; Health Connect data gets read silently while toggled OFF; `birthYear` edits silently revert.
- **Minimal Proposed Fix**: Wire `plateCalculatorEnabled`, `smartSupersetScrolling`, & `distanceUnit` (or remove dead toggles), pass `null` for `explicitBirthYear` when birthday string changes, add `SATURDAY` option, and enforce `healthEnabled && syncBodyMetrics` strictly.
- **Regression Test**: `BugRegressionCommonTests.bug015_deadSettingsAndHealthSyncBypass_requiresUiHarness` (`@Ignore`).

### BUG-016 (P1) — Stale Midnight/TZ Cache in Routines & Analytics + Future Muscle Volume Leak
- **Steps to Reproduce**: Keep app open across midnight or timezone shift on `RoutinesScreen` or `ProgressAnalyticsScreen`; call `MuscleVolumeCalculator.calculateWeeklyVolume` with a future workout (`nowMs + 7d`).
- **Expected vs Actual**: Active weekday, 72h recovery, and analytics time cutoffs refresh dynamically, and muscle volume ignores future sessions. Actually `BugRegressionCommonTests` verified future workout `w_mv_future` inflated `CHEST` weekly sets (`AssertionError`), while `RoutinesScreen.kt:196,283` and `ProgressAnalyticsScreen.kt:123` cache `tz`, `todayDayOfWeek`, and `cutoffEpochMs` inside unkeyed `remember {}`.
- **Root Cause**: Missing `<= currentEpochMs` check in `MuscleVolumeCalculator.kt:13` and unkeyed `remember {}` date captures in UI screens.
- **Blast Radius**: Stale "Today" indicators and analytics windows after midnight or flight timezone change; future-logged workouts skew muscle set landmarks.
- **Minimal Proposed Fix**: Add `<= currentEpochMs` filter in `MuscleVolumeCalculator` and key UI date remembers on a lifecycle/midnight ticker or local date state.
- **Regression Test**: `BugRegressionCommonTests.bug016_muscleVolumeCalculator_mustExcludeFutureWorkouts`.

### BUG-017 (P1) — Process Death Drops Unsaved Media/File State, AI Tasks, Modals, & Selection Context
- **Steps to Reproduce**: Audit process-kill recovery across `AndroidCameraGalleryHelper.pendingCameraFile`, `DataFilePicker.pendingContent`/`pendingBytes`, `ProgressPhotosScreen.pendingNewPhotoPath`, `KumaAiAgentService`, `MessageBubble.draftField`, `StrengthProfileDialog`, and `RoutinesScreen.selectedRoutineForDetail`.
- **Expected vs Actual**: Activity/process recreation preserves active camera output URI, pending export intent payload, active routine selection, and chat drafts cleanly without leaking temp files. *(Note: `Export CSV` under `always_finish_activities=1` succeeded on `.qa` ONLY because single-process Activity recreation kept companion object memory alive; full LMK process death clears all fields listed above and orphans `ProgressPhotos` JPEGs.)*
- **Root Cause**: Transient companion-object and local `remember {}` state instead of `rememberSaveable` / persisted draft/pending state tables.
- **Blast Radius**: Low-memory cameras or long backgrounding lose captured workout/progress photos, orphan media files on disk, lose AI message drafts, and navigate users back to empty list state.
- **Minimal Proposed Fix**: Persist pending camera/photo paths & drafts in `SavedStateHandle`/`rememberSaveable` (or DB draft table for AI) with orphan cleanup on cancel/startup.
- **Regression Test**: `BugRegressionAndroidTests.bug017_inMemoryMediaAndNavigationState_requiresProcessDeathInstrumentation` (`@Ignore`).

### BUG-018 (P2) — Double Height Unit `"Height (cm) (in)"` & Wrong Validation Error Hint
- **Steps to Reproduce**: Open `Profile` settings (`SettingsScreen.kt:955`) or `Me > Edit Profile` (`MeScreen.kt:1576`) when `bodyMeasurementUnit == IN` (or `CM`), and submit an invalid height input (`:967`).
- **Expected vs Actual**: Field renders `"Height (in)"` / `"Height (cm)"` cleanly and shows height validation error. Actually renders `"Height (cm) (in)"` (`"Tinggi Badan (cm) (in)"` in ID) because `EnStrings.bodyHeightMeasureLabel` / `IdStrings.bodyHeightMeasureLabel` already embeds `"(cm)"`, and `SettingsScreen.kt:967` prints `s.enterValidWeightHint` on height error.
- **Root Cause**: Duplicate unit suffix appended in `SettingsScreen.kt:955` & `MeScreen.kt:1576` over already-unit-suffixed `bodyHeightMeasureLabel`, plus shared `measureValidationError` boolean displaying weight string only.
- **Blast Radius**: Confusing body measurement labels when users switch between CM and IN, plus misleading validation hint.
- **Minimal Proposed Fix**: Remove `"(cm)"` from `bodyHeightMeasureLabel` strings (append dynamic unit once) and track height vs weight validation errors separately.
- **Regression Test**: `BugRegressionCommonTests.bug018_heightLabelAndValidationHint_requiresComposeUiTest` (`@Ignore`).

### BUG-019 (P2) — Android 12 Liquid Glass Blur Fallback, Touch Targets `<48dp`, `NAF` Icons & Surface Hardcode
- **Steps to Reproduce**: Inspect `GlassNavBar` / `FloatingTimerOverlay` on `vivo 2019` (Android 12 / API 31) via `uiautomator dump` (`qa_timer_sheet.xml`, `qa_after_kill.xml`, `qa_profile.xml`) and inspect `SettingsScreen.kt:3199`.
- **Expected vs Actual**: Action controls meet `>=48dp` minimum touch targets with TalkBack `contentDescription`, presets fit without clipping, and themed backgrounds respect Theme tokens. Actually:
  - Running `FloatingTimerOverlay` (`320dpi` = `2x`) renders `+30s` at `[513,1270][592,1366]` (`39.5dp` width) and `-15s` at `[428,1270][513,1366]` (`42.5dp` width);
  - Setup `-`/`+` buttons (`[380,942][474,1038]`, `[582,942][678,1038]`) have empty `text` & `content-desc` (`NAF`);
  - Preset `"Custom"` right-edge text (`[643,1062][664,1082]`) shrinks to `21px` width;
  - `MeScreen` `"Measures"` row clips to `4px` at bottom rest (`[32,1404][36,1434]`);
  - `SettingsScreen.kt:3199` hardcodes `KumaColors.CanvasLowest`; Android 12 (`API 31 < 33`) disables Haze blur & AGSL refraction on `GlassNavBar` (verified visually in user recording & `LiquidGlass.android.kt`).
- **Root Cause**: Narrow horizontal spacing/paddings in `FloatingTimerOverlay`, missing `contentDescription`, hardcoded dark color in `WidgetAppearanceSettingsPage`, and API 33+ guard in `LiquidGlass.android.kt`.
- **Blast Radius**: Accessibility failures, mis-taps on `+30s`/`-15s`, clipped `"Custom"` preset on `360dp` phones, and flat navbar fallback on Android 12.
- **Minimal Proposed Fix**: Enforce `minWidth = 48.dp` & `contentDescription` on timer controls, wrap presets in horizontally scrollable row/`FlowRow`, replace `KumaColors.CanvasLowest` with theme surface, and tune Android 12 fallback contrast.
- **Regression Test**: `BugRegressionAndroidTests.bug019_android12BlurAndTouchTargets_requiresUiHarness` (`@Ignore`).

### BUG-020 (P2) — Unnecessary Midnight Widget Worker, Confusing Settings Copy & Misnamed `"Account"` Row
- **Steps to Reproduce**: Fresh-install `com.bearbones.kumalift.qa` with zero pinned home-screen widgets and inspect `dumpsys jobscheduler`; inspect `Settings` main list, `WIDGET` vs `EXPORT_IMPORT`, and CSV toast.
- **Expected vs Actual**: `KumaWidgetMidnightWorker` only schedules when at least one widget ID is active; `"Account"` label matches lock/username scope; `"Last Backup"` appears once; `"Run Backup Now"` subtitle reflects configured folder; CSV export saves `.csv` with accurate toast. Actually, `dumpsys jobscheduler` confirmed active midnight job `#u0a203/9` (`SystemJobService`, `+11h57m48s`) despite `0` pinned widgets; `"Account"` row uses Lock icon for Username-only screen; `"Last Backup"` appears twice; `Run Backup Now` subtitle reads `"No folder selected yet"` wrongly; CSV export displays `"File cadangan berhasil disimpan."` while outputting `.csv.json`.
- **Root Cause**: Unconditional `scheduleWidgetMidnightRefresh()` in `KumaApplication.onCreate`, outdated strings in `SettingsScreen.kt`, and shared JSON toast/extension flow in `DataSettingsPage`.
- **Blast Radius**: Minor unnecessary midnight wakeup across every non-widget install and confusing settings UX.
- **Minimal Proposed Fix**: Gate `KumaWidgetMidnightWorker` on `AppWidgetManager.getAppWidgetIds(...).isNotEmpty()` and clean up Settings labels/CSV save helper.
- **Regression Test**: `BugRegressionAndroidTests.bug020_midnightWorkerAndCsvFilenameBug_requiresAndroidHarness` (`@Ignore`).

---

## 4. NOT REPRODUCED / UNVERIFIED Notes
- **`always_finish_activities = 1` CSV Picker Crash**: Tested live on `.qa` (`settings put global always_finish_activities 1`, `Export Workouts CSV` -> system `SAVE`). Did **not** crash because MainActivity recreation stayed inside the same live OS process (`pendingContent` singleton survived); remains a **Confirmed Defect (`BUG-017`) under OS process death** across camera/file-picker return.
- **`DataBackupManager.csvCell` Formula Injection**: Tested statically & verified live header quotes/neutralization (`PASS`).
- **`AudioManager` System Volume Mutation**: Checked `dumpsys audio` before/during/after timer expiry on `.qa` (`PASS` — zero app volume adjustments).
- **UNVERIFIED (Hardware/Environment Limits)**: Live Health Connect APK record sync, physical Wear OS/BLE heart-rate pairing, interactive stock Vivo launcher Glance widget pin, physical device reboot mid-workout, API 33+ runtime `POST_NOTIFICATIONS` revocation dialog, live paid Gemini API call, and historical APK upgrade migration.
