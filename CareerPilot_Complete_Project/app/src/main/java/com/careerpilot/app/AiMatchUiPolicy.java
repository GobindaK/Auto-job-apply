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

    public static String actionDescription(boolean busy, boolean matchingThisJob, boolean hasScore) {
        if (busy && matchingThisJob) return "AI matching is in progress for this job";
        if (busy) return "AI matching is busy with another job; this action is temporarily unavailable";
        return hasScore ? "Refresh the AI match for this job" : "Run AI match for this job";
    }
}
