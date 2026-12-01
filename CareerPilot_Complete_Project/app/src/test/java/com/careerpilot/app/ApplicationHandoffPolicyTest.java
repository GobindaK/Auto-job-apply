package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class ApplicationHandoffPolicyTest {
    @Test public void onlyExplicitlyVerifiedEmployerRouteIsSelected() {
        String employer = "https://careers.acme.example/jobs/123";
        String listing = "https://www.linkedin.com/jobs/view/123456789";
        assertEquals(employer, ApplicationHandoffPolicy.target(employer, listing, true));
        assertEquals(listing, ApplicationHandoffPolicy.target(employer, listing, false));
    }

    @Test public void unsafeOrUnverifiedEmployerRouteFallsBackToOriginalListing() {
        String listing = "https://www.naukri.com/job-listings-network-engineer-123";
        assertEquals(listing, ApplicationHandoffPolicy.target("https://evil.example/apply", listing, false));
        assertEquals(listing, ApplicationHandoffPolicy.target("http://careers.acme.example/apply", listing, true));
    }

    @Test public void missingOrUnsafeRoutesProduceNoHandoffTarget() {
        assertEquals("", ApplicationHandoffPolicy.target("", "", false));
        assertEquals("", ApplicationHandoffPolicy.target("https://careers.acme.example/apply", "http://localhost/apply", false));
    }

    @Test public void openedRouteIsExplicitlyNotAnApplicationSubmission() {
        assertEquals("ROUTE OPENED · NOT SUBMITTED",
            ApplicationHandoffPolicy.displayStatus(ApplicationHandoffPolicy.ROUTE_OPENED));
        assertEquals("Open application route",
            ApplicationHandoffPolicy.routeActionLabel(ApplicationHandoffPolicy.ROUTE_OPENED));
    }

    @Test public void failedRouteExplainsThatRetryIsAvailable() {
        assertEquals("ROUTE NOT OPENED · RETRY AVAILABLE",
            ApplicationHandoffPolicy.displayStatus(ApplicationHandoffPolicy.OPEN_FAILED));
        assertEquals("Retry opening application route",
            ApplicationHandoffPolicy.routeActionLabel(ApplicationHandoffPolicy.OPEN_FAILED));
    }

    @Test public void preparationStatusesRemainDistinctFromHandoffStatuses() {
        assertEquals("APPLICATION · NEEDS INFORMATION",
            ApplicationHandoffPolicy.displayStatus("NEEDS_INFORMATION"));
    }
}
