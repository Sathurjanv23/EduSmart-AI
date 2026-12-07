# Feature 03 Implementation Log

- **03.1 (`83aa42e`, PR #33 Merged):** Domain model (`AssignmentSubmission`), `AssignmentSubmissionService`, `AssignmentSubmissionController`, `SecurityConfig` `PATCH /review` & `PATCH /grade`.
- **03.2 (`34c22c4`, PR #34 Merged):** `/teacher/assignments/grading` workspace, `gradingUtils.ts`, `ProtectedFileButton` integration, `ErpLayout` sidebar link.
- **03.3.1 (`5a39d2c`, PR #35):** `PublishAssignmentGradesRequest`/`Response`, `publishAssignmentGrades()` with idempotency, partial-publication gating, and `GradingHistoryEntry` audit.
- **03.3.2 (`7887809`, PR #36):** `Publish Grades` button, missing-grade warning banner, and confirmation modal in `/teacher/assignments/grading`.
- **03.4.1 (`9f1367d`, PR #37):** `/student/assignments` progress summary cards, late/submission timestamps, normalized published grade percentages, and draft feedback isolation.
- **03.4.2 (`f457b11`, PR #38):** `/parent/portal` linked-child submission status, published grades, and published feedback with `requestSeq` race-condition protection.
- **03.5.1 (PR #39):** `AssignmentEndToEndIntegrationTest.java` and complete Feature 03 documentation.
