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
        return text.substring(0, cut).trim() + "…";
    }
}
