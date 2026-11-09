# AGENTS.md — WakeQuest

Shared rules for using AI coding agents (Gemini in Android Studio, Agent Mode) in our team project. This is a team file: it lives at the project root and is committed, so every member's agent follows the same instructions. Android Studio adds it to the beginning of every prompt, so keep it short, specific, and current.

## 1. Project overview

**WakeQuest** — "The alarm that stops only when you move." The alarm keeps ringing until the user completes a sensor-based wake-up mission.

- **Platform:** Android 15+ (API 35+), Kotlin, Android Studio.
- **Team:** Mingyeong Kim (MK), Jeong Minhee (JM), Geon Kim (GK).
- **Screens and design system:** see `DESIGN.md`. Read it before building or changing any screen.

## 2. Commands

Run from the project root (on Windows, use `gradlew.bat`).

| Purpose | Command |
| --- | --- |
| Build the debug app | `./gradlew assembleDebug` |
| Unit tests | `./gradlew testDebugUnitTest` |
| Instrumented tests (device or emulator) | `./gradlew connectedDebugAndroidTest` |
| Lint | `./gradlew lintDebug` |

After every change, build the project and fix any errors before calling a task done.

## 3. Architecture and coding conventions

- **UI:** XML layouts with ViewBinding, as taught in the course. Do not generate Jetpack Compose UI. As stated in the proposal, Geon Kim builds the UI with XML layouts.
- **Theme:** Material 3, as defined in `DESIGN.md`. Take colors, text styles, and dimensions from the theme, and put all user-facing text in `strings.xml`.
- **Architecture:** MVVM. UI state is managed in ViewModels, not in Activities or Fragments, so it survives rotation and backgrounding. Observe state in a lifecycle-aware way and follow the official Android architecture guidance (unidirectional data flow).
- **Database:** Room Database for local data storage (Jeong Minhee).
- **Libraries named in the proposal:** CameraX and ML Kit (scan mission); location services and the Maps app (go-to-a-place mission).

## 4. Domain rules

### Missions

| Mission | Completed when | Sensor | Permission |
| --- | --- | --- | --- |
| Shake phone | Shaken N times (adjustable sensitivity) | Accelerometer | None |
| Walk steps | N real steps | Step counter | `ACTIVITY_RECOGNITION` |
| Go to a place | Inside the target radius (e.g., 50 m) | GPS | `ACCESS_FINE_LOCATION` |
| Scan a code | The registered QR/barcode is scanned | Camera | `CAMERA` |
| Flip face-down | Phone is turned face-down | Gyroscope + proximity | None |
| Turn on the light | Room light is switched on | Light sensor | None |
| Roll ball into hole | Ball enters the hole | Accelerometer | None |
| Trace a drawing (backup) | Drawing is traced correctly | Touchscreen | None |

### Alarm behavior (do not violate)

1. The alarm keeps ringing until the chosen mission is completed, except through the fail-safe paths below.
2. **Never lock the user out.** Keep a limited emergency snooze (e.g., one 5-minute snooze), a mission timeout, and the backup mission that unlocks after a set delay. Snooze, timeout, and backup delay are configurable in Settings.
3. **Device variability:** sensors differ across phones. Check availability at runtime; if a sensor is missing, disable that mission and offer the backup mission.
4. The Walk mission counts real steps only. Shaking the phone adds nothing.
5. **Exact alarms:** alarm-clock apps may declare the normal permission `USE_EXACT_ALARM` (no user prompt). Otherwise check `canScheduleExactAlarms()` and guide the user to grant `SCHEDULE_EXACT_ALARM`.
6. **Full-screen ringing:** since Android 14, full-screen intents are limited to calling and alarm apps, and users can revoke them. Check `canUseFullScreenIntent()` and guide the user to the setting.
7. Persist alarms in Room and re-register them after a device reboot.
8. The "Say a phrase" (microphone) mission was removed. Do not implement it or request microphone permission.

### Ownership (from the team proposal)

| Member | Area |
| --- | --- |
| Geon Kim (GK) | UI/UX design and XML layouts; Alarm list, New alarm, Settings screens; Shake, Walk, Flip missions; UI polish |
| Mingyeong Kim (MK) | Location mission (GPS + Maps); Scan mission (CameraX, ML Kit); Light mission; Permission setup flow |
| Jeong Minhee (JM) | Alarm scheduling and ringing screen; Room database and schema; Snooze and backup mission; Stats screen |

