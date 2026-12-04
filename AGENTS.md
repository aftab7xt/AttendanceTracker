# Attendance Tracker (Android App) — Project Documentation

> **Important Context Boundary**:
> - **This repository (`/Users/aftab/AttendanceTracker`)** is the **native Android mobile app** (`com.attendance.tracker`) built with Kotlin and Jetpack Compose.
> - **The existing website (`/Users/aftab/ams`)** is a separate Next.js 16 + Supabase web app. It is a **read-only reference** for backend schema, attendance math, validation rules, and UX parity. Do not edit `/Users/aftab/ams` from this project unless explicitly instructed.
> - **Do not mix in `/Users/aftab/DeenBase-App`**: DeenBase is a separate app (`com.deenbase.app`, Turso DB) referenced *only* for its GitHub Actions APK signing/release workflow pattern. Never import DeenBase package names, secrets (`TURSO_URL`, `TURSO_TOKEN`), or domain logic here.

---

## 1. Overview & Goal

**Attendance Tracker** helps college students independently track their class attendance and cross-reference it against their college portal. It connects to the **same Supabase backend** (same Auth, PostgreSQL tables, RLS policies, and user accounts) as the `/Users/aftab/ams` website so students can use web and mobile seamlessly with live data parity.

- Open to students from any college email domain.
- GIFT-specific `House` selection and validation are enabled **only** for `@gift.edu.in` accounts (`GIFT_DOMAIN = "gift.edu.in"`).
- Admin role (`profiles.role = "admin"`) is assigned automatically by a Supabase trigger (`public.handle_new_user`) for `aftab2026@gift.edu.in` and unlocks House management.

---

## 2. Android Project Setup (Current Workspace)

- **Package / Namespace / `applicationId`**: `com.attendance.tracker`
- **App Name**: `Attendance Tracker` (`app/src/main/res/values/strings.xml`)
- **Language / UI**: Kotlin `2.2.10` + Jetpack Compose (Compose BOM `2026.02.01`, Material 3)
- **Build Toolchain**:
  - Android Gradle Plugin `9.2.1`
  - Gradle `9.4.1` (`gradle/wrapper/gradle-wrapper.properties`)
  - Gradle Daemon JVM Toolchain: **JDK 21** (`gradle/gradle-daemon-jvm.properties`)
  - Java compatibility in `app/build.gradle.kts`: `JavaVersion.VERSION_11`
  - `minSdk = 30`, `compileSdk = 36` (minor API level 1), `targetSdk = 36`
- **Current Build Configuration**:
  - `buildTypes.release` currently disables optimization (`optimization { enable = false }`) and has **no** `signingConfig` block in Gradle; release builds output `app/build/outputs/apk/release/app-release-unsigned.apk`, which CI signs using `apksigner`.
  - `local.properties` is gitignored and should hold local-only keys (`sdk.dir`, and when wired in, `SUPABASE_URL` and `SUPABASE_ANON_KEY`).
- **Git Remote**: `https://github.com/aftab7xt/AttendanceTracker.git`

---

## 3. Shared Supabase Backend & Database Schema

The mobile app shares the Supabase project configured in `/Users/aftab/ams/.env.local` (`NEXT_PUBLIC_SUPABASE_URL` and `NEXT_PUBLIC_SUPABASE_ANON_KEY`). Never commit raw keys or `.jks` keystores to git.

### `profiles`
- `id` (`uuid`, PK, references `auth.users`)
- `email` (`text`)
- `name` (`text`, nullable until onboarding)
- `role` (`text`) — `'admin'` or `'student'` (immutable for client updates via DB trigger)
- `house` (`text`, nullable; restricted to `@gift.edu.in` accounts via RLS)
- `semester` (`smallint`, nullable until onboarding; DB allows `1`–`12`, app UI exposes `1`–`10`)
- `branch` (`text`, nullable until onboarding)
- `onboarding_completed` (`boolean`, default `false`)
- `dashboard_image_url` (`text`, nullable)

### `houses`
- `id` (`uuid`)
- `name` (`text`, unique)
- Read by `@gift.edu.in` users during onboarding/settings; added/deleted only by admins.

