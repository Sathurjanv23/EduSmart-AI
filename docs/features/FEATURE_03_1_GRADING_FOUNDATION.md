# Feature 03.1 — Assignment Grading Backend Foundation

## 1. Existing Implementation Audit

### Working
- `Assignment` and `AssignmentSubmission` MongoDB models with compound unique index `assignment_student_unique` on `(assignmentId, studentId)`.
- `AssignmentController` and `AssignmentSubmissionController` with teacher class/subject scoping via `AcademicAccessService`.
- Student submission creation/update (`POST /api/assignments/submissions`), late detection against `assignment.dueDate`, and private file download authorization (`GET /api/uploads/{fileName}`).
- Basic `PATCH /api/assignments/submissions/{id}/grade` endpoint with `@Min(0)` and `@Size(max = 2000)` validation.

### Partial / Missing (Addressed in 03.1)
- Explicit `UNDER_REVIEW` and `PUBLISHED` lifecycle states.
- Distinction between grading completion (`GRADED`) and grade publication (`published`, `publishedAt`, `publishedBy`).
- Protection against exposing unpublished teacher feedback/marks to students and parents.
- Published grade immutability and idempotent duplicate grading handling.
- Grading history audit trail (`gradingHistory`).
- Submission detail/context endpoint (`GET /api/assignments/submissions/{id}`), review/draft endpoint (`PATCH /api/assignments/submissions/{id}/review`), and teacher status filter (`?status=...`).

## 2. Updated Data Model (`AssignmentSubmission`)

Added fields to `assignment_submissions`:
- `lateSubmission` (`Boolean`): explicit late flag preserved across `UNDER_REVIEW` / `GRADED` / `PUBLISHED` transitions.
- `published` (`Boolean`): whether the grade and feedback are published to the student/parent.
- `publishedAt` (`LocalDateTime`): publication timestamp.
- `publishedBy` (`String`): publisher identity.
- `gradingHistory` (`List<GradingHistoryEntry>`): embedded audit entries (`action`, `status`, `marksObtained`, `feedback`, `actor`, `timestamp`).

## 3. API Contracts

| Method | Endpoint | Roles | Purpose |
|---|---|---|---|
| `GET` | `/api/assignments/submissions/{id}` | `ADMIN`, `TEACHER`, `STUDENT`, `PARENT` | Submission detail & grading context (`AssignmentSubmissionResponse`); unpublished grades/feedback redacted for `STUDENT`/`PARENT`. |
| `GET` | `/api/assignments/submissions/assignment/{assignmentId}?status=` | `ADMIN`, `TEACHER` | Teacher-scoped submission listing with optional `status` filter. |
| `PATCH` | `/api/assignments/submissions/{id}/review` | `ADMIN`, `TEACHER` | Transition to `UNDER_REVIEW` with optional draft `marks` and `feedback` (`ReviewSubmissionRequest`). |
| `PATCH` | `/api/assignments/submissions/{id}/grade` | `ADMIN`, `TEACHER` | Assign `GRADED` marks and feedback (`GradeSubmissionRequest`), preserving `published = false`. |

## 4. Authorization Matrix

| Action | ADMIN | Assigned TEACHER | Unassigned TEACHER | STUDENT (Owner) | STUDENT (Other) | PARENT (Linked) |
|---|---|---|---|---|---|---|
| List by assignment | Allow | Allow | 403 | 403 | 403 | 403 |
| View submission detail | Allow (full) | Allow (full) | 403 | Allow (published only) | 403 | Allow (published only) |
| Mark `UNDER_REVIEW` | Allow | Allow | 403 | 403 | 403 | 403 |
| Grade submission | Allow | Allow | 403 | 403 | 403 | 403 |
| Download attachment | Allow | Allow | 403 | Allow (own) | 403 | Policy-gated |

## 5. Grading Lifecycle

`SUBMITTED` / `LATE` → `UNDER_REVIEW` → `GRADED` → `PUBLISHED`

- `UNDER_REVIEW` and `GRADED` keep `published = false`; students and parents see `SUBMITTED` (or `LATE`) with `marksObtained = null` and `feedback = null`.
- `PUBLISHED` grades are immutable and cannot be overwritten via `/review` or `/grade` (`409 Conflict`).

## 6. Validation Rules

- `marks` must be `>= 0` and `<= assignment.maxMarks`.
- `assignment.maxMarks` must be configured (`>= 0`).
- `feedback` is trimmed and capped at 2000 characters.
- Duplicate identical `gradeSubmission` calls are idempotent (no duplicate history entry).
- Invalid state transitions (`GRADED` → `UNDER_REVIEW`, `PUBLISHED` → `GRADED`/`UNDER_REVIEW`) return `409 Conflict`.

## 7. Database Considerations

- Existing `assignment_student_unique` compound index on `(assignmentId, studentId)` prevents duplicate submissions.
- New fields (`published`, `lateSubmission`, `gradingHistory`) are additive and backward-compatible with legacy `assignment_submissions` documents without destructive migrations.

## 8. Security Tests

- `AssignmentGradingSecurityIntegrationTest` (14 tests): assigned teacher grading, unassigned teacher 403, unauthorized subject 403, student/parent grade mutation 403, negative score 400, missing submission 404, published grade immutability 409, `UNDER_REVIEW` transition, unpublished grade/feedback redaction for students, CSRF enforcement, unauthenticated 401, attachment authorization, and student submission regression.
- `AssignmentSubmissionServiceTest` (5 tests): student submission ownership, max marks validation, published grade immutability, idempotent duplicate grading, and `UNDER_REVIEW` transition.

## 9. Remaining Requirements for 03.2–03.5

- **03.2**: Teacher Grading UI (submissions inbox, filters, file preview/download, grading form, draft saving).
- **03.3**: Grade Publication & Feedback (bulk/single publish endpoints, idempotency, student visibility).
- **03.4**: Student & Parent Progress views for assignments and published feedback.
- **03.5**: End-to-end integration and browser QA.
