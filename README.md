# University IT Help Desk System

**Course:** CST 250 (Computer Science II), Roosevelt University  
**Group:** Group 2  
**Repository:** [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem)  
**Branch:** `main`  

> [!NOTE]
> **Classroom Prototype Notice:** This project is an educational prototype developed for CST 250 (Computer Science II) at Roosevelt University to demonstrate Java collections, sorting algorithms, REST API integration, and database persistence. It is designed for local evaluation and live classroom demonstration, not as a hardened production system.

---

## 1. Project Overview & Purpose

The **University IT Help Desk System** is a full-stack web application developed for CST 250 (Computer Science II) at Roosevelt University. The project represents a complete evolution from an initial console-based Java application into a modern Spring Boot web application with an integrated, responsive frontend created using **Google Stitch**.

The purpose of the system is to provide a multi-role campus support portal where students and faculty can submit technical issues and track real-time resolution status, while IT technicians triage, process, update, and close tickets according to academic urgency.

Core computer science data structures and algorithms—including a custom `PriorityQueue`, `HashMap` lookups, `ArrayList` histories, FIFO tie-breaking, and Selection Sort—are preserved and actively power the application's ticket management logic in conjunction with database persistence.

---

## 2. Team Members & Contributions

**CST 250 — Group 2:**

### Active Team Members
* **Anthony Barcenas** (`anthony9879`): Java backend development, Spring Boot web application migration, integration of the Google Stitch UI with the backend, database integration, functionality testing, documentation, and presentation coordination.
* **Audelina Vargas**: User interface design using Google Stitch and reviewing user roles and console menus.
* **Henry Barrientos**: Assisted with application testing and creating presentation slides.

### Historical Git Contributors (Inactive)
* **Luke Levesque** (`Diablo-Rojo27`): Initial repository setup, early console menu workflows, user role models, and ticket resolution note handling during the initial console phase (inactive).
* **Reese Kruschke**: Early student workflow specifications and scenario planning during early development (inactive).

---

## 3. Technology Stack

* **Language:** Java 21 (Temurin OpenJDK 21 LTS)
* **Backend Framework:** Spring Boot 3.2.5
  * **Spring Web (MVC):** RESTful APIs and JSON data serialization.
  * **Spring Data JPA & Hibernate 6:** Object-Relational Mapping (ORM) and entity lifecycle management.
  * **Spring Security Crypto:** BCrypt password hashing (no plaintext password storage).
* **Build System:** Apache Maven 3.9.9 via Maven Wrapper (`./mvnw` and `mvnw.cmd`)
* **Frontend:**
  * Single Page Application (SPA) foundation exported from **Google Stitch**.
  * **HTML5 & Tailwind CSS** (with Forms and Container Queries plugins).
  * **Inter** typography (Google Fonts) and custom responsive collegiate theme.
  * Asynchronous JavaScript (`fetch` API) communicating with Spring Boot REST endpoints.
* **Database & Persistence:**
  * **Primary (Development / Verified):** H2 embedded file-based relational database (`data/helpdesk.mv.db`), self-contained with zero server installation required.
  * **Alternative (Configuration Only):** PostgreSQL datasource configuration in `application.properties` (documented as an alternative production profile; not a verified deployment).

---

## 4. Application Architecture

The application implements a layered architecture connecting browser clients to persistent storage:

```
[ Browser Client (HTML5 / Tailwind CSS / Vanilla JS) ]
                        │
                        ▼ (HTTP REST / JSON)
[ Spring Boot Controller Layer (AuthController, TicketController) ]
                        │
                        ▼ (Java Method Invocations)
[ Service & Domain Logic Layer (HelpDeskService & HelpDeskSystem) ]
         │                                       │
         ▼ (In-Memory Algorithmic Structures)    ▼ (JPA Repositories)
  • PriorityQueue (FIFO + Priority)       [ Hibernate ORM Layer ]
  • HashMap (O(1) ID Lookups)                    │
  • Selection Sort (sortByPriority)              ▼ (SQL / JDBC)
  • ArrayList (Full Ticket History)       [ Persistent Database ]
                                          • H2 (data/helpdesk.mv.db)
                                          • PostgreSQL (alternative)
```

1. **User Interaction:** Students, faculty, or technicians interact with the responsive Stitch UI in their browser.
2. **API Communication:** Frontend JavaScript sends asynchronous `fetch` requests with JSON payloads to Spring Boot endpoints.
3. **Logic & Validation:** REST controllers delegate requests to `HelpDeskService` and the core `HelpDeskSystem` class.
4. **Algorithmic Processing:** Urgent tickets are queued in a `PriorityQueue`, lookups query a `HashMap`, and display sorting uses Selection Sort.
5. **Persistence:** State changes are persisted to the database via Spring Data JPA repositories (`UserRepository`, `TicketRepository`), ensuring data survives application restarts.

