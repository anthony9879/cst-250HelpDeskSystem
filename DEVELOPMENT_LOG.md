# University IT Help Desk System — Development & Verification Log

**Course:** CST 250 (Computer Science II), Roosevelt University  
**Group:** Group 2 (Active: Anthony Barcenas, Audelina Vargas, Henry Barrientos)  
**Repository:** [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem)  
**Branch:** `main`  

> [!NOTE]
> **Classroom Prototype Notice:** This development log documents the implementation, automated verification, and manual testing of an educational prototype developed for CST 250 (Computer Science II) at Roosevelt University. It is designed for classroom demonstration and evaluation, not as a hardened production system.

---

## 1. Project Development Milestones

This log documents verified development milestones derived from the Git history and testing records of the CST 250 Group 2 University IT Help Desk project.

### Milestone 1: Initial Console Application & Core Data Structures
**Date Range:** October 26, 2026 – October 27, 2026  
**Primary Contributors:** Luke Levesque (`Diablo-Rojo27`), Anthony Barcenas (`anthony9879`)

* **`86eafd0` (2026-10-26):** Initial repository setup and base project scaffolding.
* **`4c0c476` (2026-10-26):** Initial Java class file structure upload.
* **`52dc69b` (2026-10-26):** Code cleanup, formatting, and structural comments.
* **`03ef431` (2026-10-26):** Implementation of user role models (`Role.java`, `User.java`) defining `REQUESTER` and `STAFF`.
* **`1f2a406` (2026-10-26):** Menu cleanup in `Main.java`.
* **`300b3e3` (2026-10-26):** Implementation of `Ticket.java` model, constructors, urgency levels (`Priority.java`), and lifecycle states (`Status.java`).
* **`3683ef0` (2026-10-26):** Initial `HelpDeskSystem.java` engine integrating Java Collections:
  * `PriorityQueue<Ticket> openQueue` prioritizing tickets by `Priority.getRank()` and `submissionOrder`.
  * `HashMap<Integer, Ticket> ticketsByID` enabling average-case $O(1)$ ticket lookups (worst-case $O(n)$ under collisions).
  * `ArrayList<Ticket> allTickets` maintaining sequential history and category filtering.
  * In-place Selection Sort (`sortByPriority`) implementation.
* **`b68f448` (2026-10-27):** Completion of console-based interactive menus in `Main.java`.
* **`0eaa8f6` (2026-10-27):** Added `getOpenQueueSize()` method to track waiting queue length.
* **`01410a2` (2026-10-27):** Updated `Ticket.toString()` to output mandatory resolution notes when closed.

---

### Milestone 2: Spring Boot Architecture & JPA Persistence
**Date Range:** November 16, 2026  
**Primary Contributor:** Anthony Barcenas

* **`6a28917` (2026-11-16):** Repaired truncated lines in `HelpDeskSystem.java` and restored full collection management methods.
* **`acee686` (2026-11-16):** Added root and module `.gitignore` rules for Maven, IDE metadata, and database files.
* **`f121e4d` (2026-11-16):** Architectural transformation from console Java app to Spring Boot 3.2.5 web application:
  * Integrated Spring Web MVC (`@RestController`) with JSON serialization.
  * Added JPA entities for `User` and `Ticket`, generating database tables via Hibernate ORM.
  * Created `UserRepository` and `TicketRepository` interfaces extending `JpaRepository`.
  * Implemented `HelpDeskService` to bridge JPA database persistence with in-memory `HelpDeskSystem` data structures (`PriorityQueue`, `HashMap`, `ArrayList`).
  * Created `AuthController` and `TicketController` providing RESTful API endpoints.
  * Configured embedded H2 file-based persistence (`data/helpdesk.mv.db`) under the `dev` profile.
  * Integrated Spring Security's `BCryptPasswordEncoder` for credential hashing.
  * Set up initial single-page HTML/CSS interface with live ticket submission and polling.
  * Implemented Maven Wrapper (`mvnw` and `mvnw.cmd`) eliminating the need for a global Maven installation (still requiring Java 21+ and initial dependency downloads from Maven Central).
  * Provided Windows startup instructions alongside verified macOS startup commands.

---

### Milestone 3: Google Stitch UI Integration
**Date Range:** November 22, 2026  
**Primary Contributor:** Anthony Barcenas

