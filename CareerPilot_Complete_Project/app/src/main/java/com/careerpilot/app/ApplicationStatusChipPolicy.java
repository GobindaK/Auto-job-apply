package com.careerpilot.app;

/** Compact, consistently toned application-status labels for job cards. */
public final class ApplicationStatusChipPolicy {
    private static final int SUCCESS = 0xff18794e;
    private static final int WARNING = 0xffb45309;
    private static final int ERROR = 0xffb42318;
    private static final int MUTED = 0xff64748b;
    private static final int BRAND = 0xff3157d5;

    private ApplicationStatusChipPolicy() { }

    public static String label(String status, boolean userConfirmedApplied) {
        String value = status == null ? "" : status.trim();
        switch (value) {
            case "Saved":
            case "Reviewing":
            case "Applied":
            case "Interview":
            case "Rejected":
            case "Offer":
                return "Applied".equals(value) && userConfirmedApplied
                    ? "Applied · Confirmed" : value;
            default:
                return "Status";
        }
    }

    public static int foreground(String status, boolean userConfirmedApplied) {
        if ("Offer".equals(status)) return SUCCESS;
        if ("Rejected".equals(status)) return ERROR;
        if ("Reviewing".equals(status)) return WARNING;
        if ("Applied".equals(status) && userConfirmedApplied) return SUCCESS;
        if ("Saved".equals(status)) return MUTED;
        return BRAND;
    }
}
