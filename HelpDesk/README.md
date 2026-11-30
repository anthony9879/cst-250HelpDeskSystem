# University IT Help Desk System — Module Documentation

**Course:** CST 250 (Computer Science II), Roosevelt University  
**Group:** Group 2  
**Repository:** [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem)  
**Branch:** `main`  

> [!NOTE]
> **Classroom Prototype Notice:** This application is an educational prototype developed for CST 250 (Computer Science II) at Roosevelt University. It demonstrates Java data structures, algorithmic sorting, REST APIs, and database persistence for local evaluation and live classroom demonstration, not as a hardened production system.

---

## 1. Project Overview & Purpose

The **University IT Help Desk System** is a full-stack web application designed to streamline campus technical support for students, faculty, and IT help desk technicians. Originally designed as a Java console application during earlier development phases, the project has been fully transitioned into a functional Spring Boot web application prototype with an integrated, responsive UI foundation exported from **Google Stitch**.

The application manages support requests through academic urgency and arrival time, pairing classic Computer Science II in-memory data structures (`PriorityQueue`, `HashMap`, `ArrayList`, Selection Sort) with modern Spring Boot REST APIs and relational database persistence.

---

## 2. Team Members & Module Ownership

### Active Team Members
| Team Member | GitHub Username | Subsystem & Contributions |
| :--- | :--- | :--- |
| **Anthony Barcenas** | `anthony9879` | Java backend development, Spring Boot web application migration, integration of the Google Stitch UI with the backend, database integration, functionality testing, documentation, and presentation coordination. |
| **Audelina Vargas** | — | User interface design using Google Stitch and reviewing user roles and console menus. |
| **Henry Barrientos** | — | Assisted with application testing and creating presentation slides. |

### Historical Git Contributors (Inactive)
| Team Member | GitHub Username | Subsystem & Historical Contributions |
| :--- | :--- | :--- |
| **Luke Levesque** | `Diablo-Rojo27` | Initial project setup, early console menu workflows, user role models (`User.java`, `Role.java`), and resolution note handling during the console phase (inactive). |
| **Reese Kruschke** | — | Early student workflow specifications and scenario planning during early development (inactive). |

---

## 3. Technology Stack

* **Programming Language:** Java 21 (Temurin OpenJDK 21 LTS)
* **Framework:** Spring Boot 3.2.5
  * **Spring Web (MVC):** RESTful endpoints, JSON request/response processing.
  * **Spring Data JPA & Hibernate 6:** ORM mapping, persistent entities, transactions.
  * **Spring Security Crypto:** BCrypt password encryption (no plaintext passwords).
* **Build Tool:** Apache Maven 3.9.9 via Maven Wrapper (`./mvnw` and `mvnw.cmd`).
* **Frontend:**
  * Single Page Application (SPA) foundation exported from **Google Stitch**.
  * **HTML5, CSS3, & Tailwind CSS** (with Forms and Container Queries plugins).
  * **Inter** typography (Google Fonts) and custom responsive collegiate theme.
  * Vanilla JavaScript (ES6+ asynchronous `fetch` client).
* **Database & Persistence:**
  * **Development (Verified):** H2 embedded file-based database (`data/helpdesk.mv.db`).
  * **Alternative (Configuration Only):** PostgreSQL configuration in `application.properties` (unverified production template).
* **Testing:** JUnit 5 (Jupiter), Assertions API, Spring Boot Test context runner.

---

## 4. Application Architecture

The system follows a three-tier, layered enterprise architecture:

```
[ Frontend: Google Stitch Single Page App (index.html / styles.css / app.js) ]
                                    │
                                    ▼ (HTTP REST / JSON)
[ Controller Layer (AuthController, TicketController) ]
                                    │
                                    ▼ (Java Method Calls)
[ Service Layer (HelpDeskService) ]
       │                                     │
       ▼                                     ▼
[ Algorithmic Domain (HelpDeskSystem) ]  [ JPA Repositories (UserRepository, TicketRepository) ]
  • PriorityQueue (openQueue)                │
  • HashMap (ticketsByID, users)             ▼
  • ArrayList (allTickets)              [ Hibernate 6 ORM ]
  • Selection Sort (sortByPriority)          │
                                             ▼
                                   [ Persistent Storage ]
                                     • H2 (data/helpdesk.mv.db) [Verified]
                                     • PostgreSQL (application.properties) [Alternative]
```

1. **Presentation Layer:** The Google Stitch web interface displays role-specific views for Students, Faculty, and IT Technicians.
2. **API Layer:** Spring MVC `@RestController` endpoints validate inputs, enforce role permissions, and return clean JSON representations.
3. **Service Layer:** `HelpDeskService` coordinates the persistent database with the in-memory `HelpDeskSystem` data structures, ensuring real-time algorithmic operations remain synchronized with durable storage.
4. **Algorithmic Domain:** `HelpDeskSystem` maintains the core CS II data structures (`PriorityQueue`, `HashMap`, `ArrayList`) and executes sorting/queueing logic.
5. **Persistence Layer:** Spring Data JPA persists all entities across server restarts.