* **`d08224d` (2026-11-22):** Integrated the final UI design exported from **Google Stitch** (`code.html` and `screen.png`):
  * Integrated Google Stitch UI design (Audelina Vargas), responsive styling, and custom Tailwind CSS theme.
  * Developed multi-role dashboard views:
    * **Student View:** Ticket submission with priority selector, live "My Tickets" table, and search.
    * **Faculty View:** Dedicated "Classroom Issues" view for lecture hall AV/projector urgency.
    * **IT Staff View:** Real-time queue metrics, "⚡ Process Next Ticket" button, "↕️ Sort by Priority" button (running backend Selection Sort), priority filtering pills (`All`, `High`, `Medium`, `Low`), and ticket search bar.
  * Implemented "Close Ticket" modal ("Confirm & Mark CLOSED") enforcing mandatory resolution notes before permanently closing tickets.
  * Integrated Closed Tickets Archive table accessed via "📁 View Closed Archive".
  * Created dynamic user/role switcher for seamless live demonstration of student, faculty, and technician roles.
  * Updated `HelpDeskService` with `seedUserIfMissing()` to safely initialize pre-configured demo user accounts (`reese.kruschke@university.edu`, `luke.levesque@university.edu`, `e.martinez@cs.university.edu`) into existing databases.

---

### Milestone 4: Repository Transfer, GitHub Merge & Clean-Clone Verification
**Date:** November 29, 2026  
**Primary Contributor:** Anthony Barcenas (`anthony9879`)

* Transferred repository ownership to `anthony9879/cst-250HelpDeskSystem` and updated local Git remotes to point to [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem).
* Invited active team members as GitHub collaborators (invitation acceptance remains pending verification).
* Pushed `feature/stitch-ui-integration` to GitHub, opened Pull Request #1, and successfully merged the complete application into the `main` branch (commit `818070f`).
* Strengthened the root `.gitignore` to prevent committing local environment files, secret overrides, IDE metadata, and database files.
* Verified complete application build, startup, and automated test execution on a fresh clone in a separate directory on the same development MacBook using `bash mvnw`:
  * **Automated test suite:** 7 tests run, 0 failures, 0 errors, 0 skipped (100% pass rate).
* Corrected executable permissions on the Maven Wrapper (`chmod +x HelpDesk/mvnw`) to mode `100755` in Git so future executions do not require explicit `bash` invocation.
* Preserved all 16 manual test scenarios and verified results from the November 29, 2026 testing session.

---

## 2. Automated Testing Suite

**Execution Command:** `./mvnw test -Dspring-boot.run.profiles=dev`  
**Test File:** `src/test/java/helpdesk/HelpDeskApplicationTests.java`  
**Framework:** JUnit 5 (Jupiter), Spring Boot Test Context Runner  
**Outcome:** **7 / 7 Tests Passing (100% Success)**  
**Verified Execution Run (2026-11-22 20:34:09):**
* `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`
* `Time elapsed: 2.584 s`
* `Maven build status: BUILD SUCCESS (total time: 4.253 s)`
* *(Note on concurrent execution: Running the automated test suite requires that the local development server be stopped first; running tests concurrently while the application server is active triggers an H2 file locking exception on `data/helpdesk.mv.db`).*

| # | Test Method | Requirement Verified | Status |
| :-: | :--- | :--- | :-: |
| 1 | `contextLoads()` | Spring Boot application context loads with dev profile and H2 datasource. | **PASSED** |
| 2 | `testTicketSubmission()` | Submitting a ticket sets ID > 0, status `OPEN`, assigned category, priority, and enqueues to `PriorityQueue`. | **PASSED** |
| 3 | `testPriorityOrdering()` | `PriorityQueue` correctly prioritizes `HIGH` priority before `MEDIUM` and `LOW`, updating status to `IN_PROGRESS` upon polling. | **PASSED** |
| 4 | `testFifoForEqualPriority()` | When two tickets have identical `HIGH` priority, the ticket submitted first (`lower submissionOrder`) is processed first. | **PASSED** |
| 5 | `testStaffAuthorizationRules()` | Requesters (students/faculty) attempting staff actions (`processNextTicket`, `updateStatus`) are rejected with `IllegalArgumentException`. | **PASSED** |
| 6 | `testResolutionNoteRequirement()` | Closing a ticket without a resolution note throws `IllegalArgumentException`; valid note transitions ticket to `CLOSED`. | **PASSED** |
| 7 | `testSelectionSortByPriority()` | `HelpDeskSystem.sortByPriority()` successfully reorders tickets from `HIGH` (Rank 1) to `LOW` (Rank 3) with tie-breaking. | **PASSED** |

---

## 3. Manual Testing & System Verification Session

