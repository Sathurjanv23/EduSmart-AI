# Feature 04: Online Examination Engine — Architecture & Verification

**Repository:** `https://github.com/Sathurjanv23/EduSmart-AI`  
**Developer:** Sathu ONLY (`sathurjanv.23@uom.lk`)  
**Starting `main` SHA:** `03880942a735a4a83f03a298f5bed653119fb1fc`

---

## 1. Repository Audit & Gap Matrix

| Capability | Pre-04 Status | Action Taken | PR |
|---|---|---|---|
| Exam CRUD & Publishing (`ExamController`) | Complete & Secured | Reused as-is | — |
| Question Bank (`QuestionController`) | Insecure (no class/subject auth, leaked `correctAnswer` to students) | Hardened with `AcademicAccessService` + `QuestionViewDTO` | PR #42 |
| Exam Attempts, Timer, Autosave, Auto-Grading, Publication | Missing | Implemented `ExamAttempt` + `ExamAttemptService` + `ExamAttemptController` | PR #43 |
| Teacher Question Bank & Attempt Grading UI (`/teacher/exams`) | Partial (Exam create/publish only) | Added Question Bank & Attempts/Results modals | PR #44 |
| Student Exam-Taking Workspace (`/student/exams`) | Partial (List only) | Added Start/Resume, countdown timer, palette, autosave, submit, published results | PR #45 |

---

## 2. PR Dependency Map (All Targeting `main`)

1. **[PR #42](https://github.com/Sathurjanv23/EduSmart-AI/pull/42)** (`feature/04-01-question-bank-security` → `main`) — Question Bank security & answer-key privacy.
2. **[PR #43](https://github.com/Sathurjanv23/EduSmart-AI/pull/43)** (`feature/04-02-exam-attempt-backend` → `main`, depends on #42) — `ExamAttempt` backend, autosave, auto-grading, publication.
3. **[PR #44](https://github.com/Sathurjanv23/EduSmart-AI/pull/44)** (`feature/04-03-teacher-question-exam-ui` → `main`, depends on #42, #43) — Teacher Question Bank & Attempt Grading UI.
4. **[PR #45](https://github.com/Sathurjanv23/EduSmart-AI/pull/45)** (`feature/04-04-student-exam-taking-ui` → `main`, depends on #42–#44) — Student exam-taking workspace & results.
5. **[PR #46](https://github.com/Sathurjanv23/EduSmart-AI/pull/46)** (`feature/04-05-e2e-integration-docs` → `main`, depends on #42–#45) — Feature 04 documentation & cumulative verification.
