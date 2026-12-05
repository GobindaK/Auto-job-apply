package com.careerpilot.app;

/** Semantic colors and interaction feedback shared by CareerPilot's native views. */
public final class CareerPilotUiPolicy {
    private static final int SUCCESS = 0xff18794e;
    private static final int WARNING = 0xffb45309;
    private static final int ERROR = 0xffb42318;
    private static final int MUTED = 0xff64748b;

    private CareerPilotUiPolicy() { }

    /** Returns a low-contrast surface that matches the foreground status tone. */
    public static int statusSurfaceFor(int foregroundColor) {
        if (foregroundColor == SUCCESS) return 0xffeaf7ef;
        if (foregroundColor == WARNING) return 0xfffff7e8;
        if (foregroundColor == ERROR) return 0xfffff1f0;
        if (foregroundColor == MUTED) return 0xfff1f5f9;
        return 0xffeaf0ff;
    }

    /** Uses a visible but restrained ripple for both filled and tonal actions. */
    public static int rippleColorFor(boolean primary) {
        return primary ? 0x33ffffff : 0x223157d5;
    }

    /** Use a two-row tab layout when system text scaling would crowd four equal-width tabs. */
    public static boolean usesExpandedNavigation(float fontScale) {
        return !Float.isNaN(fontScale) && !Float.isInfinite(fontScale) && fontScale >= 1.3f;
    }

    /** Job-board search actions stack vertically when enlarged text would squeeze labels. */
    public static boolean usesStackedSearchActions(float fontScale) {
        return usesExpandedNavigation(fontScale);
    }

    /** Stack the tertiary action below the primary pair when horizontal room is tight. */
    public static boolean usesStackedJobActions(float fontScale, int windowWidthDp) {
        return usesExpandedNavigation(fontScale) || windowWidthDp < 360;
    }

    /**
     * Phone-width application metrics use two readable columns; wide windows may use three.
     * Large text always takes precedence over width so captions remain legible.
     */
    public static int applicationMetricColumns(float fontScale, int availableWidthDp) {
        if (usesExpandedNavigation(fontScale) || availableWidthDp < 560) return 2;
        return 3;
    }

    /** Accessible single-focus summary for an Applications metric card. */
    public static String applicationMetricAccessibilityLabel(String label, String value) {
        String safeLabel = normalizeAccessibilityText(label);
        String safeValue = normalizeAccessibilityText(value);
        if (safeLabel.isEmpty()) safeLabel = "Application metric";
        if (safeValue.isEmpty()) safeValue = "Not available";
        return safeLabel + ": " + safeValue;
    }

    /**
     * Collapse Unicode whitespace/space separators so TalkBack reads a concise phrase,
     * even when labels originate from localized or formatted values.
     */
    private static String normalizeAccessibilityText(String value) {
        if (value == null || value.isEmpty()) return "";
        StringBuilder normalized = new StringBuilder(value.length());
        boolean pendingSpace = false;
        for (int offset = 0; offset < value.length();) {
            int codePoint = value.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint)) {
                pendingSpace = normalized.length() > 0;
            } else {
                if (pendingSpace) normalized.append(' ');
                normalized.appendCodePoint(codePoint);
                pendingSpace = false;
            }
        }
        return normalized.toString();
    }

    /** Tighten the first page heading; retain clear separation between later sections. */
    public static int sectionHeadingTopSpacingDp(boolean firstSection) {
        return firstSection ? 8 : 18;
    }

    /** Row height keeps two-line tab labels readable at large accessibility font scales. */
    public static int navigationRowHeightDp(float fontScale) {
        float safeScale = Float.isNaN(fontScale) || Float.isInfinite(fontScale)
            ? 1f : Math.max(1f, Math.min(fontScale, 4f));
        return Math.max(56, (int) Math.ceil(30f * safeScale + 12f));
    }
    /**
     * Responsive horizontal inset for job cards. Keep narrow phones compact,
     * while giving text and actions more breathing room on tablet-sized windows.
     */
    public static int jobCardHorizontalPaddingDp(int availableWidthDp) {
        if (availableWidthDp < 360) return 14;
        if (availableWidthDp < 600) return 16;
        if (availableWidthDp < 840) return 20;
        return 24;
    }

    /** Outer page gutters scale with the usable window rather than hard-coded phone margins. */
    public static int pageHorizontalPaddingDp(int windowWidthDp) {
        if (windowWidthDp < 360) return 14;
        if (windowWidthDp < 600) return 18;
        if (windowWidthDp < 840) return 24;
        return 28;
    }

    /** Center the content column on large windows to avoid tablet-length reading lines. */
    public static int maxContentWidthDp(int availableWidthDp) {
        return maxContentWidthDp(availableWidthDp, 1f);
    }

    /** Large accessibility text uses a narrower reading column on wide windows. */
    public static int maxContentWidthDp(int availableWidthDp, float fontScale) {
        if (availableWidthDp <= 840) return -1;
        float safeScale = Float.isNaN(fontScale) || Float.isInfinite(fontScale)
            ? 1f : Math.max(1f, Math.min(fontScale, 4f));
        return safeScale >= 1.3f ? 720 : 840;
    }

}