**Conducted By:** Anthony Barcenas  
**Date:** November 29, 2026  
**Environment:** macOS (Apple Silicon), Temurin OpenJDK 21 LTS, Spring Boot 3.2.5, H2 File Database  
**URL:** `http://localhost:8080`  
**Result:** **16 / 16 Manual Tests Passed**

### Summary of Manual Tests & Verified Results

| # | Test Scenario | Verified Behavior | Status |
| :-: | :--- | :--- | :-: |
| 1 | **Student Ticket Submission** | Form accepts title, category, description, and priority; persists ticket and updates student table. | **PASSED** |
| 2 | **H2 Database Persistence** | All submitted tickets, user profiles, and statuses remain saved after full application shutdown and restart. | **PASSED** |
| 3 | **Technician Dashboard** | Metrics display accurate counts for Active Tickets, High Priority, In Progress, and Closed Archive. | **PASSED** |
| 4 | **Automatic Technician Assignment** | Polling the queue assigns the currently logged-in technician's name to the ticket. | **PASSED** |
| 5 | **FIFO Ordering for Equal Priority** | Earlier submitted ticket is processed before later submitted ticket when both have the same priority. | **PASSED** |
| 6 | **Automatic OPEN $\rightarrow$ IN_PROGRESS** | Polling the queue transitions the ticket's state immediately from `OPEN` to `IN_PROGRESS`. | **PASSED** |
| 7 | **Ticket Closing** | Tickets can be transitioned to `CLOSED` only through the resolution modal. | **PASSED** |
| 8 | **Closed Tickets Archive** | Closed tickets immediately appear in the Closed Archive with resolution details and timestamps. | **PASSED** |
| 9 | **Resolution Note Saving** | Mandatory resolution notes are persisted and rendered in the archive table. | **PASSED** |
| 10 | **HIGH, MEDIUM, LOW Priority Processing** | Highest urgency tickets are dequeued before lower urgency tickets regardless of submission order. | **PASSED** |
| 11 | **Empty PriorityQueue Handling** | Polling an empty queue displays an alert indicating no open tickets remain, without crashing. | **PASSED** |
| 12 | **Priority Sorting (Selection Sort)** | Clicking "↕️ Sort by Priority" invokes backend Selection Sort algorithm and reorders displayed queue. | **PASSED** |
| 13 | **Priority Filtering** | Clicking priority pills (`All`, `High`, `Medium`, `Low`) filters queue tickets dynamically. | **PASSED** |
| 14 | **Ticket Search by ID** | Searching for existing IDs filters the table; searching nonexistent IDs results in no matching tickets appearing, with the application remaining fully functional. | **PASSED** |
| 15 | **Read-Only Closed Ticket Protection** | Closed tickets in the UI disable editing or status re-opening controls. | **PASSED** |
| 16 | **Faculty Dashboard & Submission** | Faculty dashboard allows rapid submission of classroom/lab issues and tracks active status. | **PASSED** |

---

## 4. Specific Testing Evidence & Scenarios

### Evidence A: Database Persistence Across Server Restart (Test 2)
* **Pre-restart:** Ticket **#49** was submitted with title *"Database Persistence Test"* and priority `HIGH`.
* **Action:** The Spring Boot application server was completely terminated (`SIGINT` / process shutdown).
* **Post-restart:** The server was relaunched using `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.
* **Verification:** Upon browser refresh at `http://localhost:8080`, Ticket **#49** was fully preserved in the database (`data/helpdesk.mv.db`), remained in the queue with status `OPEN`, and retained all original fields.

### Evidence B: FIFO Tie-Breaking Between Equal-Priority Tickets (Test 5)
* **Setup:** Ticket **#17** and Ticket **#49** were both waiting in the `PriorityQueue` with equal `HIGH` priority, with Ticket **#17** having been submitted prior to Ticket **#49**.
* **Action:** Technician clicked **"⚡ Process Next Ticket"**.
* **Verification:** The backend `PriorityQueue` processed Ticket **#17** before Ticket **#49**, demonstrating FIFO tie-breaking for equal-priority tickets. Ticket **#49** remained waiting in the queue.

### Evidence C: Ticket Closing & Closed Archive Display (Tests 7, 8, 9)
* **Action:** Ticket **#17** (in `IN_PROGRESS` status) was closed by the technician.
* **Validation:** The application prompted for a resolution note via the modal dialog ("Confirm & Mark CLOSED"). Entering a valid, non-blank resolution note successfully closed the ticket.
* **Verification:** Ticket **#17** transitioned to `CLOSED`, disappeared from the active queue, and appeared immediately in the **Closed Tickets Archive** table displaying the resolution note, resolving technician, and resolution timestamp.

