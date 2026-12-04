# University IT Help Desk — Project Submission Checklist

**Course:** CST 250 (Computer Science II), Roosevelt University  
**Group:** Group 2 (Anthony Barcenas, Audelina Vargas, Henry Barrientos)  
**Repository:** [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem)  
**Branch:** `main`  

> [!NOTE]
> **Classroom Prototype Notice:** This checklist tracks an educational prototype developed for CST 250 (Computer Science II) at Roosevelt University to demonstrate Java collections, sorting algorithms, REST API integration, and database persistence. It is designed for classroom demonstration and evaluation, not as a hardened production system.

This document tracks all completed project requirements and remaining submission tasks for the CST 250 Group 2 final project. Items marked with `[x]` represent verified, implemented, and tested capabilities. Items marked with `[ ]` represent remaining submission or administrative tasks.

---

## 1. Backend Architecture & Spring Boot (`[x]` Completed)

- [x] **Spring Boot Framework Migration:** Successfully transformed original Java console application into Spring Boot 3.2.5 web application.
- [x] **Layered Architecture:** Clear separation of concerns between Controllers (`AuthController`, `TicketController`), Service (`HelpDeskService`), Domain Logic (`HelpDeskSystem`), and Persistence (`UserRepository`, `TicketRepository`).
- [x] **RESTful API Endpoints:** Implemented JSON REST endpoints for ticket creation, retrieval, priority queue processing, status modification, closing with notes, and user session management.
- [x] **Role-Based Authorization:** Strict server-side validation enforcing requester and staff permissions (students/faculty cannot process or close tickets).
- [x] **Input Validation & Error Handling:** Validated ticket titles, descriptions, categories, priority levels, and mandatory resolution notes; returns standard HTTP status codes (`400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`).
- [x] **Password Hashing:** Implemented BCrypt hashing via `BCryptPasswordEncoder` to prevent storing plaintext passwords in the database.
- [x] **Console Fallback Main:** Maintained original `Main.java` console application logic for terminal-based operation.

---

## 2. Core Data Structures & Algorithms (`[x]` Completed)

- [x] **PriorityQueue Implementation (`openQueue`):** Custom two-level comparator prioritizing urgency rank (`HIGH(1)` > `MEDIUM(2)` > `LOW(3)`).
- [x] **FIFO Ordering for Equal Priorities:** Comparator secondary tie-breaker orders identical-priority tickets by `submissionOrder`, guaranteeing first-in, first-out processing.
- [x] **PriorityQueue Invariant Maintenance:** Only `OPEN` tickets enter the queue; polled tickets transition to `IN_PROGRESS` and exit the queue.
- [x] **HashMap Lookup Complexity (`ticketsByID`):** Average-case $O(1)$ retrieval of tickets by unique integer ID in `HelpDeskSystem.searchByID()` (worst-case $O(n)$ under collisions).
- [x] **HashMap User Registry (`users`):** Average-case $O(1)$ retrieval of user records by integer ID in `HelpDeskSystem.getUser()` (worst-case $O(n)$ under collisions).
- [x] **ArrayList Historical Storage (`allTickets`):** Complete chronological audit trail supporting category search, user filtering, and sorting.
- [x] **Selection Sort Implementation (`sortByPriority`):** Implemented in `HelpDeskSystem.sortByPriority()`; sorts a detached copy of `allTickets` in $O(n^2)$ time with in-place swaps, preserving original history and queue state.

---

## 3. Frontend & Google Stitch UI Integration (`[x]` Completed)

