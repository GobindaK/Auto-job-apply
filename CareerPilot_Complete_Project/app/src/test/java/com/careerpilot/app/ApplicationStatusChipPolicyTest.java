package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ApplicationStatusChipPolicyTest {
    @Test public void knownStatusesUseShortHumanReadableLabels() {
        assertEquals("Saved", ApplicationStatusChipPolicy.label("Saved", false));
        assertEquals("Reviewing", ApplicationStatusChipPolicy.label("Reviewing", false));
        assertEquals("Applied", ApplicationStatusChipPolicy.label("Applied", false));
        assertEquals("Interview", ApplicationStatusChipPolicy.label("Interview", false));
        assertEquals("Rejected", ApplicationStatusChipPolicy.label("Rejected", false));
        assertEquals("Offer", ApplicationStatusChipPolicy.label("Offer", false));
    }

    @Test public void statusWhitespaceAndCaseAreNormalizedConsistently() {
        assertEquals("Applied · Confirmed", ApplicationStatusChipPolicy.label("  applied  ", true));
        assertEquals(0xff18794e, ApplicationStatusChipPolicy.foreground(" APPLIED ", true));
        assertEquals(0xff3157d5, ApplicationStatusChipPolicy.foreground(" applied ", false));
        assertEquals("Reviewing", ApplicationStatusChipPolicy.label("REVIEWING", false));
        assertEquals(0xffb45309, ApplicationStatusChipPolicy.foreground(" reviewing ", false));
    }

    @Test public void missingOrUnexpectedStatusFallsBackSafely() {
        assertEquals("Status", ApplicationStatusChipPolicy.label(null, false));
        assertEquals("Status", ApplicationStatusChipPolicy.label("unknown", false));
        assertEquals(0xff3157d5, ApplicationStatusChipPolicy.foreground(null, false));
        assertEquals(0xff3157d5, ApplicationStatusChipPolicy.foreground("unknown", false));
    }

    @Test public void userConfirmationIsShownWithoutShouting() {
        assertEquals("Applied · Confirmed", ApplicationStatusChipPolicy.label("Applied", true));
    }

    @Test public void statusColorsCommunicateOutcome() {
        assertEquals(0xff18794e, ApplicationStatusChipPolicy.foreground("Offer", false));
        assertEquals(0xffb42318, ApplicationStatusChipPolicy.foreground("Rejected", false));
        assertEquals(0xffb45309, ApplicationStatusChipPolicy.foreground("Reviewing", false));
        assertEquals(0xff18794e, ApplicationStatusChipPolicy.foreground("Applied", true));
    }

    @Test public void confirmationMarkerMatchesNormalizedPersistedStatus() {
        assertEquals(true, ApplicationStatusChipPolicy.isUserConfirmedApplied(
            "  applied  ", " USER_CONFIRMED "));
        assertEquals(false, ApplicationStatusChipPolicy.isUserConfirmedApplied(
            "Applied", "AUTO_SUBMITTED"));
        assertEquals(false, ApplicationStatusChipPolicy.isUserConfirmedApplied(
            "Saved", "USER_CONFIRMED"));
        assertEquals(false, ApplicationStatusChipPolicy.isUserConfirmedApplied(
            null, "USER_CONFIRMED"));
    }

    @Test public void accessibilityDescriptionUsesCanonicalLabelAndExplicitConfirmation() {
        assertEquals("Application status: Applied · Confirmed by you",
            ApplicationStatusChipPolicy.accessibilityDescription("  applied  ", true));
        assertEquals("Application status: Reviewing",
            ApplicationStatusChipPolicy.accessibilityDescription(" REVIEWING ", false));
        assertEquals("Application status: Status",
            ApplicationStatusChipPolicy.accessibilityDescription("legacy-unknown", false));
    }

    @Test public void unconfirmedAppliedDoesNotImplySuccess() {
        assertEquals(0xff3157d5, ApplicationStatusChipPolicy.foreground("Applied", false));
    }
}
