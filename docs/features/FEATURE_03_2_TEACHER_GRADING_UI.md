# Feature 03.2: Teacher Assignment Review & Grading Workspace

**Module:** Assignment Grading & Teacher Workflow  
**Branch:** `feature/03-2-teacher-grading-ui`  
**Base Branch:** `main`  
**Developer:** Sathu ONLY (`sathurjanv.23@uom.lk`)

---

## 1. Implemented Routes & Components

- **Primary Route:** `/teacher/assignments/grading` ([page.tsx](file:///c:/Users/User/Desktop/EduSmart-AI/EduSmart-AI/frontend/app/teacher/assignments/grading/page.tsx))
- **Validation & Filtering Utilities:** [gradingUtils.ts](file:///c:/Users/User/Desktop/EduSmart-AI/EduSmart-AI/frontend/app/teacher/assignments/grading/gradingUtils.ts)
- **Navigation:** Added `Grade Assignments` link to teacher sidebar in [ErpLayout.tsx](file:///c:/Users/User/Desktop/EduSmart-AI/EduSmart-AI/frontend/components/ErpLayout.tsx).
- **API Client & Types:** Extended [assignmentService.ts](file:///c:/Users/User/Desktop/EduSmart-AI/EduSmart-AI/frontend/app/services/assignmentService.ts) (`markSubmissionUnderReview`, `getAssignmentSubmissions` status filter) and [api.ts](file:///c:/Users/User/Desktop/EduSmart-AI/EduSmart-AI/frontend/app/types/api.ts).

---

## 2. Assignment Selection & Submissions Inbox

- **Authorized Context:** Fetches `getTeacherProfile()` and `getAssignments()`, filtering assignments strictly to the teacher's assigned classes and subjects.
- **Race Condition Prevention:** Uses `requestSeqRef` sequence counter to discard stale asynchronous submission responses when switching assignments.
- **Unsaved Changes Guard:** Prompts for confirmation before switching class, subject, assignment, or submission when `isDirty` is true.
- **Inbox Filters:** Supports `ALL`, `AWAITING_REVIEW`, `DRAFT_GRADED`, `PUBLISHED`, and `LATE`, plus text search across student ID, submission text, and status.

---

## 3. Protected Attachment Handling & Draft Grading

- **Attachment Security:** Uses `ProtectedFileButton` which fetches attachments through the cookie-authenticated `/api/uploads/...` endpoint. Never exposes raw storage paths, public `/uploads/**` links, or session tokens in URLs.
- **Grading Validation (`validateSubmissionGrade`):**
  - Score must be a whole number between `0` and `assignment.maxMarks`.
  - Valid `0` is accepted and distinguished from empty string `""`.
  - Feedback length capped at `2000` characters.
  - `PUBLISHED` submissions are strictly read-only with a lock banner.
- **Draft Save Workflow:** Calls `PATCH /api/assignments/submissions/{id}/grade` with CSRF protection, disables duplicate submissions while `saving` is true, and updates UI state only upon backend confirmation.

---

## 4. Feature 03.3 Handoff Requirements

- Grade publication (`GRADED` → `PUBLISHED`), student-visible feedback release, and publication audit trails are intentionally deferred to **Feature 03.3**.
