# What changed (Milestone 3 – Firebase integration)

## Merged
- Code from the newer copy (it has `AppRoutes.kt` / `AppNavigation.kt`, which the other copy was missing — that caused the ~98 errors in `MainActivity.kt`).
- `docs/`, `README.md`, proposal and AI-use-log files from the database copy.

## Firebase (follows docs/database M3-A design)
- Gradle: `google-services` plugin 4.6.0, Firebase BoM 35.2.0 (Auth, Firestore, Storage).
- `data/` layer: AuthRepository, ProjectRepository, TaskRepository, FileRepository, ChatRepository, NotificationRepository, DemoSeeder.
- `data/model/FirestoreModels.kt`: the 9 M3A collections with the same field names. Extra fields beyond M3A are marked "Extra" in the code.
- `firestore.rules`, `storage.rules`: security rules from M3A section 6 (publish them in the Firebase console).

## Fixed
- Notifications screen crashed when navigating away (`rememberSaveable` on a list that can't be saved).
- Login was not checked (any email worked) and the app opened on Home without signing in.
- Projects, chat, invitations and files were lost when the app closed.
- Member names with trailing spaces didn't match task assignees.
- Bottom navigation bar sat under the gesture/navigation bar.

## Screens now using live data
- Home: your name, greeting, date, counts, projects with real progress, search opens Search.
- Calendar: real month/week/day views from task due dates; arrows and Today work.
- Search: searches tasks, projects and files.
- Notifications: deadline reminders, assignments, comments, @mentions, invitations; mark as read.
- Files: upload from the phone to Cloud Storage, open, filter, sort, remove.
- Projects: join with a code, accept/decline invitations, archive, leave, sample data.
- Project details: progress, next deadline, join code (copy), add task, chat.
- Task details: status (To Do / In Progress / Completed), add/remove checklist items, comments with names.
- More, Profile & Settings: real account; change name/password, reset password, sign out, delete account.

## Not done yet
- Room cache and DataStore from the M3A plan (Firestore's offline cache and SharedPreferences are used for now).
- Push notifications (FCM).
