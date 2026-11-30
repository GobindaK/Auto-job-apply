package com.careerpilot.app;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Bounded, deterministic assembly of text explicitly supplied through Android intents. */
final class SharedPayloadAssembler {
    static final int MAX_CHARS = 131072;
    static final int MAX_PARTS = 64;
    static final int MAX_STREAMS = 8;
    static final int MAX_CLIP_ITEMS = 16;
    static final int MAX_STREAM_CHARS = 65536;

    private static final String SEND = "android.intent.action.SEND";
    private static final String SEND_MULTIPLE = "android.intent.action.SEND_MULTIPLE";
    private static final String VIEW = "android.intent.action.VIEW";
    private static final String PROCESS_TEXT = "android.intent.action.PROCESS_TEXT";

    private SharedPayloadAssembler() { }

    static boolean supportsAction(String action) {
        return SEND.equals(action) || SEND_MULTIPLE.equals(action)
            || VIEW.equals(action) || PROCESS_TEXT.equals(action);
    }

    static String assemble(String action, String plainText, String htmlText, String subject,
                           String viewUrl, String processText, List<String> additionalParts) {
        if (!supportsAction(action)) return "";
        StringBuilder result = new StringBuilder();
        Set<String> seen = new LinkedHashSet<>();

        if (SEND.equals(action) || SEND_MULTIPLE.equals(action)) {
            append(result, seen, plainText);
            append(result, seen, htmlText);
            if (additionalParts != null) {
                for (String part : additionalParts) {
                    if (seen.size() >= MAX_PARTS || result.length() >= MAX_CHARS) break;
                    append(result, seen, part);
                }
            }
        } else if (VIEW.equals(action)) {
            append(result, seen, viewUrl);
        } else if (PROCESS_TEXT.equals(action)) {
            append(result, seen, processText);
        }

        if (SEND.equals(action) || SEND_MULTIPLE.equals(action)) {
            append(result, seen, subject);
        }
        return result.toString();
    }

    static boolean isSupportedTextMime(String value) {
        if (value == null) return false;
        int separator = value.indexOf(';');
        String mime = (separator < 0 ? value : value.substring(0, separator))
            .trim().toLowerCase(Locale.ROOT);
        return "text/plain".equals(mime) || "text/html".equals(mime)
            || "text/uri-list".equals(mime);
    }

    private static void append(StringBuilder target, Set<String> seen, String value) {
        if (value == null) return;
        String clean = value.trim();
        if (clean.isEmpty() || seen.contains(clean) || seen.size() >= MAX_PARTS
            || target.length() >= MAX_CHARS) return;
        int separatorLength = target.length() == 0 ? 0 : 1;
        int remaining = MAX_CHARS - target.length() - separatorLength;
        if (remaining <= 0) return;
        if (clean.length() > remaining) {
            int end = remaining;
            if (end > 0 && Character.isHighSurrogate(clean.charAt(end - 1))) end--;
            clean = clean.substring(0, end);
        }
        if (clean.isEmpty()) return;
        seen.add(clean);
        if (separatorLength > 0) target.append('\n');
        target.append(clean);
    }
}
