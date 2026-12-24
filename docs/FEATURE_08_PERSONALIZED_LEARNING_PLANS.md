# Feature 08 — Personalized Learning Plans & AI Study Assistant

## 1. Overview
Feature 08 connects EduSmart-AI's academic performance intelligence (Feature 07) to actionable, tenant-isolated student study plans, weekly revision scheduling, learning goals, school-level engagement analytics, and a deterministic, rule-based AI study assistant.

All capabilities integrate directly with existing academic records (`PerformanceIntelligenceService`, `AcademicAccessService`, `TenantContext`) without duplicating student or academic databases.

## 2. Domain Model & MongoDB Collections

| Collection | Model | Key Fields | Compound Indexes |
| :--- | :--- | :--- | :--- |
| `learning_plans` | `LearningPlan` | `schoolId`, `studentId`, `title`, `subjectPriorities`, `weeklyHoursTarget`, `status` (`ACTIVE`, `SUPERSEDED`, `ARCHIVED`), `dataCompleteness`, `algorithmVersion` | `(schoolId, studentId, generatedAt DESC)` |
| `learning_goals` | `LearningGoal` | `schoolId`, `studentId`, `subject`, `title`, `targetDescription`, `targetDate`, `priority`, `status` (`ACTIVE`, `COMPLETED`, `PAUSED`, `CANCELLED`) | `(schoolId, studentId, createdAt DESC)` |
| `study_activities` | `StudyActivity` | `schoolId`, `studentId`, `planId`, `subject`, `title`, `purpose`, `scheduledDate`, `estimatedMinutes`, `status` (`PLANNED`, `IN_PROGRESS`, `COMPLETED`, `SKIPPED`, `RESCHEDULED`), `completedAt` | `(schoolId, studentId, scheduledDate ASC)`, `(schoolId, planId, scheduledDate ASC)` |

## 3. REST API Surface (`/api/learning-plans`)

| Method | Endpoint | Allowed Roles | Access / Security Enforcement |
| :--- | :--- | :--- | :--- |
| `POST` | `/students/{studentId}/generate` | `ADMIN`, `TEACHER`, `STUDENT` | `AcademicAccessService.requireStudentAccess`, supersedes prior `ACTIVE` plans while preserving `COMPLETED` activities |
| `GET` | `/students/{studentId}` | `ADMIN`, `TEACHER`, `STUDENT`, `PARENT` | `requireStudentAccess` + `TenantContext` scoping |
| `PATCH` | `/{planId}/weekly-hours` | `ADMIN`, `TEACHER`, `STUDENT` | Tenant-scoped lookup + `requireStudentAccess(owner)` + range validation (`1..40`) |
| `POST` | `/students/{studentId}/goals` | `ADMIN`, `TEACHER`, `STUDENT` | `requireStudentAccess` + `@Valid LearningGoalRequest` |
| `GET` | `/students/{studentId}/goals` | `ADMIN`, `TEACHER`, `STUDENT`, `PARENT` | `requireStudentAccess` + `TenantContext` scoping |
| `PATCH` | `/goals/{goalId}/status` | `ADMIN`, `TEACHER`, `STUDENT` | Tenant-scoped lookup + `requireStudentAccess(owner)` + allowlisted status validation |
| `DELETE` | `/goals/{goalId}` | `ADMIN`, `TEACHER`, `STUDENT` | Tenant-scoped lookup + `requireStudentAccess(owner)` |
| `POST` | `/students/{studentId}/activities` | `ADMIN`, `TEACHER`, `STUDENT` | `requireStudentAccess` + `@Valid StudyActivityRequest` |
| `GET` | `/students/{studentId}/activities` | `ADMIN`, `TEACHER`, `STUDENT`, `PARENT` | `requireStudentAccess` + `TenantContext` scoping |
| `PATCH` | `/activities/{activityId}/status` | `ADMIN`, `TEACHER`, `STUDENT` | Tenant-scoped lookup + `requireStudentAccess(owner)` + allowlisted status validation |
| `PATCH` | `/activities/{activityId}/reschedule` | `ADMIN`, `TEACHER`, `STUDENT` | Tenant-scoped lookup + `requireStudentAccess(owner)` + non-null date guard |
| `DELETE` | `/activities/{activityId}` | `ADMIN`, `TEACHER`, `STUDENT` | Tenant-scoped lookup + `requireStudentAccess(owner)` |
| `POST` | `/students/{studentId}/assistant` | `ADMIN`, `TEACHER`, `STUDENT` | `requireStudentAccess` + non-blank prompt validation; deterministic `RULE_BASED_GUIDANCE` |
| `GET` | `/school/analytics` | `ADMIN` | Tenant-scoped `findBySchoolId` repository queries (no cross-tenant `findAll` filtering) |

## 4. Frontend Integration
- **Client Service:** `frontend/app/services/learningPlanService.ts` (+ Vitest suite `learningPlanService.test.ts`).
- **Student Workspace:** `frontend/app/student/learning-plan/page.tsx` — plan generation, inline weekly hours target editing (`Save Hours`), goal creation, completion toggle & deletion, custom study session scheduling, weekly planner with `+1 Day` and `<input type="date">` rescheduling, activity completion & deletion, and study assistant.
- **Teacher Engagement View:** `frontend/app/teacher/learning-plans/page.tsx` — class-level student learning plan oversight.
- **Parent Portal:** `frontend/app/parent/portal/page.tsx` — read-only linked-child learning plan, goals, and study activities summary.
- **Admin Dashboard:** `frontend/app/admin/dashboard/page.tsx` — school-wide active plans, goal completion, and activity completion metrics.

## 5. Security & Multi-Tenant Guarantees
- **Tenant Isolation:** Every read, mutation, deletion, and school analytics query uses `TenantContext.getSchoolId()` with tenant-scoped repository methods (`findByIdAndSchoolId`, `findByStudentIdAndSchoolId...`, `findBySchoolId`).
- **IDOR Prevention:** All ID-based `PATCH` and `DELETE` endpoints resolve the owning `studentId` first and enforce `AcademicAccessService.requireStudentAccess(authentication, ownerStudentId)` before mutating state.
- **Rollout Guard:** `app.multi-tenant.enabled` remains `false` by default until explicitly approved for staging/production rollout.

## 6. Verification Coverage
- **Backend Unit & Security Tests:** `LearningPlanServiceTest`, `LearningPlanControllerTest`, `TwoSchoolLearningPlanSecurityTest`.
- **Frontend Tests & Build:** `learningPlanService.test.ts` (Vitest), ESLint (`--max-warnings=0`), TypeScript (`tsc --noEmit`), Next.js production build.
- **CI Gates:** GitHub Actions `Secret scanning`, `Dependency review`, `Frontend`, `Backend` (Maven tests + Trivy), `ML service`, and `Docker configuration and builds`.
- **Remaining Pre-Production Gate:** Real-browser E2E (Playwright/Cypress against live backend + MongoDB) and staging verification prior to production rollout.
