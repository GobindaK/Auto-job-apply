package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class MatchEligibilityTest {
    @Test public void rejectsScoresBelowTheSeventyPercentFloor() {
        assertFalse(MatchEligibility.isRecommended(69, true));
        assertFalse(MatchEligibility.isRecommended(0, true));
    }

    @Test public void acceptsSeventyAndAboveOnlyWhenBackendAlsoRecommends() {
        assertTrue(MatchEligibility.isRecommended(70, true));
        assertTrue(MatchEligibility.isRecommended(100, true));
        assertFalse(MatchEligibility.isRecommended(70, false));
    }

    @Test public void rejectsOutOfRangeScores() {
        assertFalse(MatchEligibility.isRecommended(-1, true));
        assertFalse(MatchEligibility.isRecommended(101, true));
    }
}
