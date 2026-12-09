# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

NEXA is a university course project (CSC 402 – Mobile Application Programming, Team 05). It is an Android app that helps students manage group projects: projects, tasks, deadlines, team members, files, chat, a calendar and notifications. `README.md` lists the feature scope (Must / Should / Could have). `docs/` holds the milestone deliverables: wireframes, navigation map, `style-guide.md`, `jetpack-components.md`, the database design (`docs/database/`) and `ai-use-log.md`.

## Build & run

Single Gradle module `:app`, Kotlin + Jetpack Compose (Material 3), AGP 9.4 (built-in Kotlin), compileSdk/targetSdk 37, minSdk 26. Versions are in `gradle/libs.versions.toml`; `app/build.gradle.kts` also hard-codes material-icons-extended and navigation-compose.

```
./gradlew assembleDebug        # build (gradlew.bat on Windows cmd/PowerShell)
./gradlew installDebug         # install on a connected device/emulator
./gradlew lint
```

**`app/google-services.json` is required** (Firebase project `nexa-8fbb1`). It is gitignored; download it from the Firebase console (Project settings → Your apps → Android app `com.nexa.app`). Without it the `google-services` plugin fails the build.

There are no test source sets yet.

## Architecture

UI → ViewModel → Data (repositories) → Firebase, following `docs/database/Team05_M3A_Database (1).pdf`.

- **`MainActivity.kt`** is the wiring hub. It owns the single `NavHost` and binds every screen's callbacks to ViewModel methods and `nav.navigateTo…()` calls. The start destination is Login or Home depending on the Firebase session; a `LaunchedEffect(signedIn)` moves between the auth screens and Home on sign-in/sign-out. It also shows Firestore errors (`DataErrors`) in a snackbar.
- **`AppRoutes.kt` / `AppNavigation.kt`**: route strings and `NavController.navigateTo…()` helpers. `task_new` takes an optional `project` query argument; `project_tasks/{projectId}` and `project_files/{projectId}` are project-scoped lists.
- **`NexaViewModel`** (AndroidViewModel) builds one `StateFlow<NexaUiState>` from Firebase: auth user → the user's `projectMembers` → (projects, members + users, invitations, chat, files, notifications). Workspace listeners restart only when the set of project ids changes (`WorkspaceKey`). It also handles account actions (sign in/up, reset, change password, delete), projects (create/edit/archive/leave, join by code, invitations), chat (with Storage attachments), files and notification read state. Notification preferences and read state of on-device reminders live in SharedPreferences (`nexa_settings`).
- **`TasksViewModel`** holds tasks + comments for the user's projects. MainActivity calls `bind(TaskDirectory(...))` so it can map ids ↔ names (screens and forms work with names; Firestore stores `projectId`/`assigneeId`).
- **`data/`** — `AuthRepository`, `ProjectRepository`, `TaskRepository`, `FileRepository`, `ChatRepository`, `NotificationRepository`, `DemoSeeder` ("Load sample projects"). `FirebaseSupport.kt` has `await()`, `observe()` (snapshot listener → Flow), `perProject()` and date helpers (due dates are stored at local noon). Writes go to Firestore's cache first, so the UI updates immediately; failures are reported through `DataErrors`.
- **`data/model/FirestoreModels.kt`** — one data class per M3A collection with hand-written `toMap()` / `DocumentSnapshot.toX()` mapping. Field names follow the M3A data dictionary; fields added beyond it are marked "Extra" (task `category`/`checklist`, comment `projectId`, file `sizeBytes`/`contentType`, invitation `projectName`/`invitedByName`, membership `invitationId`).
- **Queries** use one equality filter per project (`perProject`) so every query is provable by the security rules, and no composite indexes are needed. Sorting happens on the device.
- **`NexaModels.kt`** — UI models (`NexaTask`, `ProjectChannel`, `TeamMember`, …). **`NexaLogic.kt`** — plain Kotlin helpers with no Android imports (project progress from tasks, deadline/invitation notifications, calendar grid, search highlighting, validation).
- **Security rules**: `firestore.rules` and `storage.rules` at the repo root. Paste them into the Firebase console (Firestore → Rules, Storage → Rules) and publish.
- **Bottom navigation**: tab 0 = Home, 1 = Tasks, 2 = centre "New" button (`onNew` → `NewItemSheet`), 3 = Calendar, 4 = More. `NexaBottomNavigationBar` is in `DashboardScreen.kt`.
- **Shared UI**: `NexaTheme.kt` (theme, `NexaHeader`, `NexaWorkspacePage`, `NexaCard`, `Avatar`); badges and `NewItemSheet` in `TaskListScreen.kt`. Palette follows `docs/style-guide.md`.

## Not done yet (from the M3A plan)

- Room cache (`ProjectDao`, `TaskDao`) — Firestore's built-in offline cache is used instead for now.
- DataStore — settings use SharedPreferences.
- Firebase Cloud Messaging push reminders — deadline reminders are computed on the device and shown in Notifications.
