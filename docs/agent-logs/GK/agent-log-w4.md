# Agent Log – Week 4 (11/29 – 12/04)

- Name / Student ID: Geon Kim / 21102035
- Model(s) used: Gemini in Android Studio (Agent Mode)
- My changes to the team's Agent Tools this week: None.

---

## 1. Firebase Authentication & Cloud Sync

**Goal**
Implement user sign-up/login flow and synchronize alarm data securely with Firestore, isolating databases per user.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | Firebase Auth & UI | "Implement SignUpActivity and AuthActivity using Firebase Authentication with input validations." | Explicitly requesting input validation (password length, email pattern) resulted in a robust authentication flow. |
| 2 | Firestore SyncRepository | "Create a SyncRepository to merge guest alarms into the user's account upon login and save data to Firestore." | Using `SetOptions.merge()` and generating a unique `syncId` for each alarm prevented duplicate data entries during synchronization. |

---

## 2. Alarm Scheduling Engine & Foreground Service

**Goal**
Build a reliable alarm engine that schedules exact alarms, survives device reboots, and rings effectively even on the lock screen.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | AlarmManager & Receivers | "Implement AlarmScheduler using setAlarmClock and handle triggers in AlarmReceiver and BootReceiver." | Specifying `setAlarmClock` and `USE_EXACT_ALARM` permission ensured the system prioritized the alarm execution on time. |
| 2 | Ringing Foreground Service | "Create AlarmRingService as a foreground service to play ExoPlayer audio and show a full-screen intent." | Isolating the audio playback inside a Foreground Service with a WakeLock prevented the alarm from being interrupted by activity transitions. |

---

## 3. Real-time Statistics & App Settings

**Goal**
Calculate real user statistics (streaks, average time) from WakeRecords and apply persistent, account-isolated settings.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | Stats Calculation | "Write a pure Kotlin StatsCalculator to compute streak days, average wake-up time, and snooze rate from WakeRecords." | Decoupling the calculation logic from Android dependencies allowed me to write and pass comprehensive JUnit tests easily. |
| 2 | Permissions & Settings | "Create PermissionSetupActivity to request necessary permissions and connect SettingsActivity to save configs." | Grouping all runtime permissions (Notifications, Overlays, Exact Alarms) into one onboarding screen improved the user experience significantly. |
