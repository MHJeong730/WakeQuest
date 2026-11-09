# Agent Log – Week 1 (11/06 – 11/13)

- Name / Student ID: Geon Kim / 21102035
- Model(s) used: Gemini in Android Studio (Agent Mode)
- My changes to the team's Agent Tools this week: Updated `AGENTS.md` and `DESIGN.md` in English to establish team conventions.

---

## UI Layouts (XML)

**Goal**
Quickly construct the core XML layouts (Alarm List, New Alarm, Mission Settings) following Material Design 3 guidelines.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | Main UI Layouts | "Create clean XML layouts for the Alarm List and New Alarm screens using Material 3." | Specifying Material 3 and standard Android layout components provided a clean layout structure. |

---

## Screen Navigation

**Goal**
Connect the UI screens so tapping buttons navigates smoothly between Activities.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | Intent Navigation | "Implement Intent navigation between MainActivity, NewAlarmActivity, and ChooseMissionActivity." | Explicitly specifying the source and target Activity classes made the navigation logic straightforward. |

---

## Motion Sensor Missions

**Goal**
Implement accelerometer and sensor detection logic for the Shake, Walk, and Flip missions.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | Shake Detection | "Implement a ShakeDetector class using SensorEventListener to calculate G-force threshold." | Using G-force calculation with slop time prevented duplicate shake counts. |
