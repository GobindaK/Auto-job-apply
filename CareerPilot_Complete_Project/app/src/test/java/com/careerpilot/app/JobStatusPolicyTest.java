package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class JobStatusPolicyTest {
    @Test public void blocksNewAppliedTransitionsAtDailyLimit() {
        assertFalse(JobStatusPolicy.canMarkApplied("Saved", 20, 20));
        assertFalse(JobStatusPolicy.canMarkApplied("Reviewing", 21, 20));
    }

    @Test public void allowsAppliedTransitionsBelowDailyLimit() {
        assertTrue(JobStatusPolicy.canMarkApplied("Saved", 19, 20));
        assertTrue(JobStatusPolicy.canMarkApplied("Interview", 0, 20));
    }

    @Test public void existingAppliedRecordCanRemainAppliedAtLimit() {
        assertTrue(JobStatusPolicy.canMarkApplied("Applied", 20, 20));
    }

    @Test public void markingAppliedRequiresExplicitUserConfirmationAndStillHonorsLimit() {
        assertFalse(JobStatusPolicy.canRecordAppliedAfterUserConfirmation("Saved", 0, 20, false));
        assertTrue(JobStatusPolicy.canRecordAppliedAfterUserConfirmation("Saved", 19, 20, true));
        assertFalse(JobStatusPolicy.canRecordAppliedAfterUserConfirmation("Saved", 20, 20, true));
    }

    @Test public void confirmationCopyDistinguishesOpeningRouteFromSubmitting() {
        String message = JobStatusPolicy.submissionConfirmationMessage();
        assertTrue(message.contains("final Submit action"));
        assertTrue(message.contains("Opening a job or application page"));
        assertTrue(message.contains("cannot verify"));
    }

    @Test public void appliedDateIsSetOnlyForAppliedStatus() {
        assertEquals("2026-11-30", JobStatusPolicy.appliedDateFor("Applied", "2026-11-30"));
        assertEquals("", JobStatusPolicy.appliedDateFor("Interview", "2026-11-30"));
        assertEquals("", JobStatusPolicy.appliedDateFor("Applied", null));
    }
}
