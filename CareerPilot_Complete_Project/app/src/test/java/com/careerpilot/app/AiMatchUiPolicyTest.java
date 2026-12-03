package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class AiMatchUiPolicyTest {
    @Test public void identifiesOnlyTheMatchingJob() {
        assertEquals("Matching…", AiMatchUiPolicy.actionLabel(true, true, false));
        assertTrue(AiMatchUiPolicy.showProgress(true, true));
        assertFalse(AiMatchUiPolicy.showProgress(true, false));
    }

    @Test public void otherCardsExplainWhyActionIsDisabled() {
        assertEquals("Wait for current match", AiMatchUiPolicy.actionLabel(true, false, true));
        assertTrue(AiMatchUiPolicy.actionDescription(true, false, false).contains("another job"));
    }

    @Test public void idleCardOffersRunOrRefresh() {
        assertEquals("Run AI match", AiMatchUiPolicy.actionLabel(false, false, false));
        assertEquals("Refresh AI match", AiMatchUiPolicy.actionLabel(false, false, true));
        assertFalse(AiMatchUiPolicy.showProgress(false, true));
    }

    @Test public void descriptionsRemainJobSpecific() {
        assertTrue(AiMatchUiPolicy.actionDescription(false, false, false).endsWith("this job"));
        assertTrue(AiMatchUiPolicy.actionDescription(true, true, false).contains("this job"));
    }
}
