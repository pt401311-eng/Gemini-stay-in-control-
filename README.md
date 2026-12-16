# Budha

**It's your buddy for habit tracking** — rewritten as a modern, offline-first native Android application built with Kotlin, Jetpack Compose, and Material 3.

## Features

- **Today Dashboard**: Daily progress ring, friendly buddy encouragement, interactive 7-day strip, category filters, and time-of-day grouped habits (Morning, Afternoon, Evening, Anytime) with one-tap check-ins, target counters, haptics, and Undo snackbars.
- **Habits Library**: Create and edit habits with custom categories, icons, weekday schedules, check-in vs. target-count goals, quick starter ideas, search, and archive/restore without losing history.
- **Insights & Progress**: Best active streak, 30-day completion rate, animated 7-day bar chart, 8-week consistency heatmap, per-habit leaderboard, and milestone badges.
- **Habit Detail**: Interactive 28-day history grid to log or adjust past check-ins.
- **Modern Android Polish**:
  - Edge-to-edge UI (`enableEdgeToEdge()`) with safe insets
  - Adaptive navigation (`NavigationBar` on phones, `NavigationRail` on tablets/foldables)
  - Material You Dynamic Color (Android 12+) plus Light/Dark/System themes
  - Predictive Back navigation (`enableOnBackInvokedCallback="true"`)
  - Daily Reminder Notifications with `TimePicker` and runtime `POST_NOTIFICATIONS` permission flow (Android 13+)
  - App Shortcuts (long-press launcher icon to jump to *New Habit* or *Today*)
  - Private on-device storage with Room (SQLite) & DataStore Preferences
  - JSON Backup Export & Import via Android Storage Access Framework (zero storage permissions)
