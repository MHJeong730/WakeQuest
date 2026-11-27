# Agent Log – Week 3 (11/22 – 11/28)

- Name / Student ID: Geon Kim / 21102035
- Model(s) used: Gemini in Android Studio (Agent Mode)
- My changes to the team's Agent Tools this week: None.

---

## 1. ViewBinding Finalization & PR Review Reflection

**Goal**
Eliminate all legacy `findViewById` references across the remaining UI files to strictly follow the team's ViewBinding convention, and reflect PR code review feedback.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | Complete ViewBinding Migration | "Replace all remaining legacy findViewById calls with ViewBinding across 8 files as documented in the migration status report." | Specifying the exact 8 files (including Adapters) based on the team's Markdown report ensured 100% migration without leaving any legacy code behind. |
| 2 | Address PR Feedback | "Apply PR review feedback on coroutine lifecycle scopes, media player release onStop, and handler memory leaks." | Explicitly pointing out Android lifecycle components (`onPause`/`onStop`) allowed the model to correctly inject cleanup codes like `removeCallbacksAndMessages`. |

---

## 2. Stats UI Layout & Dark Mode Implementation

**Goal**
Design the final Statistics (Stats) screen layout for weekly records and implement a system-aware Dark Mode with a functional in-app toggle switch.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | Stats UI & Navigation | "Implement Stats UI layout and navigation using MaterialCardView and connect it with the bottom navigation bar." | Supplying clear layout requirements (streak cards, weekly chips) helped generate a consistent UI structure ready for DB data binding. |
| 2 | System Window Insets | "Add `fitsSystemWindows=true` across activities to prevent status bar and notch overlap issues." | Addressing specific layout XML properties solved the visual bug where toolbars were obscured by the device's status bar. |
| 3 | Dark Mode Toggle | "Implement Dark Mode color palette in `values-night` and a functional toggle switch in Settings using `AppCompatDelegate` and `SharedPreferences`." | Directing the model to use both `values-night/colors.xml` and `SharedPreferences` ensured that the dark mode state persists gracefully across app restarts. |
