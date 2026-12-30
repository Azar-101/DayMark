# DayMark

### **[Download DayMark v1.0.1 APK](https://github.com/Azar-101/DayMark/releases/download/v1.0.1/DayMark-v1.0.1.apk)**

Direct link: https://github.com/Azar-101/DayMark/releases/download/v1.0.1/DayMark-v1.0.1.apk · [Release Notes (`v1.0.1`)](https://github.com/Azar-101/DayMark/releases/tag/v1.0.1)

An **offline-first** Android routine, daily checklist, and yearly resolution tracker built with **Kotlin, Jetpack Compose (Material 3), Room (SQLite), Coroutines/Flow, WorkManager, and MVVM**.

*Android 9+ (`minSdk 28`, `targetSdk 35`) · 100% local & private (no account, no cloud, no tracking)*

---

## Core Idea: Template + Daily Override

You should not have to re-enter your daily to-do list every morning.

1. Define reusable **Master Templates** (e.g., *Weekday*, *Weekend*, *Rest Day*) assigned to days of the week.
2. Every day (on first open + a midnight WorkManager backup), DayMark automatically copies the active template into today's checklist.
3. Make temporary **"Just for Today"** edits (check off, swipe to excuse/skip, edit time/weight, or add one-off/bonus tasks) without modifying your master template or corrupting past history.

### Scoring Formula
- **Daily Score:** `(sum of DONE task weights + bonus) / (sum of non-EXCUSED task weights) × 100`
  - Swiping a task left marks it `SKIPPED_EXCUSED`, removing it from today's denominator so sick/rest days do not unfairly hurt your grade.
  - Bonus tasks only add to the numerator when completed.
- **Monthly Mark Grades:** `A+` (90–100) · `A` (80–89) · `B` (70–79) · `C` (60–69) · `D` (< 60)

---

## App Navigation

DayMark has **4 bottom tabs**, a **Settings** sheet, and a full-screen **Alarm** screen:

| Screen | How to Open | What You Can Do |
| --- | --- | --- |
| **Today** | 1st bottom tab | View today's animated progress ring & score, switch today's template (`Weekday ▾`), tap a circle to check off, **swipe left to skip for today** (moves to collapsible *Skipped Today* row with **Restore**), tap a card to quick-edit *for today only*, or tap **`+`** to add a task (*Just for Today* / *Bonus* or *Also add to Master Template*). |
| **Templates** | 2nd bottom tab | Create, edit, or delete reusable blueprints; toggle day-of-week pills (`M T W T F S S`); set default fallback template; add/edit/retire tasks with **`1x`/`2x` priority weights**, **linked yearly habit**, and **Alarm Mode** time picker. Edits apply to future days only. |
| **Goals** | 3rd bottom tab | Switch years (`< 2026 >`), check the Year-End Resolution Score & **Q1–Q4 pacing** (*On Track* / *Behind* / *Completed*), archive completed years as read-only, and track 3 goal types: **`LINKED_HABIT`** (auto-tracked via live SQL `COUNT(*)`), **`COUNT`** (`+1` / `-1`), and **`MILESTONE`** (inline checklist). |
| **Marks** | 4th bottom tab | Browse months (`< Dec 2026 >`), view/share the **Monthly Report Card** (grade badge + score), inspect the GitHub-style **calendar heatmap** (tap any logged day to view its read-only snapshot), and review insights (*100% Days*, *Best Streak*, *Strongest Habit*, *Most Skipped*). |
| **Settings** | Gear icon (top-right of **Today**) | Toggle **Dark / Light Mode**, open **Exact Alarms** permission settings, and **Export / Restore** offline JSON backups. |
| **Alarm Screen** | Fires over lock screen for timed tasks | Uses `AlarmManager.setAlarmClock()` with **Done / Start**, **Snooze 10m**, and **Skip Today**. Cancels automatically if you complete or skip the task early, and reschedules after reboot (`BOOT_COMPLETED`). |

---

## Import Your Routine & Goals Using AI + JSON

You can describe your weekly routine and yearly resolutions to any AI (ChatGPT, Gemini, Claude, etc.), save its output as a `.json` file, and load it straight into DayMark.

### Step 1: Copy This Prompt & Paste Into Your AI

```text
Generate a valid JSON file for the Android app "DayMark" using this EXACT schema.
Output raw JSON only (no extra explanation).

Strict schema rules:
- Top-level keys MUST be:
  "app": "DayMark"
  "schemaVersion": 1
  "yearly_resolutions": []
  "resolution_milestones": []
  "templates": []
  "template_tasks": []
  "daily_logs": []
  "daily_tasks": []
- Use unique numeric "id" values starting at 1 inside each array.
- yearly_resolutions fields (EXACT names — do NOT use targetValue/currentValue/unit):
  "id", "year", "title", "description", "type", "targetCount", "currentCount", "isArchived"
  ("type" must be "LINKED_HABIT", "COUNT", or "MILESTONE")
- resolution_milestones fields:
  "id", "resolutionId", "title", "isCompleted", "completedDateIso" (null or "YYYY-MM-DD"), "sortOrder"
- templates fields (do NOT add description):
  "id", "name", "assignedDaysOfWeek", "isDefault", "sortOrder"
  ("assignedDaysOfWeek" is a comma-separated ISO weekday string: 1=Mon, 2=Tue, 3=Wed, 4=Thu, 5=Fri, 6=Sat, 7=Sun. Set "isDefault": true on exactly one template.)
- template_tasks fields:
  "id", "templateId", "title", "weight" (1 or 2), "hasAlarm" (bool), "alarmTime" ("HH:mm" 24h or null), "isActive" (true), "sortOrder" (0-based), "resolutionId" (linked LINKED_HABIT id or null)
- Leave "daily_logs": [] and "daily_tasks": [] so DayMark auto-generates today on restore.

My routine & yearly goals:
[Describe your weekday/weekend schedule, important tasks, alarm times, and 2026 goals here]
```