- [x] **Google Stitch UI Foundation:** Preserved Google Stitch UI design (Audelina Vargas) from `code.html` / `screen.png`, including layout, color schemes, typography, and responsive cards.
- [x] **Student Dashboard (`REQUESTER`):** Ticket submission form with category dropdown, priority selector, live "My Tickets" table, and search.
- [x] **Faculty Dashboard (`REQUESTER`):** Specialized "Classroom Issues" view for urgent lecture hall and lab equipment requests.
- [x] **IT Technician Dashboard (`STAFF`):** Complete queue management view with active ticket counts, priority badges, and inline status modifiers.
- [x] **⚡ Process Next Ticket Action:** One-click automated polling of highest-priority ticket from the queue with automatic technician assignment.
- [x] **Sort by Priority Button ("↕️ Sort by Priority"):** UI trigger invoking backend Selection Sort algorithm to reorder the displayed ticket queue.
- [x] **Ticket Search by ID:** Search bar; when searching for a nonexistent ID (e.g., `#9999`), no matching tickets appear and the application remains fully functional.
- [x] **Ticket Priority & Category Filters:** Interactive pills (`All`, `High`, `Medium`, `Low`) and category dropdown for instant filtering.
- [x] **Mandatory Resolution Note Modal ("Close Ticket" / "Confirm & Mark CLOSED"):** Modal dialog enforcing non-empty resolution notes before tickets can be closed.
- [x] **Closed Tickets Archive ("📁 View Closed Archive"):** Dedicated archive view displaying resolution notes, closing timestamps, and resolving technicians.
- [x] **Role Switcher & Authentication:** Demo user switcher and authentication banner enabling rapid role-switching between Student, Faculty, and Staff.

---

## 4. Database & Persistence (`[x]` Completed)

- [x] **H2 Database Persistence (Verified Development):** Embedded file-based relational database configured at `HelpDesk/data/helpdesk.mv.db`.
- [x] **Persistence Verification Across Restarts:** Verified that tickets, users, and resolution notes remain fully intact after stopping and restarting the Spring Boot server.
- [x] **Spring Data JPA & Hibernate Entities:** Object-Relational Mapping for `User` and `Ticket` entities with auto-generated schemas (`ddl-auto=update`).
- [x] **Automatic Data Seeding:** Startup initialization safely seeds default student, faculty, and technician accounts if not already present.
- [ ] **PostgreSQL Production Deployment (Alternative / Unverified):** Configured in `application.properties` as an architectural template, but not verified as an active local deployment.

---

## 5. Functionality Testing & Verification (`[x]` Completed)

- [x] **Automated JUnit 5 Test Suite (7/7 Passing):**
  - [x] Context loads successfully (`contextLoads`)
  - [x] Ticket submission enqueues with correct properties (`testTicketSubmission`)
  - [x] PriorityQueue processes HIGH before MEDIUM and LOW (`testPriorityOrdering`)
  - [x] FIFO tie-breaking for identical priority tickets (`testFifoForEqualPriority`)
  - [x] Non-staff authorization blocking (`testStaffAuthorizationRules`)
  - [x] Mandatory resolution note requirement on close (`testResolutionNoteRequirement`)
  - [x] Selection Sort by priority verification (`testSelectionSortByPriority`)
- [x] **Manual Testing Session (16/16 Passed — Nov 29, 2026):**
  - [x] Test 1: Student ticket submission
  - [x] Test 2: H2 database persistence after server restart
  - [x] Test 3: Technician dashboard loading and metrics
  - [x] Test 4: Automatic technician assignment upon processing
  - [x] Test 5: FIFO ordering between equal-priority tickets
  - [x] Test 6: Automatic OPEN to IN_PROGRESS status updates
  - [x] Test 7: Ticket closing workflow
  - [x] Test 8: Closed Tickets Archive rendering
  - [x] Test 9: Resolution note persistence and display
  - [x] Test 10: HIGH, MEDIUM, and LOW priority processing order
  - [x] Test 11: Empty PriorityQueue handling
  - [x] Test 12: Priority sorting via Selection Sort ("↕️ Sort by Priority")
  - [x] Test 13: Priority filtering via UI pills (`All`, `High`, `Medium`, `Low`)
  - [x] Test 14: Ticket search by ID; no matching tickets appear for nonexistent ID #9999 and the application remains fully functional
  - [x] Test 15: Read-only closed ticket protection through the UI
  - [x] Test 16: Faculty dashboard and ticket submission

---

## 6. Project Documentation (`[x]` Completed)

