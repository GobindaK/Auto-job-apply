package com.careerpilot.app;

import java.util.Locale;
import java.util.Map;

/**
 * Builds local-only answer drafts for public ATS question metadata.
 * It prefills only unambiguous contact fields; contextual answers stay blank.
 * It never submits form data.
 */
final class PublicAtsQuestionDraft {
    private PublicAtsQuestionDraft() { }

    static String answerKey(int questionIndex, int fieldIndex) {
        if (questionIndex < 0 || fieldIndex < 0) throw new IllegalArgumentException("Indexes must be non-negative");
        return "atsAnswer_" + questionIndex + "_" + fieldIndex;
    }

    static boolean supportsEditableAnswer(String type) {
        String normalized = normalize(type);
        return "input_text".equals(normalized)
            || "input_textarea".equals(normalized)
            || "textarea".equals(normalized)
            || "input_email".equals(normalized)
            || "input_phone".equals(normalized);
    }

    /**
     * Prefills only unambiguous standard contact/profile fields. Custom questions such as
     * work authorization, sponsorship, demographic or eligibility questions remain blank.
     */
    static String suggestedAnswer(String fieldName, String type, Map<String,String> profile) {
        if (profile == null) return "";
        String normalizedType = normalize(type);
        if (!("input_text".equals(normalizedType)
            || "input_textarea".equals(normalizedType)
            || "textarea".equals(normalizedType)
            || "input_email".equals(normalizedType)
            || "input_phone".equals(normalizedType))) return "";

        String key = normalize(fieldName);
        String profileKey;
        if ("full_name".equals(key)) {
            if (!isTextType(normalizedType)) return "";
            profileKey = "fullName";
        } else if ("email".equals(key) || "email_address".equals(key)) {
            if (!("input_text".equals(normalizedType) || "input_email".equals(normalizedType))) return "";
            profileKey = "email";
        } else if ("phone".equals(key) || "phone_number".equals(key)) {
            if (!("input_text".equals(normalizedType) || "input_phone".equals(normalizedType))) return "";
            profileKey = "phone";
        } else if ("notice_period".equals(key)) {
            if (!isTextType(normalizedType)) return "";
            profileKey = "noticePeriod";
        } else return "";

        String value = profile.get(profileKey);
        if (value == null) return "";
        String clean = value.trim();
        if (clean.length() > 2000) clean = clean.substring(0, 2000);
        return clean;
    }

    private static boolean isTextType(String type) {
        return "input_text".equals(type)
            || "input_textarea".equals(type)
            || "textarea".equals(type);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_+|_+$", "");
    }
}