### `subjects`
- `id` (`uuid`)
- `user_id` (`uuid`, references `profiles.id` `ON DELETE CASCADE`)
- `semester` (`smallint`, `1`–`10` in UI)
- `name` (`text`, trimmed & collapsed whitespace, max `80` chars)
- `type` (`text`) — `'Theory'` or `'Lab'`
- `created_at` (`timestamptz`)
- **RLS & Constraints**: Strict owner-only `SELECT`, `INSERT`, `UPDATE`, `DELETE` (`auth.uid() = user_id`). Unique case-insensitive index on `(user_id, semester, lower(btrim(name)), type)` (returns PostgreSQL error `23505` on duplicates).

### `attendance_logs`
- `id` (`uuid`)
- `user_id` (`uuid`, references `profiles.id` `ON DELETE CASCADE`)
- `subject_id` (`uuid`, `NOT NULL`, references `subjects.id` `ON DELETE CASCADE`)
- `date` (`date`, `YYYY-MM-DD`)
- `status` (`text`) — `'Present'` or `'Absent'`
- `created_at` (`timestamptz`)
- **RLS & Constraints**: Strict owner-only CRUD (`auth.uid() = user_id`), verifying `subject_id` ownership on writes. **Multiple entries per `(user_id, subject_id, date)` are explicitly allowed** (e.g., multiple classes of the same subject on the same day).

### `past_attendance` (Portal Sync Baseline)
- `id` (`uuid`)
- `user_id` (`uuid`, references `profiles.id` `ON DELETE CASCADE`)
- `subject_id` (`uuid`, `NOT NULL`, references `subjects.id` `ON DELETE CASCADE`)
- `classes_held` (`int`)
- `classes_attended` (`int`)
- `last_sync_date` (`date`, `YYYY-MM-DD`)
- **RLS & Constraints**: Strict owner-only CRUD (`auth.uid() = user_id`), verifying `subject_id` ownership on writes, unique constraint on `(user_id, subject_id)`.

### User Appearance Metadata (`auth.users.user_metadata.appearance`)
Synced JSON object on the Supabase Auth user record:
- `theme`: `'system'` | `'dark'` | `'light'` (default `'system'`)
- `cornerRadius`: `0..28` (default `16`)
- `blurAmount`: `0..40` (default `24`)
- `scale`: `80..120` (default `100`)
- `updatedAt`: epoch ms timestamp (used for last-write-wins merge between local storage and server metadata)

---

## 4. Core Business & Attendance Tracking Logic (Must Stay 1:1 with Website)

All attendance calculations, validations, and edge-case rules in the Android app **must** match `/Users/aftab/ams`:

### A. Auth & Onboarding Gate
1. **Signup**: Normalize email (`trim().lowercase()`). Note Supabase quirk: if email already exists with confirmation enabled, `signUp` may return a user with empty `identities` (`identities.isEmpty()`) instead of an error—treat that as `"This email is already registered. Please log in instead."`. If `session == null` after signup, direct the user to confirm their email and log in with email prefilled.
2. **Onboarding Check (`isProfileOnboarded`)**:
   A user is onboarded only when **all** of these hold:
   - `onboarding_completed == true`
   - `name` is non-blank
   - `semester` is an integer in `1..12` (UI lets users pick `1..10`)
   - `branch` is non-blank
   - If `isGiftEmail(email)` (`email.trim().lowercase().split('@')[1] == "gift.edu.in"`), `house` is non-blank (and validated against `houses` table). For non-GIFT emails, `house` must be `null`.
3. **Post-login / post-onboarding**: All users (including `admin`) land on **Today / Dashboard**; admins get an extra **Admin** destination.

### B. Subject Ordering & Display
- **Sort order (`sortSubjects`)**: Sort by `created_at` ascending (insertion order), falling back to alphabetical `name` comparison when timestamps match or are missing.
- **Lab chip tag rule**: On the quick-logger subject chips, display a `"Lab"` tag **only** if `subject.type == "Lab"` **and** `!subject.name.uppercase().contains("LAB")`.
- **Subject name normalization**: Trim leading/trailing spaces and collapse internal whitespace (`replace(/\s+/g, ' ')`), max `80` characters.

### C. Attendance Metrics (`getAttendanceMetrics`)
- Inputs: `held: Int`, `attended: Int`.
- If `held <= 0`: `percentage = 0`, status styling is **neutral** (not red).
- Otherwise: `percentage = round((attended.toDouble() / held) * 100)` (nearest integer).
- Color threshold:
  - `percentage < 75` -> **Red** warning
  - `percentage >= 75` -> **Emerald Green** safe
- **Overall percentage**: Sum `held` across all subjects in the semester and sum `attended` across all subjects in the semester, then pass `(totalHeld, totalAttended)` into the same `getAttendanceMetrics` rule.

