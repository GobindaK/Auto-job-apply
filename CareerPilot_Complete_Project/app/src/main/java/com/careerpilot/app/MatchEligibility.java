package com.careerpilot.app;

/** Enforces the product's recommendation floor independently of the backend response. */
final class MatchEligibility {
    static final int RECOMMENDATION_THRESHOLD = 70;

    private MatchEligibility() { }

    static boolean isRecommended(int score, boolean backendRecommended) {
        return backendRecommended && score >= RECOMMENDATION_THRESHOLD && score <= 100;
    }
}
