# Feature 03 Security Review

- **Authentication:** HttpOnly cookie-based sessions; no JWT in `localStorage`.
- **CSRF Protection:** Double-submit CSRF enforced on all `POST` and `PATCH` mutations (`/grade`, `/review`, `/publish`).
- **Role & Scope Authorization:** `AcademicAccessService` enforces teacher class/subject ownership on all listing, review, grading, and publication endpoints.
- **Draft Privacy:** `AssignmentSubmissionViewDTO.from(..., includeUnpublishedGrading=false)` strips `marksObtained`, `feedback`, `gradedAt`, and `gradedBy` for students and parents until `PUBLISHED`.
- **Published Immutability:** `AssignmentSubmissionService.gradeSubmission` rejects mutations to `PUBLISHED` records with `409 Conflict` (`GRADE_ALREADY_PUBLISHED`).
- **Attachment Security:** `ProtectedFileButton` uses cookie-authenticated `/api/uploads/...` endpoints; no public `/uploads/**` or token-in-URL exposure.
