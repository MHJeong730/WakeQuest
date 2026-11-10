# WakeQuest — Work-In-Progress (WIP) Status Report

**Project Title:** WakeQuest ("The alarm that stops only when you move")  
**Platform:** Android 15+ (API 35+), Kotlin, Material 3  
**Team Members:** Geon Kim (GK), Jeong Minhee (JM), Mingyeong Kim (MK)  
**Date:** November 10 2026  

---

## 1. Completed Work

### Geon Kim (GK) — UI/UX & Motion Missions
- **Core UI & XML Layouts:** Designed and implemented standard Material 3 XML layouts for primary screens:
  - Alarm List (`activity_main.xml`, `item_alarm_card.xml`)
  - New Alarm Setup (`activity_new_alarm.xml`)
  - Mission Selection (`activity_choose_mission.xml`)
  - Shake Settings (`activity_shake_mission_settings.xml`)
  - Ringing Screen (`activity_ringing.xml`)
  - Settings Screen (`activity_settings.xml`)
  - Mission Execution & Success Screens (`activity_shake_mission_execution.xml`, `activity_walk_mission_execution.xml`, `activity_flip_mission_execution.xml`, `activity_success.xml`)
- **Navigation & Activity Contracts:** Implemented `Intent` transitions between all Activities and used `ActivityResultContracts.StartActivityForResult()` to pass selected mission data back to `NewAlarmActivity`.
- **Motion Sensor Detection Logic (Detectors):**
  - `ShakeDetector.kt`: Uses Accelerometer G-force calculations (`sqrt(x^2 + y^2 + z^2)`) with tuned thresholds (`1.8G`) and slop time for realistic physical shake detection.
  - `WalkDetector.kt`: Uses `TYPE_STEP_COUNTER` to calculate real-time steps taken during an active alarm session.
  - `FlipDetector.kt`: Combines `TYPE_ACCELEROMETER` (Z-axis gravity) and `TYPE_PROXIMITY` to verify the phone is placed face-down on a flat surface.
- **UI & Layout Fixes:** Resolved FAB overlapping using `ConstraintLayout` anchoring and adjusted system bar / edge-to-edge padding across devices.

### Jeong Minhee (JM) — Database & Alarm Core
- **Room Database Setup:** Configured Room entities (`Alarm.kt`), DAO interface (`AlarmDao.kt`), and database class (`AppDatabase.kt`) with schema export configuration.
- **Room schema for storing Alarms** : finished setting up the attributes for the Alarm table, DAO, and Database singleton

### Mingyeong Kim (MK) — Location, Camera & Light Missions
- **Light Mission:** Implemented `LightDetector.kt` and `LightMissionExecutionActivity.kt`. Completes when light stays at or above 100 lux for 1.5 seconds.
---

## 2. Incomplete Work

### Geon Kim (GK) — UI/UX & Motion Missions
- **Room DB Integration for Alarm List:** Connect `RecyclerView` adapters and `ViewModel` state observations to Room database queries once DB operations are finalized.
- **Stats Tab UI:** Build layout for `activity_stats.xml` to display weekly wake-up streaks and mission completion history.
- **Final Sensor Polish:** Perform further threshold tuning on additional physical test devices.

### Jeong Minhee (JM) — Database & Alarm Core
- **New Alarm Store** : Store the newly made alarm.
- **Exact Alarm Scheduling:** Implement `AlarmManager` exact alarm scheduling and background `BroadcastReceiver`.
- **Snooze & Backup Mission Timers:** Implement background timers for emergency snooze and delayed backup mission unlocking.
- **Stats** : Make DB for stats to display weekly wake-up streaks and mission completion history.
- **External APIs** : Integrating external APIs to advance the project

### Mingyeong Kim (MK) — Location, Camera & Light Missions
- **Location Mission:** Integrate GPS location services and Google Maps API for target radius detection.
- **Scan Mission:** Integrate CameraX and ML Kit for QR/barcode scanning.
- **Permission Setup Onboarding Flow:** Build the onboarding permission request Activity.
- **Mission Selection Integration:** Add the Light mission to the mission list and connect it to the alarm flow.

---

## 3. Roles & Responsibilities

| Team Member | Primary Assigned Responsibilities |
| --- | --- |
| **Geon Kim (GK)** | UI/UX design and XML layouts; Alarm List, New Alarm, and Settings screens; Shake, Walk, and Flip motion sensor missions; UI polish and sensor threshold tuning. |
| **Jeong Minhee (JM)** | Alarm scheduling (`AlarmManager`) and ringing triggers; Room Database architecture and DAO; Snooze and backup mission timers; Stats screen backend. |
| **Mingyeong Kim (MK)** | Location mission (GPS & Google Maps); Scan mission (CameraX & ML Kit); Light sensor mission; Permission setup onboarding flow. |

---

## 4. Ongoing Issues & Discussion Topics for Tutor Meeting

### Geon Kim (GK)
1. **Physical Sensor Calibration vs. Emulator:** Accelerometer and step counter sensors behave differently on physical devices compared to Android Emulator virtual sensors. Seeking input on recommended baseline thresholds for physical testing.
2. **Device Sensor Availability Handling:** Some Android devices lack dedicated hardware step counters (`TYPE_STEP_COUNTER`). We have implemented runtime checks to disable unavailable missions and offer backup missions, per domain rules.

### Jeong Minhee (JM)
1. Is it okay to use other LLM to help develop this project, not in agent mode? (e.g. : understanding code, translate API docs, help writing the documents, suggest variable name or implementaion...)
2. Is there any external APIs you recommand to use in our project? now I am thinking of implementing login/logout and cloud database, so that the alarm can be seen (if logged in) in other devices. Is this enough?
### Mingyeong Kim (MK)
1. **Environment-dependent completion:** In a bright room the Light mission completes right after launch, so the 100 lux threshold may need tuning for demos.