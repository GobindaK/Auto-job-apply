package com.careerpilot.app;

import java.util.Locale;

/** Compact, consistently toned application-status labels for job cards. */
public final class ApplicationStatusChipPolicy {
    private static final int SUCCESS = 0xff18794e;
    private static final int WARNING = 0xffb45309;
    private static final int ERROR = 0xffb42318;
    private static final int MUTED = 0xff64748b;
    private static final int BRAND = 0xff3157d5;

    private ApplicationStatusChipPolicy() { }

    /** Canonicalize known persisted values so label and tone never disagree. */
    private static String canonicalStatus(String status) {
        if (status == null) return "";
        switch (status.trim().toLowerCase(Locale.ROOT)) {
            case "saved": return "Saved";
            case "reviewing": return "Reviewing";
            case "applied": return "Applied";
            case "interview": return "Interview";
            case "rejected": return "Rejected";
            case "offer": return "Offer";
            default: return "";
        }
    }

    /** Normalize persisted state before checking the explicit user-confirmation marker. */
    public static boolean isUserConfirmedApplied(String status, String confirmation) {
        return "Applied".equals(canonicalStatus(status))
            && "USER_CONFIRMED".equals(confirmation == null ? "" : confirmation.trim());
    }

    public static String label(String status, boolean userConfirmedApplied) {
        String value = canonicalStatus(status);
        if (value.isEmpty()) return "Status";
        return "Applied".equals(value) && userConfirmedApplied
            ? "Applied · Confirmed" : value;
    }

    /** Canonical screen-reader label; never exposes legacy raw persistence values. */
    public static String accessibilityDescription(String status, boolean userConfirmedApplied) {
        String spoken = label(status, userConfirmedApplied);
        if ("Applied · Confirmed".equals(spoken)) spoken = "Applied · Confirmed by you";
        return "Application status: " + spoken;
    }

    public static int foreground(String status, boolean userConfirmedApplied) {
        String value = canonicalStatus(status);
        if ("Offer".equals(value)) return SUCCESS;
        if ("Rejected".equals(value)) return ERROR;
        if ("Reviewing".equals(value)) return WARNING;
        if ("Applied".equals(value) && userConfirmedApplied) return SUCCESS;
        if ("Saved".equals(value)) return MUTED;
        return BRAND;
    }
}
