package com.careerpilot.app;

/** Small, deterministic text rules used by native job cards. */
public final class JobCardTextPolicy {
    private JobCardTextPolicy() { }

    /** Presentation-only preview; the complete description remains stored and editable. */
    public static String preview(String source, int maxCharacters) {
        if (source == null) return "";
        String text = source.trim().replaceAll("\\s+", " ");
        if (text.isEmpty() || maxCharacters <= 0) return "";
        if (text.length() <= maxCharacters) return text;
        if (maxCharacters == 1) return "…";
        int cut = maxCharacters - 1;
        int boundary = text.lastIndexOf(' ', cut);
        if (boundary > 0) cut = boundary;
        cut = safeClusterBoundary(text, cut);
        return text.substring(0, cut).trim() + "…";
    }

    /**
     * Move a UTF-16 offset back to a conservative extended-grapheme boundary.
     * Handles surrogate pairs, combining/variation marks, emoji modifiers,
     * ZWJ emoji sequences, tag characters and paired regional indicators.
     * The method is deliberately presentation-only and never changes source data.
     */
    private static int safeClusterBoundary(String text, int cut) {
        if (cut > 0 && cut < text.length()
            && Character.isHighSurrogate(text.charAt(cut - 1))
            && Character.isLowSurrogate(text.charAt(cut))) {
            cut--;
        }
        boolean moved;
        do {
            moved = false;
            if (cut <= 0 || cut >= text.length()) break;
            int before = text.codePointBefore(cut);
            int after = text.codePointAt(cut);
            if (isGraphemeExtend(after) || before == 0x200D || after == 0x200D) {
                cut -= Character.charCount(before);
                moved = true;
                continue;
            }
            if (isRegionalIndicator(before) && isRegionalIndicator(after)) {
                int count = 0;
                int cursor = cut;
                while (cursor > 0) {
                    int cp = text.codePointBefore(cursor);
                    if (!isRegionalIndicator(cp)) break;
                    count++;
                    cursor -= Character.charCount(cp);
                }
                // Regional indicators form pairs; only an odd preceding run
                // means this boundary falls between the two members of a flag.
                if ((count & 1) == 1) {
                    cut -= Character.charCount(before);
                    moved = true;
                }
            }
        } while (moved);
        return Math.max(0, cut);
    }

    private static boolean isGraphemeExtend(int codePoint) {
        int type = Character.getType(codePoint);
        return type == Character.NON_SPACING_MARK
            || type == Character.COMBINING_SPACING_MARK
            || type == Character.ENCLOSING_MARK
            || (codePoint >= 0xFE00 && codePoint <= 0xFE0F)
            || (codePoint >= 0xE0100 && codePoint <= 0xE01EF)
            || (codePoint >= 0x1F3FB && codePoint <= 0x1F3FF)
            || (codePoint >= 0xE0020 && codePoint <= 0xE007F);
    }

    private static boolean isRegionalIndicator(int codePoint) {
        return codePoint >= 0x1F1E6 && codePoint <= 0x1F1FF;
    }
}
