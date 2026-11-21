# WakeQuest — Second Work-In-Progress (WIP) Status Report

**Project Title:** WakeQuest ("The alarm that stops only when you move")  
**Platform:** Android 15+ (API 35+), Kotlin, Material 3  
**Team Members:** Geon Kim (GK), Jeong Minhee (JM), Mingyeong Kim (MK)  
**Date:** November 2026  

---

## 1. Implemented Technical Components (Updates Since 1st WIP Meeting)

### Geon Kim (GK)
- **Custom Ringtone Search & API Integration:** Integrated iTunes Search API via Retrofit to allow users to search online tracks and preview audio samples.
- **Media3 ExoPlayer & Audio Focus:** Implemented ExoPlayer audio playback with automatic audio focus handling to pause background apps (e.g., Spotify, YouTube) during ringtone preview.
- **ViewBinding Architecture Migration:** Fully migrated core activities (`MainActivity`, `NewAlarmActivity`, `SearchRingtoneActivity`, etc.) from legacy `findViewById` to type-safe ViewBinding.
- **UI/UX Polish & Bug Fixes:** Resolved FAB and BottomNavigation layout overlaps using `ConstraintLayout` constraints, fixed text truncation using marquee effects, and polished Activity result contracts for smooth data passing.

### Jeong Minhee (JM)
- **Room Database Integration:** Finalized Room database schema, entities (`Alarm.kt`), and DAO operations for persistent alarm storage.
- **Alarm Scheduling Core:** Implemented background alarm scheduling structure and core ringing triggers.

### Mingyeong Kim (MK)
- **Light Sensor Mission:** Implemented `LightDetector` and `LightMissionExecutionActivity` utilizing the device ambient light sensor to complete wake-up missions.

---

## 2. Ongoing Issues & Discussion Topics

### Geon Kim (GK)
1. **Audio Preview Lifecycle Management:** Ensuring ExoPlayer resources are correctly released during activity lifecycle transitions (`onPause` / `onDestroy`) to prevent memory leaks during rapid track browsing.
2. **UI Responsiveness:** Verifying touch targets and marquee text behavior across various screen densities.

### Jeong Minhee (JM)
1. Exact alarm permission handling (`SCHEDULE_EXACT_ALARM`) on Android 14+ devices.
2. Background broadcast receiver reliability after device reboots.

### Mingyeong Kim (MK)
1. Ambient light sensor threshold tuning for varying indoor/outdoor lighting conditions during live demos.
