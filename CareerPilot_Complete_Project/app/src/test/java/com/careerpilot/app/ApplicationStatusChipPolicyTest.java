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

    @Test public void userConfirmationIsShownWithoutShouting() {
        assertEquals("Applied · Confirmed", ApplicationStatusChipPolicy.label("Applied", true));
    }

    @Test public void missingOrUnexpectedStatusFallsBackSafely() {
        assertEquals("Status", ApplicationStatusChipPolicy.label(null, false));
        assertEquals("Status", ApplicationStatusChipPolicy.label("unknown", false));
    }

    @Test public void statusColorsCommunicateOutcome() {
        assertEquals(0xff18794e, ApplicationStatusChipPolicy.foreground("Offer", false));
        assertEquals(0xffb42318, ApplicationStatusChipPolicy.foreground("Rejected", false));
        assertEquals(0xffb45309, ApplicationStatusChipPolicy.foreground("Reviewing", false));
        assertEquals(0xff18794e, ApplicationStatusChipPolicy.foreground("Applied", true));
    }

    @Test public void unconfirmedAppliedDoesNotImplySuccess() {
        assertEquals(0xff3157d5, ApplicationStatusChipPolicy.foreground("Applied", false));
    }
}
