package com.careerpilot.app;

/** Enforces the product's recommendation floor independently of the backend response. */
final class MatchEligibility {
    static final int RECOMMENDATION_THRESHOLD = 70;

    private MatchEligibility() { }

    static boolean isRecommended(int score, boolean backendRecommended) {
        return backendRecommended && score >= RECOMMENDATION_THRESHOLD && score <= 100;
    }

    /** Require meaningful job text; URLs and repeated whitespace do not satisfy the minimum. */
    static boolean hasSufficientJobDescription(String description) {
        if (description == null) return false;
        String meaningful = description
            .replaceAll("https?://[^\\s<>]+", " ")
            .replaceAll("\\s+", " ")
            .trim();
        return meaningful.length() >= 80;
    }
}
