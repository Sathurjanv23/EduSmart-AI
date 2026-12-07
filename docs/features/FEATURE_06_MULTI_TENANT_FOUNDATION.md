# Feature 06: Multi-Tenant School Foundation

**Repository:** `https://github.com/Sathurjanv23/EduSmart-AI`  
**Developer:** Sathu ONLY (`sathurjanv.23@uom.lk`)  
**Starting `main` SHA:** `957eeabe177104a12a28b445caf922a6e9989b3e`

---

## 1. Repository Audit & Gap Matrix

| Capability | Pre-06 Status | Action Taken | PR |
|---|---|---|---|
| School Tenant Model (`School`, `SchoolRepository`) | Missing | Implemented `School` (`code` unique, `timezone`, `status`) | PR #50 |
| Tenant Membership (`SchoolMembership`, `SchoolMembershipRepository`) | Missing | Implemented `SchoolMembership` (unique `userId + schoolId`, `role`, `status`) | PR #50 |
| Server-Side Tenant Context & Guard (`TenantContext`, `TenantAccessService`) | Missing | Implemented ThreadLocal `TenantContext` + fail-closed `TenantAccessService` | PR #50 |
| School Switching API (`TenantController`, `SecurityConfig`) | Missing | Implemented `/api/tenants/my-schools` & `/api/tenants/switch/{schoolId}` | PR #51 |
| Frontend School Switcher (`tenantService.ts`, `SchoolSwitcher.tsx`) | Missing | Implemented `tenantService.ts` & `SchoolSwitcher.tsx` | PR #52 |

---

## 2. Legacy Data Migration Plan
1. **Inventory:** Existing collections (`students`, `marks`, `assignments`, `assignment_submissions`, `exams`, `exam_attempts`, `timetables`, `attendance`) currently lack `schoolId`.
2. **Dry-Run & Backfill:** Provision default `School` record, map unambiguous legacy records in staging, quarantine ambiguous records, and verify counts before enabling strict repository-level `schoolId` filtering.
3. **Rollback:** Restore pre-migration MongoDB snapshot; `School` and `SchoolMembership` collections are additive and non-destructive.

---

## 3. PR Dependency Map (All Targeting `main`)
1. **[PR #50](https://github.com/Sathurjanv23/EduSmart-AI/pull/50)** (`feature/06-01-tenant-domain-membership` → `main`)
2. **[PR #51](https://github.com/Sathurjanv23/EduSmart-AI/pull/51)** (`feature/06-02-school-switching-api` → `main`, depends on #50)
3. **[PR #52](https://github.com/Sathurjanv23/EduSmart-AI/pull/52)** (`feature/06-03-frontend-school-switcher` → `main`, depends on #50, #51)
4. **[PR #53](https://github.com/Sathurjanv23/EduSmart-AI/pull/53)** (`feature/06-04-multitenant-docs-migration` → `main`, depends on #50–#52)
