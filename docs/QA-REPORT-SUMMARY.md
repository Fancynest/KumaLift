# KumaLift Phase 1 QA Report Summary

**Overall Coverage**: 15 / 15 inventory domains (`100%` audited via `.qa` device, read-only real device dumps, unit tests, and source inspection; 6 sub-scenarios hardware/OS-blocked and marked `UNVERIFIED` in `docs/QA-CHECKLIST.md`).
**Confirmed Counts**: **8 P0** (Critical / Data Loss / Security / Crash), **9 P1** (Wrong Behavior), **3 P2** (Polish / UX) = **20 Bugs Total**.

| Bug ID | Area | Sev | Status | One-Line Description |
|---|---|---|---|---|
| `BUG-001` | Performance / Init | P0 | Open | Cold launch & theme recreate block Main thread up to `~6.33s` (`StrictMode`), causing `7.4s` cold starts & `31.76%` jank |
| `BUG-002` | Database / Schema | P0 | Open | `PRAGMA foreign_keys` never enabled (`OFF`), zero `.sqm` migrations (`v1`), ad-hoc `migrateIfNeeded` swallows DDL errors |
| `BUG-003` | Security / Backup | P0 | Open | Auto-backup writes plaintext `KLBK` (`password=null`), `pinHash` & `safety_snapshots` unencrypted, missing `dataExtractionRules` |
| `BUG-004` | Privacy / Data Wipe | P0 | Open | `"Delete All Data"` fails to wipe `kumalift_ai_secrets` Gemini key, `kumalift_reminders` prefs, or `custom_sounds/` files |
| `BUG-005` | Training Programs | P0 | Open | `KumaDatabaseRepository.parseActiveDays`/`formatActiveDays` truncate `.take(3)`, corrupting 4-7 day splits on save/load |
| `BUG-006` | AI Network Security | P0 | Open | `fetch_web_page` permits unfiltered SSRF (`http`/`https`, private IPs) and unbounded `body.string()` reads into RAM |
| `BUG-007` | Rest Timer Lifecycle | P0 | Open | Process death (`am crash`) destroys active timer UI while `ACTION_REST_TIMER_EXPIRED` alarm stays armed; exact-alarm revoke kills app |
| `BUG-008` | PendingIntent / Perms | P0 | Open | `PendingIntent` `requestCode=0` collision (`AutoBackup` vs `ReminderReceiver`); `KumaWidgetWallpaper` lacks `READ_EXTERNAL_STORAGE` grant |
| `BUG-009` | Personal Records | P1 | Open | PR recompute drops `e1RM`/`Set Vol PR` records & static baselines, leaves `SetLog.isPr` stale; `ExerciseDetail` renders `"0 kg"` |
| `BUG-010` | Weekly Adherence | P1 | Open | Home/Widget count future workouts (`>= startOfWeekMs`, no upper bound) & disagree with `RoutinesScreen` day/program math |
| `BUG-011` | Volume & 1RM Metrics | P1 | Open | `Workout.totalVolumeKg` & `MuscleVolumeCalculator` ignore warmup/drop/BW settings; `"Weekly"` chart plots 6 sessions; `maxReps` mismatch |
| `BUG-012` | Localization & CSV | P1 | Open | `StrengthLevelEvaluator` hardcodes `2026`, PR/DB dates & `ProgressionAdvisor` hardcode English/`"kg"`, CSV saves `.csv.json` (1 of 6) |
| `BUG-013` | Timer UX & Clock | P1 | Open | Wall-clock timer warps on clock shifts; `+30s` leaves notification & header frozen at `"00:15"`; manual input clobbered |
| `BUG-014` | Notifications & Audio | P1 | Open | Vivo alert channel downgrades to `importance=2`, `mLockscreenVisibility=-1000`, `ongoingWorkout` OFF masked by `restTimerAlert`; preview bypass |
| `BUG-015` | Settings & Health Sync | P1 | Open | `plateCalculatorEnabled`/`smartSupersetScrolling`/`distanceUnit` unwired; `birthYear` locked; `SATURDAY` missing; HC sync ignores OFF toggles |
| `BUG-016` | Midnight / Timezone | P1 | Open | `RoutinesScreen` & `ProgressAnalyticsScreen` cache dates via `remember {}` stale across midnight/TZ; muscle volume accepts future workouts |
| `BUG-017` | Process Death State | P1 | Open | Camera temp paths, file picker bytes, `ProgressPhotos` paths (orphans JPEG), active AI job, drafts, and routine detail lost on kill |
| `BUG-018` | Forms & Validation UI | P2 | Open | Body height inputs render double unit `"Height (cm) (in)"` and display weight validation hint on invalid height |
| `BUG-019` | Touch Targets & API 31 | P2 | Open | Android 12 disables `GlassNavBar` blur; `FloatingTimerOverlay` `<48dp` buttons (`+30s` `39.5dp`) & `NAF` icons; hardcoded surface |
| `BUG-020` | Worker & Label Polish | P2 | Open | `KumaWidgetMidnightWorker` scheduled with 0 widgets pinned; `"Account"` lock label, duplicate `"Last Backup"`, CSV backup toast |

## Top 5 Risks
1. **Unencrypted Backups & Incomplete Data Wipe (`BUG-003`, `BUG-004`)**: User's Gemini BYOK API key (`kumalift_ai_secrets`) and custom files survive `"Delete All Data"`, while scheduled local backups write plaintext JSON (`pinHash` included) to shared external storage.
2. **Main-Thread Cold-Start Stall (`BUG-001`) & Schema Fragility (`BUG-002`)**: `~6.33s` synchronous main-thread disk I/O causes `7.4s` cold starts, ANR risk on slower devices/theme switches, and disabled SQLite foreign-key enforcement (`v1`, 0 `.sqm`).
3. **Silent Schedule Data Truncation (`BUG-005`)**: Any 4–7 day `TrainingProgram` silently loses days 4–7 (`take(3)`) upon database round-trip.
4. **Ghost Rest Timers & Killed Alarms (`BUG-007`, `BUG-013`)**: App process kill strips all visible/cancelable timer UI while `AlarmManager` remains armed until timeout; revoking exact alarm kills app process.
5. **Cross-Screen Metric & PR Divergence (`BUG-009`, `BUG-010`, `BUG-011`)**: Users get conflicting weekly goal counts, volumes, and erased `e1RM`/`Set Vol PR` records across Home, Routines, Analytics, Progress, AI, and Exercise Detail.
