package com.careerpilot.app;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Bounded, deterministic assembly of text explicitly supplied through Android intents. */
final class SharedPayloadAssembler {
    static final int MAX_CHARS = 131072;
    static final int MAX_UTF8_BYTES = 131072;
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
        int separatorBytes = target.length() == 0 ? 0 : 1;
        int remainingBytes = MAX_UTF8_BYTES - utf8Length(target.toString()) - separatorBytes;
        if (remainingBytes <= 0) return;
        clean = prefixWithinUtf8Bytes(clean, remainingBytes);
        if (clean.isEmpty()) return;
        seen.add(clean);
        if (separatorBytes > 0) target.append('\n');
        target.append(clean);
    }

    /** Counts UTF-8 bytes conservatively; unpaired UTF-16 surrogates count as three bytes. */
    static int utf8Length(String value) {
        if (value == null || value.isEmpty()) return 0;
        int bytes = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c <= 0x7f) bytes++;
            else if (c <= 0x7ff) bytes += 2;
            else if (Character.isHighSurrogate(c) && i + 1 < value.length()
                && Character.isLowSurrogate(value.charAt(i + 1))) {
                bytes += 4;
                i++;
            } else bytes += 3;
        }
        return bytes;
    }

    private static String prefixWithinUtf8Bytes(String value, int maxBytes) {
        StringBuilder result = new StringBuilder(Math.min(value.length(), maxBytes));
        int used = 0;
        for (int i = 0; i < value.length();) {
            char c = value.charAt(i);
            int units = 1;
            int bytes;
            if (c <= 0x7f) bytes = 1;
            else if (c <= 0x7ff) bytes = 2;
            else if (Character.isHighSurrogate(c) && i + 1 < value.length()
                && Character.isLowSurrogate(value.charAt(i + 1))) {
                bytes = 4;
                units = 2;
            } else bytes = 3;
            if (used + bytes > maxBytes) break;
            result.append(value, i, i + units);
            used += bytes;
            i += units;
        }
        return result.toString();
    }
}
