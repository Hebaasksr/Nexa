# NEXA – AI Use Log

| Stage / Week | Tool | Where Used | Purpose, and What We Did with the Output |
|---|---|---|---|
| Milestone 1 (Proposal) | ChatGPT | Proposal – project research | Used to research similar project-management apps (Pair Programmer use); the team wrote its own proposal. |
| Milestone 1 (Proposal) | ChatGPT | Proposal – features and UI ideas | Used to get suggestions for NEXA's features and user interface (Pair Programmer use). |
| Stage 1 | Claude | Stage 1 (Parts A–C) | Used as an assistant to format the template, refine the English phrasing of the screen descriptions, and organize the routing table structure. All core ideas, designs, and logical workflows were originally developed by the team. |
| Stage 2 | ChatGPT | GitHub Documentation – docs/style-guide.md | Assisted in organizing and formatting NEXA's existing design guidelines, including colors, typography, spacing, and UI components, into a Markdown file for GitHub documentation. The content was based on the team's original design decisions. |
| Milestone 2 — Stage 2 | ChatGPT (image generation) | Navigation Map — docs/navigation-map.png | Used to identify missing navigation flows and generate an updated navigation map image based on the team's original map and documented screens. The generated image was added to the report and GitHub repository. |
| Milestone 3 — Implementation (DRAFT – team to review) | Claude (Anthropic) | Android app – Firebase integration and screen wiring | Used to merge two copies of the project, connect Firebase Authentication, Cloud Firestore and Cloud Storage following our Milestone 3-A design (repositories, security rules, sample-data seeder), and replace mock data on the Dashboard, Calendar, Search, Notifications, Files, More and Profile screens with live data. [Team: describe what you reviewed, tested and changed.] |



## Final Submission – AI Use & Disclosure

| Member | AI tool | What it was used for | Files affected | How the output was checked |
|---|---|---|---|---|
| Heba Askar | Claude | Code | My screens | By the team |
| Munirah Albuainain | Gemini | Project Documentation (Sections 7 & 9), Final Submission Form. | Project Documentation (Sections 7 & 9), Final Submission Form. | Manually reviewed all generated text and verified its accuracy and consistency against app/build.gradle.kts, the repository, and the implemented screens. |
| Munirah Albuainain | Gemini | Assisted in troubleshooting UI/navigation issues, resolving Git/PR workflow conflicts, and debugging emulator testing behavior. | DashboardScreen.kt, CalendarScreen.kt, SearchScreen.kt, NotificationsScreen.kt | Manually reviewed the suggested fixes, built the project in Android Studio, and tested all affected screens and live Firebase flows on the emulator. |
| Fatimah Emad Alarfaj | ChatGPT / Codex | Reviewed the four assigned screens and drafted final documentation. | Project Documentation and Final Submission Form. | Compared wording with source at bdca6b6. Final student review and runtime checks are pending. |
| Ghaida Alqarni | Claude | Implementing the task screens, task management logic, navigation integration, and connecting task operations to Firebase. | TaskListScreen.kt, TaskDetailsScreen.kt, AddEditTaskScreen.kt, TaskRepository.kt, TasksViewModel.kt, MainActivity.kt | Tested my three screens and manually reviewed the code to understand its functionality and Firebase integration. |
| Ghaida Alqarni | ChatGPT | Assisted in writing the Introduction, Functional and Non-functional Requirements, purpose and main actions of my three screens, and refining the wording of the Testing section. | Project Documentation – Sections 1, 2, 4, and 6. | Manually reviewed the generated text and verified its accuracy and consistency with the implemented screens and previous milestone submissions. |
| Jawaher Hazazi | ChatGPT | Assisted in drafting and refining the Implementation section, interface descriptions, testing documentation, and contribution statements. | Project Documentation – Sections 4–8; Final Submission Form. | Reviewed and revised the wording to match the project files and assigned work. |
| Jawaher Hazazi | ChatGPT | Helped generate and revise project interface code and provided guidance on navigation integration and GitHub uploads. | ProjectsScreen.kt, AddEditProjectScreen.kt, ProjectDetailsScreen.kt, FilesScreen.kt; earlier JoinProjectScreen.kt and MainActivity.kt integration changes. | Compared the interfaces with the designs and tested project actions and navigation on the Pixel 8 API 37.1 emulator. |
