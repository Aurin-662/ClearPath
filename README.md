## Clearance workflow and design patterns

A resident's full-clearance request follows **DEPT → LIB → ACC → HALL**. A non-resident's full-clearance request follows **DEPT → LIB → ACC**. On submission, a student can keep **All departments (full clearance)** or choose one active department and send it a department-specific reason; a specific-department request creates only that department's approval step. The first approval moves a full-clearance request from `SUBMITTED` to `IN_REVIEW`. The final approval closes it as `APPROVED`. A rejection requires a remark and closes it as `REJECTED`. Students can edit or cancel only in `SUBMITTED`. On cancellation, the request closes as `CANCELLED`. The step order is stored on the request when it is submitted. The department display order is used for the administrative list.


- **Chain of Responsibility.** Each `ApprovalHandler` resolves its own department, appends one numbered step, and delegates to the next handler.
- **Factory.** `ApprovalChainFactory.create(StudentType)` assembles the handler sequence and includes the hall handler only for residents.

The service locks the student row for the active-request check and locks the request row when editing, cancelling, or deciding a step. Each approval must belong to the officer's department, be pending, and have all earlier approvals recorded.