---

## 5. Core Java Data Structures & Algorithms

All core data structures and algorithms from Computer Science II are preserved in [HelpDeskSystem.java](file:///Users/tonyb/.gemini/antigravity/scratch/HelpDesk/cst-250HelpDeskSystem/HelpDesk/src/main/java/helpdesk/HelpDeskSystem.java):

### 5.1 PriorityQueue (`openQueue`)
* **Structure:** `PriorityQueue<Ticket>` ordered by a custom two-level comparator:
  ```java
  Comparator<Ticket> urgencyOrder = Comparator
      .comparingInt((Ticket t) -> t.getPriority().getRank())
      .thenComparingInt(t -> t.getSubmissionOrder());
  ```
* **Urgency Ranks:** `HIGH(1)` $\rightarrow$ `MEDIUM(2)` $\rightarrow$ `LOW(3)`. Lower rank numbers indicate higher urgency.
* **FIFO Tie-Breaking:** If two tickets share the same priority rank, the ticket with the lower `submissionOrder` is dequeued first.
* **Function:** Only contains `OPEN` tickets. `processNextTicket(staff)` polls the single most urgent ticket in $O(\log n)$ time.

### 5.2 HashMap (`ticketsByID` & `users`)
* **Structure:** `HashMap<Integer, Ticket>` and `HashMap<Integer, User>`.
* **Function:** Enables average-case $O(1)$ constant-time lookup by unique Ticket ID (`searchByID`) and User ID (`getUser`) (worst-case $O(n)$ under hash collisions).

### 5.3 ArrayList (`allTickets`)
* **Structure:** `ArrayList<Ticket>`.
* **Function:** Maintains a complete sequential record of all tickets ever submitted. Serves as the source list for user-filtered views (`getTicketsByUser`), linear search by category (`searchByCategory`), and Selection Sort.

### 5.4 Selection Sort (`sortByPriority`)
* **Implementation:** Located in `HelpDeskSystem.sortByPriority()`.
* **Function:** Operates on a detached copy of `allTickets` to safely sort tickets for staff display without mutating the underlying FIFO submission history or altering the live `openQueue`.
* **Algorithm:** Nested loops scan for the minimum rank (most urgent), breaking ties by `submissionOrder`, and perform in-place swaps.

---

## 6. Role-Based Functionality

### 6.1 Student (Requester)
* Submit new IT support tickets with title, category, description, and priority level (`HIGH`, `MEDIUM`, `LOW`).
* View all submitted tickets in the **My Tickets** table.
* Real-time stat counters (Open, In Progress, Closed tickets).
* Search personal tickets by ticket ID or category keywords.
* Inspect individual ticket details in read-only mode (`view-details`).

### 6.2 Faculty (Requester)
* Access the dedicated **Classroom Issues** dashboard.
* Submit emergency classroom AV, lectern HDMI, projector, and software lab requests.
* Track ticket lifecycle status with dynamic status badges (`OPEN`, `IN_PROGRESS`, `CLOSED`).

### 6.3 IT Technician / Staff
* Access the **Staff Queue** triage dashboard.
* Monitor live metrics: Total Active Tickets, High Priority Count, In Progress Count, and Closed Archive Count.
* **"⚡ Process Next Ticket":** Automatically polls the most urgent ticket from the `PriorityQueue` (respecting priority ranks and FIFO tie-breakers), changes status to `IN_PROGRESS`, and assigns it to the logged-in technician.
* **"↕️ Sort by Priority":** Dynamically reorders the displayed queue using the backend Selection Sort algorithm.
* Search tickets by ID; if an ID does not exist (e.g., `#9999`), no matching tickets appear and the application remains fully functional.
* Filter tickets by category and priority level pills (`All`, `High`, `Medium`, `Low`).
* Update ticket status inline between `OPEN` and `IN_PROGRESS`.
* **"Close Ticket" Modal ("Confirm & Mark CLOSED"):** Strictly enforces entering a mandatory resolution note before marking any ticket as `CLOSED`.
* **Closed Archive View:** View historical resolutions, closing timestamps, and resolving technicians via **"📁 View Closed Archive"**.

---

## 7. Spring Boot REST API Reference

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public | Authenticates credentials or executes 1-click role demo login. |
| `GET` | `/api/auth/me` | Authenticated | Retrieves current session user info and permissions. |
| `POST` | `/api/auth/logout` | Authenticated | Invalidates the current session. |
| `GET` | `/api/auth/users` | Public | Returns all registered users for demo switcher. |
| `POST` | `/api/tickets` | Requester | Submits a new ticket; persists to DB and enqueues to `PriorityQueue`. |
| `GET` | `/api/tickets/my` | Requester | Returns tickets submitted by the currently logged-in user. |
| `GET` | `/api/tickets/{id}` | Role-based | Returns ticket details (requesters restricted to own tickets). |
| `GET` | `/api/tickets` | Staff Only | Retrieves all tickets; supports `?category=...` and `?sorted=priority`. |
| `GET` | `/api/tickets/queue/size`| Staff Only | Returns the count of waiting tickets in the `PriorityQueue`. |
| `POST` | `/api/tickets/process-next`| Staff Only | Polls most urgent ticket from `PriorityQueue` and assigns to staff. |
| `PUT` | `/api/tickets/{id}/status`| Staff Only | Updates ticket status between `OPEN` and `IN_PROGRESS`. |
| `POST` | `/api/tickets/{id}/close` | Staff Only | Closes ticket; requires non-empty `resolutionNote`. |
| `GET` | `/api/tickets/closed` | Staff Only | Returns all closed tickets for the archive view. |

---

## 8. Database Configuration

### 8.1 Verified Development Database (H2 File-Based)
The application is pre-configured to run out of the box using an embedded **H2** file database:
* **Storage Location:** `HelpDesk/data/helpdesk.mv.db`
* **Configuration:** `src/main/resources/application-dev.properties`
* **Persistence:** All users, tickets, and resolution notes persist across complete server restarts. No external database installation or service configuration is necessary.

### 8.2 Alternative Database (PostgreSQL Configuration — Optional & Unverified)
PostgreSQL configuration settings are present in `src/main/resources/application.properties` as an architectural alternative:
* **JDBC URL:** `jdbc:postgresql://localhost:5432/helpdesk_db`
* **Status:** Provided as an optional production-ready configuration, **not an active or verified deployment**. Embedded H2 is the sole verified database for the final course demonstration.

---

## 9. Prerequisites & Running the Application

### Prerequisites
* **Java:** Java 21 (JDK 21) or higher is required based on `pom.xml` (`<java.version>21</java.version>`).
* **Maven:** No separate global Maven installation is required; the included **Maven Wrapper** (`mvnw` / `mvnw.cmd`) is used. Note that while Maven Wrapper eliminates the need for a global Maven install, it still requires Java 21+ and an internet connection during the initial run to download project dependencies from Maven Central.

### Verified Startup Command (macOS — Apple Silicon)
From the repository root, change to the `HelpDesk` directory and launch the application:
```bash
cd HelpDesk
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Startup Command (Windows — Provided, Not Independently Tested)
From the repository root, change to the `HelpDesk` directory and run via PowerShell or Command Prompt:
```cmd
cd HelpDesk
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```
*(Note: Windows commands are provided for convenience, but the application was developed and verified on macOS with Apple Silicon; Windows execution has not been independently tested).*

### Accessing the Web Interface
Once started, open your web browser to:
**`http://localhost:8080`**

### Seeded Demo Accounts
| Name | Role | Email | Password |
| :--- | :--- | :--- | :--- |
| **Reese Kruschke** | Student (`REQUESTER`) | `reese.kruschke@university.edu` | `campusSecure2026!` |
| **Dr. Elena Martinez**| Faculty (`REQUESTER`) | `e.martinez@cs.university.edu` | `campusSecure2026!` |
| **Luke Levesque** | IT Staff (`STAFF`) | `luke.levesque@university.edu` | `campusSecure2026!` |
| **Sam Carter** | Student (`REQUESTER`) | `scarter@roosevelt.edu` | `student123` |
| **Dr. Rivera** | Faculty (`REQUESTER`) | `rivera@roosevelt.edu` | `faculty123` |
| **Jordan Lee** | IT Staff (`STAFF`) | `jlee@roosevelt.edu` | `staff123` |
| **Casey Morgan** | IT Staff (`STAFF`) | `cmorgan@roosevelt.edu` | `staff123` |

---

## 10. Final Submission Package Requirements

Per the course final project submission guidelines, the final package includes:
1. **Final PRD:** Complete Product Requirements Document defining project scope and workflows.
2. **GitHub Repository Link:** [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem) (successfully merged into `main`; verified via fresh clone in a separate local directory on development MacBook; 7/7 automated tests passed).
3. **PROJECT_CHECKLIST.md:** Verification status across all architectural, algorithmic, and functional requirements.
4. **DEVELOPMENT_LOG.md:** Development milestones, automated test results, and verified manual test records.
5. **Application Source Tree:** (Optional in submission ZIP unless explicitly required by the professor).

