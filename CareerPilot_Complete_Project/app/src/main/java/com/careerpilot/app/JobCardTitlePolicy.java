package com.careerpilot.app;

/** Keeps imported job titles visually compact without hiding their accessible text. */
public final class JobCardTitlePolicy {
    private static final int MAX_VISIBLE_LINES = 3;
    private static final int MAX_ACCESSIBLE_CODE_POINTS = 240;

    private JobCardTitlePolicy() { }

    /** Give job titles more visible room as system text grows, without making cards unbounded. */
    public static int maxVisibleLines(float fontScale) {
        if (Float.isNaN(fontScale) || Float.isInfinite(fontScale)) return MAX_VISIBLE_LINES;
        if (fontScale >= 2.0f) return 5;
        if (fontScale >= 1.3f) return 4;
        return MAX_VISIBLE_LINES;
    }

    /** Preserve readable whitespace and punctuation while bounding hostile/accidental title length. */
    public static String accessibilityDescription(String source) {
        String title = source == null ? "" : source.trim().replaceAll("\\s+", " ");
        if (title.isEmpty()) title = "Job opening";
        int count = title.codePointCount(0, title.length());
        if (count > MAX_ACCESSIBLE_CODE_POINTS) {
            int end = title.offsetByCodePoints(0, MAX_ACCESSIBLE_CODE_POINTS - 1);
            title = title.substring(0, end) + "…";
        }
        return "Job title: " + title;
    }
}
