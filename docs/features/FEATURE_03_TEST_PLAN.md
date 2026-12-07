# Feature 03 Test Plan & Executed Evidence

## Automated Suites Executed
- **Backend (`mvn test`):**
  - `AssignmentSubmissionServiceTest`: 12 tests (submission, late, grading, zero score, idempotency, immutability, under-review, complete/partial/idempotent publish).
  - `AssignmentGradingSecurityIntegrationTest`: 15 tests.
  - `AssignmentGradingSecurityTest`: 11 tests.
  - `AssignmentEndToEndIntegrationTest`: 5 tests (publish with CSRF, unassigned teacher 403, student 403, missing CSRF 403, unauthenticated 401).
  - Total Backend: **223 tests passing** (0 failures, 0 errors, 0 skipped).
- **Frontend (`vitest run --run`):**
  - 11 test files, **61 tests passing** (including 14 tests in `gradingUtils.test.ts`).
- **ML Service (`python -m pytest`):**
  - **11 tests passing**.
- **Infrastructure (`docker compose --env-file .env.example config --quiet`):**
  - Validated cleanly.
