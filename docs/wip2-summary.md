# WakeQuest — Second Work-In-Progress (WIP) Status Report

**Project Title:** WakeQuest ("The alarm that stops only when you move")  
**Platform:** Android 15+ (API 35+), Kotlin, Material 3  
**Team Members:** Geon Kim (GK), Jeong Minhee (JM), Mingyeong Kim (MK)  
**Date:** November 24, 2026  

---

## 1. Implemented Technical Components (Updates Since 1st WIP Meeting)

### Geon Kim (GK)
- **Custom Ringtone Search & API Integration:** Integrated iTunes Search API via Retrofit to allow users to search online tracks and preview audio samples.
- **Media3 ExoPlayer & Audio Focus:** Implemented ExoPlayer audio playback with automatic audio focus handling to pause background apps (e.g., Spotify, YouTube) during ringtone preview.
- **ViewBinding Architecture Migration:** Fully migrated core activities (`MainActivity`, `NewAlarmActivity`, `SearchRingtoneActivity`, etc.) from legacy `findViewById` to type-safe ViewBinding.
- **UI/UX Polish & Bug Fixes:** Resolved FAB and BottomNavigation layout overlaps using `ConstraintLayout` constraints, fixed text truncation using marquee effects, and polished Activity result contracts for smooth data passing.

### Jeong Minhee (JM)
- **save alarm feature** : can save alarm with selected time, alarm name, mission, and ringtone
- **link the alarm to RecyclerView** : the saved alarm is listed on the main page
- **ring alarm(partial)** : the alarm rings once, without ringtone. can turn off alarm with missions

### Mingyeong Kim (MK)
- *(Team member will fill in implemented technical components)*

---

## 2. Ongoing Issues & Discussion Topics

### Geon Kim (GK)
1. **Audio Preview Lifecycle Management:** Ensuring ExoPlayer resources are correctly released during activity lifecycle transitions (`onPause` / `onDestroy`) to prevent memory leaks during rapid track browsing.
2. **UI Responsiveness:** Verifying touch targets and marquee text behavior across various screen densities.

### Jeong Minhee (JM)
1. **(issues) alarm permission differs depends on sdk version** : is it okay to make our application to run on the agreed environment?
2. **(ongoing) finish implementing the ring alarm feature**, so that the alarm rings with ringtone and the repeated alarms can be done properly

### Mingyeong Kim (MK)
- *(Team member will fill in ongoing issues or discussion topics)*