Not yet assigned in the proposal: the Roll-ball mission.

## 5. Boundaries

**Always**
- Understand and review every change before accepting it.
- Read `DESIGN.md` before UI work and follow its screen flow and design system.
- Keep state that must survive rotation, backgrounding, or app restart in ViewModels or Room, not in Activity fields.
- Check sensor availability at runtime and keep the fail-safe paths working.
- Tune sensor thresholds with real values from the device (e.g., Logcat readings) instead of guessing.
- Commit small, focused changes with descriptive messages.

**Ask first** (confirm with the team, or the area's owner, before the agent proceeds)
- Adding or upgrading a dependency or third-party library.
- Changing the Room schema or entities.
- Adding or removing Manifest permissions, or changing exact-alarm or full-screen-intent handling.
- Editing Gradle build files or the Manifest.
- Changing code in another member's area, or refactoring or moving files across many places.
- Changing the screen flow or design system in `DESIGN.md`.

**Never**
- Commit secrets, or paste them into prompts or logs.
- Use another agent tool for project code.
- Make the alarm impossible to stop (removing or weakening the emergency snooze, timeout, or backup mission).
- Delete or weaken a failing test to make the build pass.
- Implement the removed "Say a phrase" mission.

## 6. Agent usage rules (course rules)

1. **Allowed tool:** Android Studio Agent Mode only. Other agent IDEs and coding agents (e.g., Antigravity, Cursor, Claude Code, Copilot) must not be used for project code. Any model selectable inside Android Studio may be used; record the model in your agent log.
2. **Team file:** AGENTS.md stays at the project root and is committed.
3. **Rules:** Rules are team files too. Android Studio stores them in `.idea/project.prompts.xml`. Make sure `.gitignore` does not exclude that file and commit it, or (preferred) copy the rule text into this file.
4. **Skills:** Team skills go in `.agents/skills/` at the project root and are committed (Android Studio Quail 1 or later loads this location). Each skill is one folder containing `SKILL.md`; the `name` in its header matches the folder name (lowercase letters, numbers, hyphens). Use skills for specific recurring tasks and keep general behavior in this file.
5. **MCP:** MCP settings are saved in each member's Android Studio settings folder, not in the project. Share only the token-free copy at `docs/agent-tools/mcp.redacted.json`; each member adds their own token locally.
6. **Secrets:** Never commit API keys, access tokens, or keystore passwords. List secret files in `.aiexclude` (same syntax as `.gitignore`):
   ```
   local.properties
   keystore.properties
   *.jks
   *.keystore
   ```
7. **Review:** Review every change before accepting it. You are responsible for all submitted code. In the final team interview (8 Dec, in English, no AI tools allowed, laptop with the project running in Android Studio), questions go to individual members, including about teammates' code, so you must be able to explain how any part of it works.

## 7. Managing agent tools

When a new rule or skill is needed, add it (in this file or under `.agents/skills/`), add a row to the change log below, commit, and tell the team. Journeys, if we use them, are committed as team files too.

## 8. Records and milestones (for team members)

| Item | Who | File | Due |
| --- | --- | --- | --- |
| Design document | Team | `DESIGN.md` | — |
| Agent tools | Team | `AGENTS.md`, rules, skills, redacted MCP settings, journeys | — |
| Agent log | Each member, weekly | `agent-log-w1.md` to `agent-log-w4.md` | 13 Nov, 20 Nov, 27 Nov, 4 Dec 2026 |
| Retrospective | Each member | `retrospective.md` | End of project |

- Log only your own meaningful agent use, per feature. Copy prompts exactly, replace secrets with `<REDACTED>`, and never copy a teammate's log.
- Milestones: work-in-progress meeting 9–13 Nov (1–2 page document plus a live demo or a video of 1 minute or less); final presentation video by 6 Dec; team interview 8 Dec.
- Final submission is a zipped Android project on eClass. A GitHub repo earns bonus credit only if the development history is kept; a single bulk commit does not count. Commit regularly.

## Change log

| Date | Who | Change | Why |
| --- | --- | --- | --- |
| 2026-11-09 | Geon Kim | English version; added overview, commands, mission and alarm rules, ownership, boundaries, `.aiexclude` sample, records and milestones | Align with the proposal, term project guide, and agent usage supplement |
