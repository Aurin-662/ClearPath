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