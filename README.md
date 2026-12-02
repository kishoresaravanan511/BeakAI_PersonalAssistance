# BeakAI

Placement-prep Android app: task scheduling, interview practice, DSA / system design, and a Gemini-powered chatbot.

**Package:** `com.example.taskschedulerapp`  
**Version:** 1.1.0  
**Min Android:** 8.0 (API 26)  
**APK size:** ~4.1 MB (arm64-v8a + armeabi-v7a)

---

## Download APK

| | |
| --- | --- |
| **Direct download** | [BeakAI.apk](https://github.com/kishoresaravanan511/TaskSchedulerMobile/raw/main/BeakAI.apk) |
| **GitHub file** | [BeakAI.apk on GitHub](https://github.com/kishoresaravanan511/TaskSchedulerMobile/blob/main/BeakAI.apk) |

### Install on a phone

1. Uninstall any older **BeakAI** build first (required if a previous debug APK was installed).
2. Download `BeakAI.apk`.
3. Open the file and allow **Install unknown apps** for Files / Chrome / Drive.
4. Open **BeakAI** from the launcher.

Do **not** install `app-debug-androidTest.apk`. That is a test package, not the app.

---

## Features

### Home (landing page)

- First tab after login, before Tasks.
- One-page resume template for **Kishore Saravanan** (serif name, sans-serif body, monospace skills).
- Clickable links: phone, email, [LinkedIn](https://www.linkedin.com/in/kishore-saravanan-java), [GitHub](https://github.com/kishoresaravanan511), LeetCode, HackerRank.
- Certificate **Verify** buttons for Coursera, Anthropic AI Fluency, HackerRank Java (Basic), and HackerRank SQL (Basic).

### Accounts and security

- Regular users sign up / log in with **`@beakai.app`** email only.
- Password rules: 8+ characters, uppercase, lowercase, number, special character.
- Sign-up stores an India-registered 10-digit mobile number.
- Passwords sync to the user’s Firebase profile.
- **Forgot password:** Indian mobile → OTP by SMS and WhatsApp → new password + confirm → overwrite in Firebase and sign in.
- Admin account: `kishoresaravanan511@gmail.com`. Fingerprint and Face ID appear only when that email is entered.
- Firebase Realtime Database: each user can only access their own data; the admin can access the full database.

### Task / Study / Meeting planner

- Bottom nav: **Home → Tasks → Study → Meeting**.
- Frequencies: Once, Daily, Weekly, Monthly.
- Add item: name, description, calendar date, start time, end time (AM/PM). Meetings use a single time (no end time).
- One card per item showing **start – end** on the same row.
- Remaining time (starts in / ends in).
- Prenotify 5 minutes before start and before end (tasks and study). Meetings prenotify before the meeting time.
- Alarms / notifications: tap or Stop opens the app and silences the alarm.
- States:
  - **Active** — editable; Achieve checkbox is enabled only **after start time**.
  - **Achieved** — green strike-through, completed timestamp; never expires; not editable.
  - **Expired** — only if end time has passed **and** the item was never achieved; red X.
- Sort: Achieved, then Active, then Expired.
- Local Room database + Firebase two-way sync.

### Daily interview question

Drawer **Daily interview question**:

1. **Set question manually** — you type the question; BeakAI generates the answer (no answer field).
2. **View today’s question & answer** — BeakAI prepares today’s Q&A; **VIEW ANSWER** reveals the generated answer.

Optional 6:00 AM notification using your saved question or a fresh BeakAI question.

### BeakAI chatbot

- Floating chat icon (bottom-right, above Add on planner screens).
- Gemini API key + model name in chat settings.
- Free-tier default: `gemini-3.5-flash-lite` (retired `gemini-2.0-flash` is mapped automatically).
- Placement topics: Java, Spring Boot, React, MySQL, DSA, System Design, Microservices.

### Learning

- **DSA cheatsheet** — linear and non-linear patterns with checkboxes.
- **System design concepts** — concept list with checkboxes.

### Alarms and notifications

- Exact alarms for start, end, and 5-minute prenotify.
- Daily 6:00 AM interview reminder.
- Restored after device reboot.
- Notification tap / Stop opens BeakAI and stops ringing.

### Theme and session

- Light / dark (sun–moon in the top bar).
- Session restore so the app does not bounce to login on every launch.
- Drawer: current email, Logout, Exit.
- Exit: “For any queries, contact administrator” · [ceo@kowz.in](mailto:ceo@kowz.in).
- Footer: Powered By Kowz technologies.

---

## Build from source

```bash
./gradlew.bat :app:assembleRelease
```

Output:

`app/build/outputs/apk/release/BeakAI-release.apk`

A copy is also stored at the repo root as `BeakAI.apk`.

---

## Stack

Kotlin, Jetpack Compose, Material 3, Room, Firebase Auth, Firebase Realtime Database, Gemini API, AlarmManager.

---

## Support

For any queries, contact the administrator: [ceo@kowz.in](mailto:ceo@kowz.in)

Powered by **Kowz technologies**.
