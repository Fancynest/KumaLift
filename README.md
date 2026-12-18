<p align="center">
  <img src="assets/icon/kumalift-logo-horizontal.svg" alt="KumaLift" width="260" />
</p>

<p align="center">
  <strong>Minimalist, Local-First Strength Training Logger</strong><br />
  Built with Kotlin & Compose Multiplatform for Android and iOS.
</p>

---

## Fitur Utama

- **Workout Logger & Rest Timer** — Catat set latihan (*Normal, Warmup, Drop, Failure*), hitung pelat barbel otomatis, estimasi 1RM, dan *rest timer* dengan notifikasi.
- **Exercise Library** — 1.324+ latihan lengkap dengan animasi demonstrasi, panduan langkah demi langkah (ID/EN), serta dukungan latihan kustom.
- **Routines & Schedule** — Susun rutinitas latihan, atur jadwal mingguan, dan bagikan atau impor rencana latihan dengan cepat via QR Code.
- **Progress & Analytics** — Pantau grafik 1RM, volume latihan, *heatmap* pemulihan otot, *Personal Records (PR)*, *Progress Photos*, dan kartu statistik latihan (*Share Card*).
- **Kuma AI Coach (Opsional)** — Asisten latihan berbasis Gemini AI (menggunakan API key pribadi yang tersimpan aman di perangkat).
- **100% Local-First** — Semua data tersimpan lokal di perangkat, lengkap dengan fitur backup (JSON, CSV, dan terenkripsi) serta sinkronisasi Health Connect & Wear OS.

---

## Tampilan Aplikasi

| Home Dashboard | Active Workout & Timer | Workout Summary |
| :---: | :---: | :---: |
| <img src="documentation/screenshots/original/01_home_dashboard.png" width="220" alt="Home Dashboard" /> | <img src="documentation/screenshots/original/08_active_workout_with_timer.png" width="220" alt="Active Workout Logger" /> | <img src="documentation/screenshots/original/12_workout_finish_summary.png" width="220" alt="Workout Summary" /> |

| Routines & Programs | Exercise Library | Exercise Detail |
| :---: | :---: | :---: |
| <img src="documentation/screenshots/original/04_routines_list.png" width="220" alt="Routines" /> | <img src="documentation/screenshots/original/05_exercise_catalog.png" width="220" alt="Exercise Library" /> | <img src="documentation/screenshots/original/06_exercise_detail.png" width="220" alt="Exercise Detail" /> |

| Progress Analytics | Profile & Measures | Backup Management |
| :---: | :---: | :---: |
| <img src="documentation/screenshots/original/13_progress_analytics.png" width="220" alt="Progress Analytics" /> | <img src="documentation/screenshots/original/14_profile_dashboard.png" width="220" alt="Profile Dashboard" /> | <img src="documentation/screenshots/original/19_backup_management.png" width="220" alt="Backup Management" /> |

| Kuma AI Coach | Settings | About & Brand |
| :---: | :---: | :---: |
| <img src="documentation/screenshots/original/20_kuma_ai.png" width="220" alt="Kuma AI Coach" /> | <img src="documentation/screenshots/original/16_settings_main.png" width="220" alt="Settings" /> | <img src="documentation/screenshots/original/21_about_kumalift.png" width="220" alt="About KumaLift" /> |

---

## Tech Stack

- **UI:** Compose Multiplatform (Kotlin)
- **Database:** SQLDelight (SQLite lokal)
- **Target Platform:** Android (Min SDK 26) & iOS

---

## Atribusi Media

- Data teks latihan bersumber dari [exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset) (MIT License).
- Gambar dan animasi latihan merupakan hak cipta **Gym visual** (https://gymvisual.com/).

## Motion
When touching any interactive UI element (new or existing), apply `KumaMotion` tokens using this decision framework instead of ad hoc values:
- Press feedback (anything tapped): instant, `DurationMicro`, scale ~0.97, no easing delay.
- Entrance/response: `EaseOut`.
- Exit: `EaseIn`, shorter than its own entrance, and reuse gesture direction if dismissed by swipe.
- 2+ similar items animating together: stagger by `StaggerStepMs` (cap `StaggerMaxItems`).
- Continuous drag-follow (reorder, swipe-to-delete): `SpringDrag` + `animateItem` / `animateContentSize` for anything else shifting as a result.
- One-shot tap response (not drag): Duration token + easing, not spring (`SpringSnappy` only for a deliberate small-overshoot moment like a checkmark pop).
- Numbers: roll/count-up only for computed stats the user didn't just type (totals, PR deltas, streaks) — never for direct stepper/keyboard input, never for a live countdown.
- Ambient ("ring is running/breathing" with no clear trigger): `EaseInOut`, `DurationAmbientLoop` — rare, don't default to this.
- Always skip/shortcut to end state when `appearance.reduceMotion` is on.
Apply this per-component as you work on it. Do not do a separate repo-wide motion audit pass unless explicitly asked.