- [x] **Root README (`README.md`):** Complete project documentation covering overview, team contributions, architecture, data structures, REST APIs, H2 persistence, and setup commands.
- [x] **Module README (`HelpDesk/README.md`):** Comprehensive module guide with updated file status table, data structure breakdowns, and macOS/Windows instructions.
- [x] **Project Checklist (`PROJECT_CHECKLIST.md`):** Completed vs. remaining submission tasks tracked with checkboxes.
- [x] **Development Log (`DEVELOPMENT_LOG.md`):** Verified Git history milestones, automated test results, and detailed manual testing logs.

---

## 7. Remaining Submission & Finalization Tasks (`[ ]` Pending)

- [ ] **PRD Finalization:** Review and finalize the formal Product Requirements Document (PRD) with all three active Group 2 members.
- [ ] **GitHub Repository Ownership & Access:** Repository ownership transferred to `anthony9879/cst-250HelpDeskSystem` and local remote updated; active team members have been invited as GitHub collaborators, but invitation acceptance remains pending verification.
- [x] **Push & Pull Request Merge:** Pushed `feature/stitch-ui-integration` to GitHub, opened Pull Request #1, and successfully merged into `main` branch.
- [x] **Clean Clone Verification & Automated Tests:** Cloned repository to a separate directory on the same development MacBook; application startup and tests were verified using `bash mvnw` (executable permission on `HelpDesk/mvnw` has since been corrected to mode `100755`); confirmed 7/7 automated tests passing (7 tests run, 0 failures, 0 errors, 0 skipped).
- [ ] **Submission ZIP Archive Preparation:** Package the final project ZIP archive according to the professor's submission requirements, including:
  - Final PRD (Product Requirements Document)
  - GitHub repository link ([https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem))
  - `PROJECT_CHECKLIST.md`
  - `DEVELOPMENT_LOG.md`
  - Complete application source tree (optional in submission ZIP unless explicitly required by the professor; excludes `target/` build directory and `.mv.db` database locks).
- [ ] **Live Demonstration Rehearsal:** Practice the group demonstration workflow:
  1. Student submitting low and medium tickets.
  2. Faculty submitting an urgent high-priority classroom ticket.
  3. Technician viewing queue and demonstrating PriorityQueue urgency ordering.
  4. Technician running Selection Sort ("↕️ Sort by Priority").
  5. Technician closing a ticket with resolution notes ("Confirm & Mark CLOSED") and reviewing the Closed Archive ("📁 View Closed Archive").
  6. Server restart demonstrating persistent state in H2.
- [x] **Current Codebase Status:** Successfully merged into `main`, fresh-clone verified on development MacBook, executable permissions corrected to mode `100755` on `HelpDesk/mvnw`, and functionally validated.

---

## 8. Final Cloud Deployment Update (`[x]` Completed — Dec 4, 2026)

- [x] **Deployment Date & Platform:** Successfully deployed on **December 4, 2026** to the **Render free tier** using the multi-stage **Docker** configuration (`HelpDesk/Dockerfile`).
- [x] **Live Cloud URL:** [https://cst-250helpdesksystem.onrender.com/](https://cst-250helpdesksystem.onrender.com/)
- [x] **Deployment Branch & Commit:** Deployed from the dedicated **`deployment/render`** branch at latest application commit **`43a4448`** (following security hardening in `36379a8`); the finalized **`main`** branch remains unchanged at `23b278c`.
- [x] **Dynamic UI & Profile Corrections:** Replaced static dashboard headings and profile labels so authenticated users' actual names, IDs, and account details render dynamically across Student, Faculty, and IT Staff views.
- [x] **Automated Test Verification:** **33 / 33 automated tests passed** (`0 failures`, `0 errors`, `0 skipped`) covering core domain algorithms (`HelpDeskApplicationTests`), API security & authorization (`SecurityAndRenderProfileTests`), and Render cloud profile checks (`RenderContextProfileTest`).
- [x] **Live Manual Browser Verification:** Manually verified all three user dashboards (Student, Faculty, and IT Staff) along with ticket submission, priority queue processing, ticket closure with mandatory resolution notes, and the Closed Tickets Archive on the hosted Render service.
- [x] **Ephemeral Cloud Storage Behavior:** Configured Render (`render` profile) with a temporary in-memory H2 database that automatically resets and re-seeds demonstration data whenever the hosted application restarts or spins down.
