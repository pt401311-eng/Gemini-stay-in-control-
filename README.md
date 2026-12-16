# LIFE OF MONK

A calm, minimalist, 100% offline-first personal life-management Android app built with Kotlin, Jetpack Compose, Material 3, Room (SQLite), and DataStore — zero login, zero cloud dependency.

## Aesthetic & Monk View
- High-contrast **Dark Slate/Charcoal** and **Warm Stone/Off-White** surfaces with one calm muted jade accent (`#2E5E56` / `#78AFA5`).
- Crisp typography pairing **Inter** with **JetBrains Mono** for tabular timers, streaks, and scores.
- Prominent **Monk View** toggle in the header that hides secondary panels and displays only:
  1. Today's **1 Sacred Task**
  2. Active **Focus / Box-Breathing Timer**
  3. **Core Daily Check-ins** (habits & health essentials)
  4. **Daily Monk Score (0–100)**

## 5 Domains
1. **Sanctuary (Home)** — 1 Sacred Task, Quick Capture (Tasks / Habits / Notes), Secondary Tasks, Daily Monk Score (0–100) with transparent breakdown, and Close Day Ritual.
2. **Discipline** — Daily/weekly habits with 7-day history strips and streaks, plus Impulse Control trackers with a calm **Pause & Reset Protocol** (*Stress, Boredom, Fatigue, Environment, Other*).
3. **Body** — Fast one-tap Water (`+250ml` / `+500ml`), Workout/Walk logger, Sleep (hours & quality), Body Measurements over time, and built-in **Box 4-4-4-4** & **Calming 4-7-8** Breathing Timers.
4. **Mind** — Focus & Reading Timer linked to active Books/Courses or Skills, logged hours, and searchable Notes.
5. **Path** — Habit-linked Goals (`30 Days`, `90 Days`, `1 Year`), Wins/Milestones log, and Weekly Self-Assessment check-in.

## Data Vault
- Stored privately on-device using Room SQLite + DataStore Preferences.
- Export / Import full JSON backups, switch themes (`Dark`, `Stone`, `System`), edit daily Monk Score targets, load starter data, or clear the vault.

## Build & Download APK via GitHub
Every push to `main` (or manual run in the **Actions** tab) triggers **Build LIFE OF MONK APK** and uploads `LifeOfMonk-debug-apk` for direct download and installation on Android.