### Step 2: Reference JSON Example

Save the AI's output as `daymark-routine.json`:

```json
{
  "app": "DayMark",
  "schemaVersion": 1,
  "yearly_resolutions": [
    {
      "id": 1,
      "year": 2026,
      "title": "Build a Consistent Morning Workout Habit",
      "description": "Exercise at least 5 days a week to improve strength and stamina.",
      "type": "LINKED_HABIT",
      "targetCount": 260,
      "currentCount": 0,
      "isArchived": false
    },
    {
      "id": 2,
      "year": 2026,
      "title": "Read 24 Books",
      "description": "Read an average of 2 books per month.",
      "type": "COUNT",
      "targetCount": 24,
      "currentCount": 0,
      "isArchived": false
    },
    {
      "id": 3,
      "year": 2026,
      "title": "Complete Full-Stack Web Certification",
      "description": "Finish all modules, capstone project, and final exam.",
      "type": "MILESTONE",
      "targetCount": 3,
      "currentCount": 0,
      "isArchived": false
    }
  ],
  "resolution_milestones": [
    {
      "id": 1,
      "resolutionId": 3,
      "title": "Complete HTML, CSS & JavaScript fundamentals",
      "isCompleted": false,
      "completedDateIso": null,
      "sortOrder": 0
    },
    {
      "id": 2,
      "resolutionId": 3,
      "title": "Build and deploy a REST API backend",
      "isCompleted": false,
      "completedDateIso": null,
      "sortOrder": 1
    },
    {
      "id": 3,
      "resolutionId": 3,
      "title": "Submit capstone project and pass exam",
      "isCompleted": false,
      "completedDateIso": null,
      "sortOrder": 2
    }
  ],
  "templates": [
    {
      "id": 1,
      "name": "Weekday Routine",
      "assignedDaysOfWeek": "1,2,3,4,5",
      "isDefault": true,
      "sortOrder": 0
    },
    {
      "id": 2,
      "name": "Weekend Routine",
      "assignedDaysOfWeek": "6,7",
      "isDefault": false,
      "sortOrder": 1
    }
  ],
  "template_tasks": [
    {
      "id": 1,
      "templateId": 1,
      "title": "Wake up & hydrate",
      "weight": 1,
      "hasAlarm": true,
      "alarmTime": "06:30",
      "isActive": true,
      "sortOrder": 0,
      "resolutionId": null
    },
    {
      "id": 2,
      "templateId": 1,
      "title": "Morning workout (45 mins)",
      "weight": 2,
      "hasAlarm": true,
      "alarmTime": "07:00",
      "isActive": true,
      "sortOrder": 1,
      "resolutionId": 1
    },
    {
      "id": 3,
      "templateId": 1,
      "title": "Deep work block",
      "weight": 2,
      "hasAlarm": false,
      "alarmTime": null,
      "isActive": true,
      "sortOrder": 2,
      "resolutionId": null
    },
    {
      "id": 4,
      "templateId": 1,
      "title": "Read before bed (30 mins)",
      "weight": 1,
      "hasAlarm": true,
      "alarmTime": "21:30",
      "isActive": true,
      "sortOrder": 3,
      "resolutionId": null
    },
    {
      "id": 5,
      "templateId": 2,
      "title": "Outdoor walk or light cardio",
      "weight": 1,
      "hasAlarm": false,
      "alarmTime": null,
      "isActive": true,
      "sortOrder": 0,
      "resolutionId": 1
    },
    {
      "id": 6,
      "templateId": 2,
      "title": "Weekly planning & errands",
      "weight": 2,
      "hasAlarm": false,
      "alarmTime": null,
      "isActive": true,
      "sortOrder": 1,
      "resolutionId": null
    }
  ],
  "daily_logs": [],
  "daily_tasks": []
}
```

### Step 3: Upload the JSON in DayMark

1. Open the **`Today`** tab.
2. Tap the **Settings gear icon (⚙️)** in the top-right corner (next to the template dropdown).
3. Under **Offline Backup (JSON)**, tap **Restore**.
4. Select your `.json` file and confirm **Restore**.
5. DayMark imports your templates, tasks, and goals inside a single atomic database transaction, generates today's checklist automatically, and schedules any upcoming alarms for today.

> **Important:** **Restore** replaces all current local data in DayMark. If you already have logged history you want to keep, tap **Export** first, pass that exported JSON to your AI, and ask it to keep `daily_logs` and `daily_tasks` untouched while adding/updating templates or resolutions.

---

## Permissions & Alarm Reliability

After installing DayMark:
1. **Notifications** — allow when prompted on first launch (for alarms and the 1st-of-month report notification).
2. **Alarms & reminders (Android 12+)** — tap **Enable** on the amber banner on the **Today** screen (or **Settings ⚙️ → Exact Alarms**) so timed Gym/Run alarms fire exactly on time.
3. **Battery optimization (optional)** — on devices with aggressive background limits (e.g., MIUI/HyperOS, Realme, Oppo), set DayMark battery usage to **No restrictions**.

---

## Building from Source

- **Requirements:** Android Studio (or Gradle 8.11.1 + Android SDK 35) and **JDK 17** (AGP 8.7.2 does not support JDK 25).
- Create a `local.properties` file pointing to your SDK (`sdk.dir=...`).
- Build and run unit tests:

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
gradle testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
