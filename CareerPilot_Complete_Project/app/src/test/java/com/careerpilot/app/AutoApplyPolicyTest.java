package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class AutoApplyPolicyTest {
    private boolean evaluate(boolean optedIn, boolean integration, boolean route,
                             boolean complete, boolean recommended, int score, int minimum,
                             String approved, String current) {
        return AutoApplyPolicy.maySubmit(optedIn, integration, route, complete,
            recommended, score, minimum, approved, current);
    }

    @Test
    public void validatesConfigurableMinimumScoreRange() {
        assertEquals(85, AutoApplyPolicy.DEFAULT_MINIMUM_SCORE);
        assertFalse(AutoApplyPolicy.isValidMinimumScore(69));
        assertTrue(AutoApplyPolicy.isValidMinimumScore(70));
        assertTrue(AutoApplyPolicy.isValidMinimumScore(85));
        assertTrue(AutoApplyPolicy.isValidMinimumScore(100));
        assertFalse(AutoApplyPolicy.isValidMinimumScore(101));
    }

    @Test
    public void requiresExplicitOptInAndAnApprovedIntegration() {
        assertFalse(evaluate(false, true, true, true, true, 95, 85, "same", "same"));
        assertFalse(evaluate(true, false, true, true, true, 95, 85, "same", "same"));
    }

    @Test
    public void requiresVerifiedRouteCompleteDraftAndRecommendedMatch() {
        assertFalse(evaluate(true, true, false, true, true, 95, 85, "same", "same"));
        assertFalse(evaluate(true, true, true, false, true, 95, 85, "same", "same"));
        assertFalse(evaluate(true, true, true, true, false, 95, 85, "same", "same"));
    }

    @Test
    public void enforcesConfiguredMatchThresholdAndValidRange() {
        assertFalse(evaluate(true, true, true, true, true, 84, 85, "same", "same"));
        assertFalse(evaluate(true, true, true, true, true, 101, 85, "same", "same"));
        assertFalse(evaluate(true, true, true, true, true, 95, 69, "same", "same"));
        assertFalse(evaluate(true, true, true, true, true, 95, 101, "same", "same"));
        assertTrue(evaluate(true, true, true, true, true, 85, 85, "same", "same"));
    }

    @Test
    public void requiresExactNonEmptyPerApplicationAuthorizationFingerprint() {
        assertFalse(evaluate(true, true, true, true, true, 95, 85, "", ""));
        assertFalse(evaluate(true, true, true, true, true, 95, 85, "approved-v1", "edited-v2"));
        assertFalse(evaluate(true, true, true, true, true, 95, 85, null, "current"));
        assertTrue(evaluate(true, true, true, true, true, 95, 85, "exact-draft", "exact-draft"));
    }
}
