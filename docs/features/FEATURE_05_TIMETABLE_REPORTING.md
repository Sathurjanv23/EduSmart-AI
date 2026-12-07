# Feature 05: Academic Timetable, Scheduling & Reporting System

**Repository:** `https://github.com/Sathurjanv23/EduSmart-AI`  
**Developer:** Sathu ONLY (`sathurjanv.23@uom.lk`)  
**Starting `main` SHA:** `fbbacbddbb8d7aa1f927ca5d9edb048edaff67ba`

---

## 1. Repository Audit & Gap Matrix

| Capability | Pre-05 Status | Action Taken | PR |
|---|---|---|---|
| Timetable Model & CRUD (`TimetableController`) | Existing, lacked authorization & conflict detection | Hardened with `AcademicAccessService`, `term`, `publishedAt`/`publishedBy`, `@Version`, teacher/room/class overlap detection | PR #47 |
| Teacher Personal Schedule (`/api/timetables/teacher/me`) | Missing | Added `/teacher/me` endpoint & `/teacher/timetable` UI | PR #47, #48 |
| Student Published Timetable | Missing | Added published-only filtering & `/student/timetable` UI | PR #47, #48 |
| Attendance, Marks, Assignment, Exam Reporting | Complete (Features 01–04) | Reused existing secured endpoints & dashboards | — |

---

## 2. PR Dependency Map (All Targeting `main`)

1. **[PR #47](https://github.com/Sathurjanv23/EduSmart-AI/pull/47)** (`feature/05-01-timetable-conflicts-security` → `main`) — Timetable conflict detection, authorization, publication, `TimetableServiceTest`.
2. **[PR #48](https://github.com/Sathurjanv23/EduSmart-AI/pull/48)** (`feature/05-02-timetable-frontend` → `main`, depends on #47) — `timetableService.ts`, `/student/timetable`, `/teacher/timetable`.
3. **[PR #49](https://github.com/Sathurjanv23/EduSmart-AI/pull/49)** (`feature/05-03-academic-reporting-docs` → `main`, depends on #47, #48) — Feature 05 documentation & cumulative verification.