### Evidence D: Priority Queue Urgency Processing (Test 10)
* **Setup:** Three tickets were submitted in non-priority sequence:
  1. Ticket **#50** with priority **`LOW`** (submitted first)
  2. Ticket **#51** with priority **`MEDIUM`** (submitted second)
  3. Ticket **#52** with priority **`HIGH`** (submitted third)
* **Action:** Technician clicked **"⚡ Process Next Ticket"** three times consecutively.
* **Verification:**
  1. First poll dequeued Ticket **#52** (`HIGH`, Rank 1).
  2. Second poll dequeued Ticket **#51** (`MEDIUM`, Rank 2).
  3. Third poll dequeued Ticket **#50** (`LOW`, Rank 3).
* **Result:** Demonstrates that priority rank strictly overrides arrival time for tickets of different urgencies.

### Evidence E: Nonexistent Ticket Search Handling (Test 14)
* **Action:** Technician entered nonexistent Ticket ID **`#9999`** into the search input.
* **Verification:** No matching tickets appeared in the table, and the application remained fully functional without errors or crashes.

### Evidence F: Maven Wrapper Execution Portability
* **Setup:** Verification on local development machines where Apache Maven was not installed globally in the system path (`PATH`).
* **Action:** Application execution was initiated using `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` on macOS. (Windows startup instructions via `.\mvnw.cmd` are provided but have not been independently tested).
* **Verification:** The included Maven Wrapper successfully bootstrapped the build, downloaded required project dependencies from Maven Central on the initial run, compiled sources, and started the application, demonstrating that a global Maven installation is not required (requiring only Java 21+ and an internet connection for dependency resolution).

---

## 5. Summary of Completed vs. Pending Deliverables

* **Source Code & Architecture:** Successfully merged into `main` ([https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem)); clean-clone verified in separate directory on development MacBook (using `bash mvnw`); executable permissions corrected to `100755` on `HelpDesk/mvnw`.
* **Data Structures & Algorithms:** Preserved in `HelpDeskSystem.java` and verified by 7/7 passing automated unit tests.
* **Database Persistence:** Verified with embedded H2 file database at `HelpDesk/data/helpdesk.mv.db` for the final course demonstration. PostgreSQL configuration in `application.properties` remains an optional, unverified architectural template.
* **Documentation:** `README.md`, `HelpDesk/README.md`, `PROJECT_CHECKLIST.md`, and `DEVELOPMENT_LOG.md` fully up to date and synchronized with `main`.
* **Required Final Submission Package:**
  1. Final PRD (Product Requirements Document).
  2. GitHub repository link: [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem).
  3. `PROJECT_CHECKLIST.md`.
  4. `DEVELOPMENT_LOG.md`.
  *(Note: Complete application source tree in submission ZIP is optional unless explicitly required by the professor).*
* **Next Steps:** Verify GitHub collaborator invitation acceptance with active team members, conduct final team PRD sign-off, and rehearse the final live classroom demonstration.

---

## 6. Final Cloud Deployment Update (Render Docker Service)

* **Deployment Date:** December 4, 2026
* **Hosting Platform:** Render (Free Tier via Multi-Stage Docker)
* **Live URL:** [https://cst-250helpdesksystem.onrender.com/](https://cst-250helpdesksystem.onrender.com/)
* **Deployment Branch:** `deployment/render` (original `main` branch remains unchanged at `23b278c`)
* **Latest Deployed Application Commit:** `43a4448`

### Summary of Cloud Deployment & Final Verification
* **Containerized Cloud Deployment:** Built and deployed from the `deployment/render` branch using `HelpDesk/Dockerfile` and the hardened `render` Spring Boot profile (`36379a8`), with dynamic user dashboard names and profile information corrected in `43a4448`.
* **Automated Test Suite:** **33 automated tests passed** with **0 failures**, **0 errors**, and **0 skipped** across `HelpDeskApplicationTests` (7 tests), `SecurityAndRenderProfileTests` (19 tests), and `RenderContextProfileTest` (7 tests).
* **Live Browser Verification:** All three user dashboards (Student, Faculty, and IT Staff) were manually verified on [https://cst-250helpdesksystem.onrender.com/](https://cst-250helpdesksystem.onrender.com/), confirming end-to-end ticket submission, priority queue processing, ticket closure with resolution notes, and Closed Tickets Archive display.
* **Temporary In-Memory Storage:** The hosted Render deployment runs on a temporary in-memory H2 database (`jdbc:h2:mem:helpdesk_render`) that resets upon application restart or instance spin-down, while the original `main` branch and local persistent H2 setup remain untouched.
