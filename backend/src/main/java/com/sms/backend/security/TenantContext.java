package com.sms.backend.security;

/**
 * Thread-local holder for the active authenticated school tenant identifier.
 * Always clear in a finally block at the end of request/job execution.
 */
public final class TenantContext {
    private static final ThreadLocal<String> CURRENT_SCHOOL_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setSchoolId(String schoolId) {
        if (schoolId == null || schoolId.isBlank()) {
            CURRENT_SCHOOL_ID.remove();
        } else {
            CURRENT_SCHOOL_ID.set(schoolId.trim());
        }
    }

    public static String getSchoolId() {
        return CURRENT_SCHOOL_ID.get();
    }

    public static void clear() {
        CURRENT_SCHOOL_ID.remove();
    }
}
