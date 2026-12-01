package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class AutoApplyPolicyTest {
    private boolean evaluate(boolean optedIn, boolean integration, boolean route,
                             boolean complete, boolean recommended, int score,
                             String approved, String current) {
        return AutoApplyPolicy.maySubmit(optedIn, integration, route, complete,
            recommended, score, approved, current);
    }

    @Test
    public void requiresExplicitOptInAndAnApprovedIntegration() {
        assertFalse(evaluate(false, true, true, true, true, 95, "same", "same"));
        assertFalse(evaluate(true, false, true, true, true, 95, "same", "same"));
    }

    @Test
    public void requiresVerifiedRouteCompleteDraftAndRecommendedMatch() {
        assertFalse(evaluate(true, true, false, true, true, 95, "same", "same"));
        assertFalse(evaluate(true, true, true, false, true, 95, "same", "same"));
        assertFalse(evaluate(true, true, true, true, false, 95, "same", "same"));
    }

    @Test
    public void enforcesTheFixedSeventyPercentRecommendationFloor() {
        assertEquals(70, AutoApplyPolicy.MINIMUM_RECOMMENDED_SCORE);
        assertFalse(evaluate(true, true, true, true, true, 69, "same", "same"));
        assertTrue(evaluate(true, true, true, true, true, 70, "same", "same"));
        assertTrue(evaluate(true, true, true, true, true, 100, "same", "same"));
        assertFalse(evaluate(true, true, true, true, true, 101, "same", "same"));
    }

    @Test
    public void requiresExactNonEmptyPerApplicationAuthorizationFingerprint() {
        assertFalse(evaluate(true, true, true, true, true, 95, "", ""));
        assertFalse(evaluate(true, true, true, true, true, 95, "approved-v1", "edited-v2"));
        assertFalse(evaluate(true, true, true, true, true, 95, null, "current"));
        assertTrue(evaluate(true, true, true, true, true, 95, "exact-draft", "exact-draft"));
    }
}