### D. Combining Baseline (`past_attendance`) + Logs (`attendance_logs`)
For each subject in the target semester:
1. Initialize `held = 0`, `attended = 0`, `lastSyncDate = null`.
2. If a `past_attendance` row exists for `subject_id`:
   - Add `classes_held` to `held` and `classes_attended` to `attended`.
   - Record `lastSyncDate = pa.last_sync_date` (`YYYY-MM-DD`).
3. Iterate over `attendance_logs` belonging to `subject_id`:
   - Include a log in `held`/`attended` **only if** `lastSyncDate == null || log.date >= lastSyncDate` (inclusive on `lastSyncDate`).
   - Increment `held += 1`; if `log.status == "Present"`, increment `attended += 1`.
4. **Logs before `lastSyncDate` (`log.date < lastSyncDate`)**:
   - Are still saved in `attendance_logs` and shown in **History** (marked with a `"Synced"` badge).
   - Do **not** alter the subject's `held`/`attended` metrics because they predate the synced college portal baseline.
   - When the user picks a date `< lastSyncDate` in the quick logger, show a clear amber warning explaining this behavior.

### E. Portal Sync Calculation (`updatePastAttendance`)
When the user enters their current college portal numbers `(portalHeld, portalAttended)` for each subject in the active semester:
1. Validate `0 <= portalAttended <= portalHeld`.
2. Let `today` be the current `YYYY-MM-DD` date (note: the web server action uses `Asia/Kolkata` for `today`; align client/sync date handling cleanly so same-day logs aren't double-counted).
3. Fetch all existing `attendance_logs` for the user with `date >= today` and tally `recentHeld` and `recentAttended` per `subject_id`.
4. Upsert `past_attendance` per subject with:
   - `classes_held = portalHeld - recentHeld`
   - `classes_attended = portalAttended - recentAttended`
   - `last_sync_date = today`
   - (Subtracting `recent` ensures that any classes already logged today or later are not double-counted when Today/History adds `date >= last_sync_date` logs back on top of `past_attendance`.)

### F. Today's Log, History, Settings & Pinned Image
- **Today's Log**: Shows entries whose `date` matches the user's current local date (`YYYY-MM-DD`), strictly in **chronological insertion order (`created_at` ascending)**, with a delete (`X`) button + confirmation dialog.
- **Quick Attendance Logger**:
  - Subject chips are **pure selectors** (no status checkmarks/ticks on chips).
  - Tapping a chip opens a smooth collapsible panel with **Present** / **Absent**, a **Date** picker (defaulting to local today, with "Reset to Today" if changed), and **Confirm Attendance**.
  - Uses optimistic UI: immediately updates Today's Log & stats, clears chip selection so consecutive rapid entries work smoothly, replaces temp ID with DB UUID on success, and rolls back cleanly on error.
- **History**:
  - Semester switcher showing all semesters that have subjects plus the active semester (`Sem X`, marking current).
  - Expandable `SemesterSummaryCard` (overall % + subject breakdown using the exact baseline + log rules above).
  - Date-grouped expandable accordion sorted by `date` descending; logs with `date < last_sync_date` display a `"Synced"` badge; each entry can be deleted with confirmation + optimistic UI/rollback.
- **Subjects Tab**:
  - Semester switcher across active + existing semesters.
  - Add, inline edit (`name`, `type`), and delete subjects with client duplicate pre-check + optimistic UI. Deleting a subject warns that all logged attendance and portal sync data for that subject will be permanently removed (`ON DELETE CASCADE`).
- **Settings**:
  - Edit Profile (`name` max 100, `branch` with `BRANCH_SUGGESTIONS` autocomplete + free text, active `semester` `1..10`, `house` for `@gift.edu.in`).
  - Appearance controls (Theme: System/Dark/Light; Screen Scale `80%`–`120%`; Corner Radius `0dp`–`28dp`; Surface Blur `0`–`40`) + Reset to Default.
  - **Clear All Data**: Danger-zone action guarded by a **5-second countdown** confirmation dialog. Deletes all `attendance_logs`, `past_attendance`, and `subjects` across all semesters while keeping `profiles` intact.
  - **Log Out**: Signs out of Supabase Auth and clears local session.
- **Pinned Dashboard 4:3 Image**:
  - Stored in `profiles.dashboard_image_url`.
  - Accepts direct `http`/`https` image URLs or ImgBB HTML embed snippets (`<a href="..."><img src="https://i.ibb.co/..." /></a>`), extracting `<img src="...">` and rejecting viewer links (`ibb.co` / `www.ibb.co`).
  - Displays as an image-only `4:3` card once saved; double-tap re-opens the URL/embed editor.

---

## 5. Visual Design & Interaction Principles

- **Palette** (matching `/Users/aftab/ams/src/app/globals.css`):
  - Dark mode primary background: `#0A0A0A`, card surfaces `#171717` (`neutral-900/30..50`), borders `#262626` (`neutral-800`).
  - Light mode primary background: `#F5F5F7`, card surfaces `#FFFFFF`, text `#111114`.
  - Primary Accent: `#2563EB` (Blue 600) / `#3B82F6` (Blue 500).
  - Attendance Status: Present / Safe (`>= 75%`) = Emerald (`#10B981` / `#34D399` dark, `#059669` light); Absent / Warning (`< 75%`) = Red (`#EF4444` / `#F87171` dark, `#DC2626` light); Neutral (`0` held) = `#A3A3A3`.
- **Shape & Motion** (following `/Users/aftab/ams/SKILL.md` Apple Design principles):
  - Smooth squircle corners (`cornerRadius`, default `16dp`), clean edge-to-edge card hierarchy, translucent frosted bars where appropriate.
  - Instant touch-down feedback, critically damped interruptible springs (no overshoot by default, slight bounce only for momentum gestures), never lock out rapid consecutive taps, and respect reduced-motion preferences.

---

## 6. Navigation Structure (Mobile App)

- **Auth Flow**: Login (`College Email` + `Password`) <-> Sign Up -> Onboarding (if `!isProfileOnboarded`) -> Main App.
- **Main Tabs** (Bottom Navigation Bar, mirroring `NavigationBar.tsx`):
  1. **Today** (Mark Attendance, Overall %, Today's Log, Subject Breakdown, Pinned 4:3 Image)
  2. **Subjects** (Per-semester Theory/Lab CRUD)
  3. **History** (Semester Switcher, Semester Summary Card, Date-grouped expandable log accordion)
  4. **Sync** (Portal Sync baseline editor)
  5. **Settings** (Profile & Active Semester, Appearance, Clear All Data, Log Out)
  6. **Admin** (Shown only when `profiles.role == "admin"` — House management)

---

## 7. CI/CD Release Workflow & Signing Security

- **Workflow file**: `.github/workflows/release.yml` (adapted from `/Users/aftab/DeenBase-App/.github/workflows/release.yml`).
- **Trigger**: Pushing a git tag matching `v*.*.*` (e.g., `v1.0.0`).
- **Build & Sign flow**:
  1. Checks out repo (`fetch-depth: 0`), sets up **JDK 21** (Temurin) with Gradle cache.
  2. Writes `local.properties` (`sdk.dir`, `SUPABASE_URL`, `SUPABASE_ANON_KEY`).
  3. Decodes `KEYSTORE_BASE64` into temporary `keystore.jks`.
  4. Runs `./gradlew assembleRelease` -> `app/build/outputs/apk/release/app-release-unsigned.apk`.
  5. Signs & verifies `AttendanceTracker-${tag}.apk` via Android `apksigner`.
  6. Deletes `keystore.jks` and `local.properties` (`if: always()`).
  7. Generates user-facing release notes from git commits via Groq (`llama-3.3-70b-versatile`, falling back to raw commit logs if `GROQ_API_KEY` is absent/unavailable) and publishes a GitHub Release with the signed APK attached.
- **Required GitHub Repository Secrets**:
  - `KEYSTORE_BASE64`
  - `SIGNING_STORE_PASSWORD`
  - `SIGNING_KEY_PASSWORD`
  - `SIGNING_KEY_ALIAS`
  - `SUPABASE_URL` *(needed once Supabase config is wired into `app/build.gradle.kts`)*
  - `SUPABASE_ANON_KEY` *(needed once Supabase config is wired into `app/build.gradle.kts`)*
  - `GROQ_API_KEY` *(optional; workflow falls back to raw commits if omitted)*
- **Security Rules**:
  - Never commit `.jks` / `.keystore` files, keystore passwords, `local.properties`, or API keys to git.
  - Store the release keystore outside the repository (e.g. `~/keystores/`) and back it up safely—losing the key prevents updating existing installs without reinstalling.
