# Agent Log – Week 2 (11/14 – 11/21)

- Name / Student ID: Geon Kim / 21102035
- Model(s) used: Gemini in Android Studio (Agent Mode)
- My changes to the team's Agent Tools this week: Added ViewBinding build feature configuration and Retrofit/ExoPlayer dependencies.

---

## Ringtone Search & API Integration

**Goal**
Allow users to search and preview custom ringtones using an external Open API and media player library.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | iTunes API Setup | "Create Retrofit client and API interface for iTunes Search API to fetch track preview URLs." | Providing the base URL and response data classes generated a clean networking structure. |
| 2 | ExoPlayer Audio Focus | "Configure ExoPlayer with AudioAttributes for USAGE_MEDIA and automatic audio focus handling." | Specifying media usage and focus flags properly paused background media apps during preview. |

---

## ViewBinding Migration & UI Fixes

**Goal**
Refactor legacy findViewById calls to ViewBinding across activities and fix FAB and BottomNavigation layout overlaps.

**Requests and prompts**

| # | Request summary | Actual prompt (key part) | Why it worked (or didn't) |
|---|-----------------|--------------------------|---------------------------|
| 1 | ViewBinding Refactor | "Migrate NewAlarmActivity and SearchRingtoneActivity to use ViewBinding inflate methods." | Eliminating null pointer risks from findViewById made view references reliable. |
| 2 | FAB Layout Anchor | "Fix FAB and BottomNavigationView overlap in activity_main.xml using ConstraintLayout constraints." | Constraining the bottom of the FAB to the top of the BottomNavigation mathematically prevented overlap. |