---

## 5. Core Java Data Structures & Algorithms

All required data structures and algorithms are implemented in [HelpDeskSystem.java](file:///Users/tonyb/.gemini/antigravity/scratch/HelpDesk/cst-250HelpDeskSystem/HelpDesk/src/main/java/helpdesk/HelpDeskSystem.java) and verified by automated unit tests:

### 5.1 PriorityQueue (`openQueue`)
* **Declaration:** `private PriorityQueue<Ticket> openQueue;`
* **Comparator:** Two-level comparator:
  ```java
  Comparator<Ticket> urgencyOrder = Comparator
      .comparingInt((Ticket t) -> t.getPriority().getRank())
      .thenComparingInt(t -> t.getSubmissionOrder());
  ```
* **Urgency Ranks:**
  * `Priority.HIGH` = Rank 1 (highest urgency)
  * `Priority.MEDIUM` = Rank 2
  * `Priority.LOW` = Rank 3 (lowest urgency)
* **FIFO Tie-Breaking:** If two tickets have identical priority ranks, the ticket with the smaller `submissionOrder` (earlier timestamp/counter) is polled first.
* **Queue Invariant:** Only tickets with `Status.OPEN` reside in `openQueue`. Calling `processNextTicket(staff)` polls the most urgent ticket in $O(\log n)$ time and updates its status to `IN_PROGRESS`.

### 5.2 HashMap (`ticketsByID` & `users`)
* **Declaration:**
  * `private HashMap<Integer, Ticket> ticketsByID;`
  * `private HashMap<Integer, User> users;`
* **Performance:** Provides average-case $O(1)$ constant-time lookup for ticket queries by ID (`searchByID`) and authenticated user resolution (`getUser`) (worst-case $O(n)$ under hash collisions).

### 5.3 ArrayList (`allTickets`)
* **Declaration:** `private ArrayList<Ticket> allTickets;`
* **Purpose:** Stores the full chronological history of all tickets submitted to the help desk.
* **Operations:** Powers category searches (`searchByCategory`), user-specific ticket lists (`getTicketsByUser`), and serves as the input collection for Selection Sort.

### 5.4 Selection Sort (`sortByPriority`)
* **Implementation:** Located in `HelpDeskSystem.sortByPriority()`.
* **Behavior:** Clones `allTickets` into a detached list to prevent mutating the primary arrival history or disrupting the live `openQueue`.
* **Algorithm:**
  ```java
  public ArrayList<Ticket> sortByPriority() {
      ArrayList<Ticket> list = new ArrayList<>(this.allTickets);
      int n = list.size();
      for (int i = 0; i < n - 1; i++) {
          int minIdx = i;
          for (int j = i + 1; j < n; j++) {
              int rankJ = list.get(j).getPriority().getRank();
              int rankMin = list.get(minIdx).getPriority().getRank();
              if (rankJ < rankMin) {
                  minIdx = j;
              } else if (rankJ == rankMin) {
                  if (list.get(j).getSubmissionOrder() < list.get(minIdx).getSubmissionOrder()) {
                      minIdx = j;
                  }
              }
          }
          Ticket temp = list.get(minIdx);
          list.set(minIdx, list.get(i));
          list.set(i, temp);
      }
      return list;
  }
  ```
* **Result:** Accurately sorts tickets in ascending rank order (`HIGH` $\rightarrow$ `MEDIUM` $\rightarrow$ `LOW`), breaking ties with FIFO ordering.

---

## 6. Project Source Files

### 6.1 Core Domain Models & Algorithms (`helpdesk.*`)
| File | Package | Description | Status |
| :--- | :--- | :--- | :--- |
| `Role.java` | `helpdesk` | Enumeration defining `REQUESTER` (Student/Faculty) and `STAFF` (IT Technician). | Completed |
| `Priority.java` | `helpdesk` | Urgency levels: `HIGH(1)`, `MEDIUM(2)`, `LOW(3)`. | Completed |
| `Status.java` | `helpdesk` | Ticket lifecycle: `OPEN`, `IN_PROGRESS`, `CLOSED`. | Completed |
| `User.java` | `helpdesk` | User entity with credentials, role, display name, and JPA annotations. | Completed |
| `Ticket.java` | `helpdesk` | Ticket entity with ID, title, description, category, priority, status, and timestamps. | Completed |
| `HelpDeskSystem.java` | `helpdesk` | Algorithmic ticket engine maintaining `PriorityQueue`, `HashMap`, and Selection Sort. | Completed |
| `Main.java` | `helpdesk` | Original console menu interface preserved for terminal-based operation. | Completed |
| `HelpDeskApplication.java` | `helpdesk` | Spring Boot main application entry point and component scanner. | Completed |

### 6.2 Service & Data Persistence (`helpdesk.service`, `helpdesk.repository`)
| File | Package | Description | Status |
| :--- | :--- | :--- | :--- |
| `HelpDeskService.java` | `helpdesk.service` | Business logic bridge: coordinates JPA repositories with in-memory `HelpDeskSystem`. | Completed |
| `UserRepository.java` | `helpdesk.repository` | Spring Data JPA repository for user lookup by email, ID, and role. | Completed |
| `TicketRepository.java` | `helpdesk.repository` | Spring Data JPA repository for ticket queries by user, status, and category. | Completed |

### 6.3 REST Controllers (`helpdesk.controller`)
| File | Package | Description | Status |
| :--- | :--- | :--- | :--- |
| `AuthController.java` | `helpdesk.controller` | Session authentication, login/logout, user permissions, and demo switcher. | Completed |
| `TicketController.java` | `helpdesk.controller` | Ticket submission, queue polling, status transitions, closing, and archive APIs. | Completed |

### 6.4 Web Frontend & Assets (`src/main/resources/static`)
| File | Description | Status |
| :--- | :--- | :--- |
| `index.html` | Responsive Single Page Application exported from Google Stitch with multi-role dashboards. | Completed |
| `styles.css` | Custom stylesheet complementing Tailwind CSS for cards, animations, and modal dialogs. | Completed |
| `app.js` | Frontend controller: asynchronous `fetch` calls, dynamic DOM rendering, and role switching. | Completed |

### 6.5 Configuration & Persistence
| File | Description | Status |
| :--- | :--- | :--- |
| `application-dev.properties` | **Active / Verified:** Embedded H2 file-based configuration (`data/helpdesk.mv.db`). | Completed |
| `application.properties` | **Alternative:** Production PostgreSQL configuration (architectural template). | Configured |

---

## 7. Role-Based Functionality

### 7.1 Student Dashboard (`REQUESTER`)
* **Ticket Submission:** Submit new tickets with Category (Hardware, Software, Network, Account), Priority (`HIGH`, `MEDIUM`, `LOW`), and Description.
* **My Tickets View:** Live table of personal support tickets with colored status badges (`OPEN`, `IN_PROGRESS`, `CLOSED`).
* **Search & Filters:** Search submitted tickets by ID or category keywords.
* **Ticket Details:** View complete ticket information in read-only mode.

### 7.2 Faculty Dashboard (`REQUESTER`)
* **Classroom Issues Portal:** Quick submission for urgent lecture hall and lab issues (projector HDMI, podium PC, lab software).
* **Live Status Tracking:** Real-time visibility into active resolution progress and assigned technician details.

### 7.3 IT Technician Dashboard (`STAFF`)
* **Live Queue Metrics:** Dynamic counters for Total Active Tickets, High Priority Count, In Progress Count, and Closed Archive.
* **⚡ Process Next Ticket:** Automatically dequeues the single most urgent ticket from the `PriorityQueue` ($O(\log n)$), updates status to `IN_PROGRESS`, and assigns the logged-in technician.
* **"↕️ Sort by Priority":** Reorders the displayed ticket queue using the backend Selection Sort algorithm.
* **Search by ID:** Search tickets by ID; if an ID does not exist (e.g., `#9999`), no matching tickets appear and the application remains fully functional.
* **Priority & Category Filters:** Instant filtering by priority pills (`All`, `High`, `Medium`, `Low`) or category dropdown.
* **Inline Status Updates:** Toggle active tickets between `OPEN` and `IN_PROGRESS`.
* **"Close Ticket" Modal ("Confirm & Mark CLOSED"):** Strictly requires a mandatory resolution note before permanently transitioning any ticket to `CLOSED`.
* **Closed Archive View:** Audit log displaying resolved tickets, resolution notes, closing timestamps, and resolving technicians via **"📁 View Closed Archive"**.

---

## 8. Spring Boot REST API Reference

| Method | Endpoint | Authorization | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public | Authenticates credentials or switches demo account. |
| `GET` | `/api/auth/me` | Authenticated | Returns current authenticated user and role. |
| `POST` | `/api/auth/logout` | Authenticated | Clears the session. |
| `GET` | `/api/auth/users` | Public | Lists all registered users for the UI switcher. |
| `POST` | `/api/tickets` | Requester | Submits a new ticket; persists to DB and enqueues to `PriorityQueue`. |
| `GET` | `/api/tickets/my` | Requester | Returns tickets submitted by current user. |
| `GET` | `/api/tickets/{id}` | Role-based | Returns ticket details (requester restricted to own tickets). |
| `GET` | `/api/tickets` | Staff Only | Retrieves all tickets (supports `?category=...` and `?sorted=priority`). |
| `GET` | `/api/tickets/queue/size` | Staff Only | Returns waiting ticket count in `PriorityQueue`. |
| `POST` | `/api/tickets/process-next` | Staff Only | Polls most urgent ticket from `PriorityQueue` and assigns to staff. |
| `PUT` | `/api/tickets/{id}/status` | Staff Only | Updates ticket status (`OPEN` or `IN_PROGRESS`). |
| `POST` | `/api/tickets/{id}/close` | Staff Only | Closes ticket (requires non-empty `resolutionNote`). |
| `GET` | `/api/tickets/closed` | Staff Only | Returns all closed tickets for the archive table. |

---

## 9. Database & Persistence Configuration

### 9.1 Verified Development Database (H2)
The application is pre-configured to run out of the box using an embedded **H2** file-based database:
* **Configuration File:** `src/main/resources/application-dev.properties`
* **Storage Path:** `HelpDesk/data/helpdesk.mv.db`
* **Driver:** `org.h2.Driver`
* **JDBC URL:** `jdbc:h2:file:./data/helpdesk;DB_CLOSE_DELAY=-1`
* **Persistence:** All data (users, tickets, resolution notes, queue counters) survives server restarts. No external database installation is required.

### 9.2 Alternative Database (PostgreSQL Configuration — Optional & Unverified)
PostgreSQL configuration settings are present in `src/main/resources/application.properties` as an architectural alternative:
* **JDBC URL:** `jdbc:postgresql://localhost:5432/helpdesk_db`
* **Status:** Provided as an optional production-ready configuration, **not an active or verified deployment**. Embedded H2 is the sole verified database for the final course demonstration.

---

## 10. Prerequisites & Running the Application

### 10.1 Prerequisites
* **Java:** Java 21 (JDK 21) or higher is required per `pom.xml` (`<java.version>21</java.version>`).
* **Maven:** Included via Maven Wrapper (`mvnw` / `mvnw.cmd`); no separate global Maven installation is needed. Note that while Maven Wrapper eliminates the need for a global Maven install, it still requires Java 21+ and an internet connection on the initial run to download project dependencies from Maven Central.

### 10.2 Verified Startup on macOS (from `HelpDesk` directory)
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### 10.3 Startup on Windows (Provided, Not Independently Tested)
From the `HelpDesk` directory, run via PowerShell or Command Prompt:
```cmd
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```
*(Note: Windows startup instructions are provided for convenience, but the application was developed and verified on macOS with Apple Silicon; Windows execution has not been independently tested).*

### 10.4 Web Access
Open your browser to:
**`http://localhost:8080`**

### 10.5 Running the Automated Test Suite
To execute the JUnit 5 test suite:
```bash
./mvnw test -Dspring-boot.run.profiles=dev
```
*(Note: Ensure the local development server is stopped before running tests, as H2's embedded file database uses an exclusive file lock on `data/helpdesk.mv.db`).*

### 10.6 Pre-Configured Demo Accounts
| Display Name | Role | Email | Password |
| :--- | :--- | :--- | :--- |
| **Reese Kruschke** | Student (`REQUESTER`) | `reese.kruschke@university.edu` | `campusSecure2026!` |
| **Dr. Elena Martinez** | Faculty (`REQUESTER`) | `e.martinez@cs.university.edu` | `campusSecure2026!` |
| **Luke Levesque** | IT Staff (`STAFF`) | `luke.levesque@university.edu` | `campusSecure2026!` |
| **Sam Carter** | Student (`REQUESTER`) | `scarter@roosevelt.edu` | `student123` |
| **Dr. Rivera** | Faculty (`REQUESTER`) | `rivera@roosevelt.edu` | `faculty123` |
| **Jordan Lee** | IT Staff (`STAFF`) | `jlee@roosevelt.edu` | `staff123` |
| **Casey Morgan** | IT Staff (`STAFF`) | `cmorgan@roosevelt.edu` | `staff123` |

---

## 11. Final Submission Package Requirements

Per the course final project submission guidelines, the final package includes:
1. **Final PRD:** Complete Product Requirements Document defining project scope and workflows.
2. **GitHub Repository Link:** [https://github.com/anthony9879/cst-250HelpDeskSystem](https://github.com/anthony9879/cst-250HelpDeskSystem) (successfully merged into `main`; verified via fresh clone in a separate local directory on development MacBook; 7/7 automated tests passed).
3. **PROJECT_CHECKLIST.md:** Verification status across all architectural, algorithmic, and functional requirements.
4. **DEVELOPMENT_LOG.md:** Development milestones, automated test results, and verified manual test records.
5. **Application Source Tree:** (Optional in submission ZIP unless explicitly required by the professor).

