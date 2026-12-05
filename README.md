# ClearPath

ClearPath is a university no-dues clearance system. Students submit and track clearance requests, departmental officers review their assigned steps, and administrators manage departments and user accounts. The application uses Spring Boot, Spring Security, Thymeleaf, Spring Data JPA, and PostgreSQL.

## Roles and access

| Role | What they can do |
| --- | --- |
| Student | Register, submit a clearance request, track its status and remarks, and edit or cancel it while it is submitted. |
| Officer | View pending steps for their assigned department and approve or reject the next actionable step. |
| Administrator | Manage users and departments, assign roles, and view system statistics. |

Public registration creates a student account. The application uses session-based login and stores passwords as BCrypt hashes.

## Run locally

### Docker Compose

1. Copy `.env.example` to `.env`.
2. Set `DB_USER`, `DB_PASS`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD`. Keep `db` as the hostname in `DB_URL` and match the database name in that URL to `DB_NAME`.
3. Start the application and PostgreSQL.

   ```bash
   docker compose up --build
   ```

4. Open [the login page](http://localhost:8080/login) and sign in with the admin credentials you set in `.env`. If you changed `PORT`, use that port in the URL.

Run `docker compose down` to stop the stack.

### Java and Maven

The Maven project targets Java 17. The Docker image and GitHub Actions use Java 25.

To run the application without Docker, start PostgreSQL, create a database, and set `DB_URL`, `DB_USER`, `DB_PASS`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD` in your shell. For a database named `clearpath` running locally, use `jdbc:postgresql://localhost:5432/clearpath` as `DB_URL`.

```bash
mvn -B clean verify
mvn spring-boot:run
```

The integration tests use an in-memory H2 database. PostgreSQL is required when running the application locally without Docker.

## Architecture

Spring Security handles authentication and role-based access. Controllers render Thymeleaf pages or return JSON. Services enforce clearance rules and manage transactions, while Spring Data JPA repositories persist data in PostgreSQL.

```mermaid
flowchart LR
    Client["Browser or API client"] --> Security["Spring Security"]
    Security --> Controllers["Spring MVC controllers"]
    Controllers --> Views["Thymeleaf views"]
    Controllers --> Services["Application services"]
    Services --> Repositories["Spring Data JPA repositories"]
    Repositories --> Database[("PostgreSQL")]
```

### Entity relationships

A student can submit multiple requests over time. Each request stores its approval steps. An officer acts on a step for their assigned department and can record a remark.

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : grants
    DEPARTMENTS o|--o{ USERS : assigns
    USERS ||--o{ CLEARANCE_REQUESTS : submits
    CLEARANCE_REQUESTS ||--|{ APPROVAL_STEPS : contains
    DEPARTMENTS ||--o{ APPROVAL_STEPS : reviews
    USERS o|--o{ APPROVAL_STEPS : decides
    APPROVAL_STEPS ||--o{ REMARKS : records
    USERS ||--o{ REMARKS : authors
```

## Clearance workflow and design patterns

A resident's full-clearance request follows **DEPT → LIB → ACC → HALL**. A non-resident's full-clearance request follows **DEPT → LIB → ACC**. On submission, a student can keep **All departments (full clearance)** or choose one active department and send it a department-specific reason; a specific-department request creates only that department's approval step. A student can maintain only one active clearance request at a time, and may edit its reason or cancel it while it is in `SUBMITTED` (cancelling closes it as `CANCELLED` and records `completed_at`, allowing a fresh submission later). The first approval moves a full-clearance request from `SUBMITTED` to `IN_REVIEW`. The final approval closes it as `APPROVED`. A rejection requires a remark and closes it as `REJECTED`. The step order is stored on the request when it is submitted. The department display order is used for the administrative list.

- **State.** `RequestState` encapsulates behavior by persisted status (`SUBMITTED`, `IN_REVIEW`, `APPROVED`, `REJECTED`, `CANCELLED`), permitting editing and cancellation only in `SUBMITTED`, officer decisions in active states, and rejecting invalid transitions from terminal states with HTTP `409`.
- **Chain of Responsibility.** Each `ApprovalHandler` resolves its own department, appends one numbered step, and delegates to the next handler.
- **Factory.** `ApprovalChainFactory.create(StudentType)` assembles the handler sequence and includes the hall handler only for residents.
- **Observer.** `RequestSubject` publishes status changes during the transaction and notifies registered `RequestObserver` listeners (such as `StatusNotifier`) after commit to compose student-facing status messages.
- **Adapter.** `StatusNotifier` dispatches through `NotificationSender.send(recipient, message)`, and `EmailNotificationAdapter` adapts that call to `ConsoleMailer.deliver(Mail)` to log a simulated email.

The service locks the student row for the active-request check and locks the request row when editing, cancelling, or deciding a step. Each approval must belong to the officer's department, be pending, and have all earlier approvals recorded.

## Continuous Integration (CI)

GitHub Actions runs `mvn -B clean verify` with Java 25 on pushes and pull requests targeting `develop` and `main` to verify compilation and all unit and integration tests before merging.