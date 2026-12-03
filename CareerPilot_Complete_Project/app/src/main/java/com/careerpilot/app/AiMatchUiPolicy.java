package com.careerpilot.app;

/** Per-card state for the single in-flight AI matching request. */
public final class AiMatchUiPolicy {
    private AiMatchUiPolicy() { }

    public static String actionLabel(boolean busy, boolean matchingThisJob, boolean hasScore) {
        if (busy) return matchingThisJob ? "Matching…" : "Wait for current match";
        return hasScore ? "Refresh AI match" : "Run AI match";
    }

    public static boolean showProgress(boolean busy, boolean matchingThisJob) {
        return busy && matchingThisJob;
    }

    /** One concise, contextual announcement for the grouped progress indicator. */
    public static String progressDescription(String title, String company) {
        return "Matching your resume to " + context(title, company) + ". Please wait.";
    }

    public static String actionDescription(boolean busy, boolean matchingThisJob, boolean hasScore) {
        if (busy && matchingThisJob) return "AI matching is in progress for this job";
        if (busy) return "AI matching is busy with another job; this action is temporarily unavailable";
        return hasScore ? "Refresh the AI match for this job" : "Run AI match for this job";
    }

    /** Contextual action labels help TalkBack distinguish repeated controls across job cards. */
    public static String context(String title, String company) {
        String safeTitle = clean(title, "this job");
        String safeCompany = clean(company, "the listed company");
        return safeTitle + " at " + safeCompany;
    }

    public static String openOriginalDescription(String title, String company) {
        return "Open the original job listing for " + context(title, company);
    }

    public static String saveDescription(String title, String company) {
        return "Save " + context(title, company) + " to Applications";
    }

    public static String alreadySavedDescription(String title, String company) {
        return "Already saved: " + context(title, company);
    }

    public static String statusDescription(String title, String company) {
        return "Update application status for " + context(title, company);
    }

    public static String draftDescription(boolean existingDraft, String title, String company) {
        return (existingDraft ? "Review application draft for " : "Prepare application draft for ")
            + context(title, company);
    }

    public static String moreActionsDescription(String title, String company) {
        return "More job actions for " + context(title, company);
    }

    private static String clean(String value, String fallback) {
        String normalized = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (normalized.isEmpty()) return fallback;
        final int maxCodePoints = 80;
        int count = normalized.codePointCount(0, normalized.length());
        if (count <= maxCodePoints) return normalized;
        int end = normalized.offsetByCodePoints(0, maxCodePoints - 1);
        return normalized.substring(0, end) + "…";
    }
}
