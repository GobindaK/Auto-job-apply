package com.careerpilot.app;

/** Keeps the application tracker limit and applied-date rules consistent across screens. */
public final class JobStatusPolicy {
    private JobStatusPolicy() { }

    /**
     * Existing Applied records may remain Applied at the daily cap. A new transition to
     * Applied is blocked once the configured tracker limit has been reached.
     */
    public static boolean canMarkApplied(String currentStatus, int appliedToday, int dailyLimit) {
        return "Applied".equals(currentStatus) || appliedToday < Math.max(0, dailyLimit);
    }

    /**
     * A tracker entry may be marked Applied only after the user explicitly confirms
     * completing the employer's final Submit action. Browser handoff is not submission.
     */
    public static boolean canRecordAppliedAfterUserConfirmation(String currentStatus,
            int appliedToday, int dailyLimit, boolean userConfirmedSubmission) {
        return userConfirmedSubmission && canMarkApplied(currentStatus, appliedToday, dailyLimit);
    }

    public static String submissionConfirmationMessage() {
        return "Only confirm after you completed the employer's final Submit action. Opening a job or application page, or saving a draft, does not count. CareerPilot cannot verify that the employer received it.";
    }

    /** Only records currently marked Applied retain today's applied date. */
    public static String appliedDateFor(String targetStatus, String today) {
        if (!"Applied".equals(targetStatus) || today == null) return "";
        return today.trim();
    }
}
