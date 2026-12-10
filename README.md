# NEXA

## Mobile Application Programming – CSC 402

NEXA is a mobile application designed to help university students manage collaborative academic projects in one centralized platform.

## Project Overview

University students often manage group projects using separate messaging platforms, file-sharing services, and calendars. This can lead to unclear responsibilities, missed deadlines, and difficulties tracking project progress.

NEXA brings essential project management activities together in one mobile application, helping students organize their work, communicate more effectively, and keep track of their project progress.

## Target Users

NEXA is primarily designed for university students who frequently work on collaborative academic projects.

The application helps students:

- Organize project tasks
- Assign responsibilities
- Track project progress
- Manage deadlines
- Share project files
- Stay updated on important activities

## Core Features

### User Registration & Login
Students can create an account and securely log in to access their projects.

### Create & Manage Projects
Users can create projects, add project details, and manage their active projects.

### Join Project / Team
Students can join a project using a project code or invitation.

### Task Management
Team members can create, assign, edit, and complete tasks.

### Task Deadlines
Users can set deadlines for tasks and view upcoming deadlines.

### Project Progress Tracking
The application displays overall project progress based on completed and remaining tasks.

### Team Members
Users can view team members and their assigned responsibilities.

### File Sharing
Team members can upload and access files related to their project.

### Notifications & Reminders
Users receive reminders about upcoming deadlines and task updates.

### Project Calendar
Users can view project deadlines and important dates in a calendar.

### Task Comments
Team members can comment on tasks to discuss updates or requirements.

### Dashboard
The dashboard provides an overview of active projects, pending tasks, completed tasks, and upcoming deadlines.

### Profile Management
Users can view and update their profile information.

### Search & Filter Tasks
Users can search and filter tasks by status, deadline, or assigned member.

### Project Activity Log
The activity log displays recent project activities such as completed tasks, new files, and task assignments.

## Project Team

| Name | Student ID |
|---|---|
| Fatimah Emad Alarfaj | 2240007580 |
| Ghaida Hashem AlQarni | 2240004359 |
| Jawaher Shaya Hazazi | 2240006281 |
| Munirah Hassan Albuainain | 2240007600 |
| Heba Khaleed Askar | 2240006064 |

## Project Information

- **Course:** CSC 402 – Mobile Application Programming
- **Group:** 5
- **Project Title:** NEXA
- **Instructor:** Dr. N. ALQahtani
- **Submission Date:** 10/09/2026

## Project Scope

The Minimum Viable Product (MVP) focuses on providing students with the essential tools needed to organize and track collaborative academic projects.

### Must Have
- User Registration & Login
- Create & Manage Projects
- Join Project / Team
- Task Management
- Task Deadlines
- Project Progress Tracking
- Team Members
- Dashboard

### Should Have
- File Sharing
- Notifications & Reminders
- Project Calendar
- Task Comments

### Could Have
- Profile Management
- Search & Filter Tasks
- Project Activity Log

## AI Use

AI tools are used as development aids and pair-programming assistants.

The team uses AI for:

- Researching similar project-management applications
- Getting suggestions for NEXA features and user interface
- Troubleshooting coding errors

All AI-generated suggestions are reviewed, verified, and modified by team members before being used in the project.

## Repository

This repository contains the development work and documentation for the NEXA mobile application.

---
## Milestone 2 – UI/UX Design & System Architecture

This milestone focuses on designing the NEXA user interface, defining the application navigation flow, and planning the system architecture using Jetpack Compose and Android Jetpack components.

### UI/UX Design

The NEXA prototype includes 21 wireframes covering the application's main screens, user interactions, and interface states.

- [UI Wireframes](docs/wireframes/)
- [Navigation Map](docs/navigation-map.png)
- [Style Guide](docs/style-guide.md)
- [Figma Prototype](https://www.figma.com/design/kHE5HexxH6KgkDjKnfB4qH/NEXA-%E2%80%94-HCI-7-Mobile-Interfaces?node-id=1-305&t=AZzmxsAwJhDWcodN-0)

  
### System Architecture

NEXA follows a planned three-layer architecture:

- **UI Layer:** Jetpack Compose screens and ViewModels.
- **Domain Layer:** Business logic, data models, and use cases.
- **Data Layer:** Repositories, Firebase services, Room, and DataStore.

The architecture uses Unidirectional Data Flow (UDF) to manage user events and UI state.

- [Architecture Diagram and Documentation](docs/NEXA%20%E2%80%93%20App%20Architecture.pdf)

### AI Use Documentation

AI assistance used during project development and documentation is recorded in the AI Use Log.

- [AI Use Log](docs/ai-use-log.md)

### Documentation Structure

The `docs/` directory contains NEXA's Milestone 2 design and architecture documentation:

- `wireframes/` – UI screen designs and interface states.
- `navigation-map.png` – Application navigation flow.
- `style-guide.md` – Colors, typography, spacing, and UI components.
- `ai-use-log.md` – AI assistance documentation.
- `NEXA – App Architecture.pdf` – System architecture diagram and explanation.


---
## Milestone 3 – Running the app with Firebase

The app uses **Firebase Authentication**, **Cloud Firestore** and **Cloud Storage** (project `nexa-8fbb1`), following the Milestone 3-A database design in `docs/database/`.

1. **Add `google-services.json`** — Firebase console → Project settings → Your apps → Android app `com.nexa.app` → download, then place it in the `app/` folder. (It is gitignored, so each team member adds their own copy.)
2. **Enable the services** in the Firebase console: Authentication → Sign-in method → *Email/Password*; Firestore Database; Storage.
3. **Publish the security rules** — copy `firestore.rules` into Firestore → Rules, and `storage.rules` into Storage → Rules, then press *Publish*.
4. **Build and run** from Android Studio (*Sync Project with Gradle Files*, then Run).
5. **Try it** — create an account, then use *Projects → Load sample projects* (or *Profile & Settings → Load sample projects*) to add demo data. Share a project's join code so teammates can use *Join with a code*, or invite them by email from the Team screen.


---

**NEXA – Where teamwork becomes organized.**
