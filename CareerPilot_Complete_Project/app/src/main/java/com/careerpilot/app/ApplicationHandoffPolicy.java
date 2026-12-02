package com.careerpilot.app;

/**
 * Keeps browser handoff distinct from application submission.
 * Opening a route is only a navigation event; the student must complete and confirm
 * the employer's own application process.
 */
final class ApplicationHandoffPolicy {
    static final String ROUTE_OPENED = "ROUTE_OPENED";
    static final String OPEN_FAILED = "OPEN_FAILED";

    private ApplicationHandoffPolicy() { }

    /** Uses an employer URL only after explicit verification; otherwise falls back to the listing. */
    static String target(String employerUrl, String listingUrl, boolean employerRouteVerified) {
        String employer = employerUrl == null ? "" : employerUrl.trim();
        if (ApplicationRoutePolicy.mayUseEmployerRoute(employer, employerRouteVerified)) return employer;
        String listing = listingUrl == null ? "" : listingUrl.trim();
        return ApplicationRoutePolicy.isSafeHttpsUrl(listing) ? listing : "";
    }

    static String displayStatus(String status) {
        if (ROUTE_OPENED.equals(status)) return "ROUTE OPENED · NOT SUBMITTED";
        if (OPEN_FAILED.equals(status)) return "ROUTE NOT OPENED · RETRY AVAILABLE";
        String normalized = status == null ? "" : status.trim().replace('_', ' ');
        return normalized.isEmpty() ? "" : "APPLICATION · " + normalized;
    }

    static String routeActionLabel(String status) {
        return OPEN_FAILED.equals(status)
            ? "Retry opening application route"
            : "Open application route";
    }
}
