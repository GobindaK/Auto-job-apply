package com.careerpilot.app;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Builds local-only answer drafts for public ATS question metadata.
 * Profile suggestions are limited to exact contact fields. Choice answers are always
 * selected by the user from the provider's bounded option list; this class never submits.
 */
final class PublicAtsQuestionDraft {
    static final int MAX_OPTIONS = 50;
    static final int MAX_OPTION_CHARS = 200;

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

    static boolean supportsSingleChoiceAnswer(String type) {
        return "multi_value_single_select".equals(normalize(type));
    }

    static boolean supportsMultiChoiceAnswer(String type) {
        return "multi_value_multi_select".equals(normalize(type));
    }

    static boolean supportsChoiceAnswer(String type) {
        return supportsSingleChoiceAnswer(type) || supportsMultiChoiceAnswer(type);
    }

    static List<String> cleanOptions(List<String> options) {
        if (options == null || options.isEmpty()) return new ArrayList<>();
        Map<String,String> unique = new LinkedHashMap<>();
        for (String raw : options) {
            if (unique.size() >= MAX_OPTIONS) break;
            if (raw == null) continue;
            String clean = raw.replaceAll("[\\p{Cntrl}]", " ")
                .replaceAll("\\s+", " ").trim();
            if (clean.isEmpty()) continue;
            if (clean.length() > MAX_OPTION_CHARS) {
                int end = MAX_OPTION_CHARS;
                if (Character.isHighSurrogate(clean.charAt(end - 1))) end--;
                clean = clean.substring(0, end);
            }
            String key = clean.toLowerCase(Locale.ROOT);
            if (!unique.containsKey(key)) unique.put(key, clean);
        }
        return new ArrayList<>(unique.values());
    }

    /** Stores selected provider labels as an unambiguous local length-prefixed value. */
    static String encodeSelection(List<String> selected, List<String> options, boolean multiSelect) {
        List<String> accepted = selectAllowedOptions(selected, options, multiSelect);
        StringBuilder encoded = new StringBuilder();
        for (String option : accepted) encoded.append(option.length()).append(':').append(option);
        return encoded.toString();
    }

    /** Decodes a saved local selection and revalidates it against the current option list. */
    static List<String> decodeSelection(String encoded, List<String> options, boolean multiSelect) {
        return selectAllowedOptions(parseEncodedSelection(encoded), options, multiSelect);
    }

    static boolean hasAnswer(String type, String answer, List<String> options) {
        if (supportsSingleChoiceAnswer(type)) return !decodeSelection(answer, options, false).isEmpty();
        if (supportsMultiChoiceAnswer(type)) return !decodeSelection(answer, options, true).isEmpty();
        return !supportsEditableAnswer(type) || (answer != null && !answer.trim().isEmpty());
    }

    /**
     * Required questions with supported local fields must have a user-entered answer.
     * Unknown, hidden, file-upload and unsupported controls are left for the employer site.
     */
    static List<String> missingRequiredAnswers(List<PublicAtsQuestionPreview.Question> questions,
                                               Map<String,String> answers) {
        List<String> missing = new ArrayList<>();
        if (questions == null || questions.isEmpty()) return missing;
        for (int i = 0; i < questions.size(); i++) {
            PublicAtsQuestionPreview.Question question = questions.get(i);
            if (question == null || !question.required || question.fields == null) continue;
            boolean questionMissing = false;
            for (int j = 0; j < question.fields.size(); j++) {
                PublicAtsQuestionPreview.Field field = question.fields.get(j);
                if (field == null || (!supportsEditableAnswer(field.type) && !supportsChoiceAnswer(field.type))) continue;
                // A required choice field without usable public options cannot be answered here;
                // leave it for the employer site instead of trapping the local draft in NEEDS_INFORMATION.
                if (supportsChoiceAnswer(field.type) && cleanOptions(field.options).isEmpty()) continue;
                String answer = answers == null ? "" : answers.get(answerKey(i, j));
                if (!hasAnswer(field.type, answer, field.options)) {
                    questionMissing = true;
                    break;
                }
            }
            if (questionMissing) {
                String label = question.label == null ? "" : question.label.trim();
                if (label.length() > 120) label = label.substring(0, 120);
                missing.add("Employer question: " + (label.isEmpty() ? "Required answer" : label));
            }
        }
        return missing;
    }

    /** Prefills only unambiguous standard contact/profile fields. */
    static String suggestedAnswer(String fieldName, String type, Map<String,String> profile) {
        if (profile == null) return "";
        String normalizedType = normalize(type);
        if (!supportsEditableAnswer(normalizedType)) return "";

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
        } else if ("first_name".equals(key) || "firstname".equals(key) || "given_name".equals(key) || "givenname".equals(key) || "forename".equals(key)) {
            if (!isTextType(normalizedType)) return "";
            return namePart(profile.get("fullName"), true);
        } else if ("last_name".equals(key) || "lastname".equals(key) || "family_name".equals(key) || "familyname".equals(key) || "surname".equals(key)) {
            if (!isTextType(normalizedType)) return "";
            return namePart(profile.get("fullName"), false);
        } else return "";

        String value = profile.get(profileKey);
        if ("email".equals(profileKey)) return cleanEmail(value, 2000);
        return cleanProfileText(value, 2000);
    }

    /**
     * Semantic schema digest for invalidating saved answers when an employer form changes.
     * JSON object-property order and cosmetic whitespace do not matter; question/field order,
     * required flags, field names/types and the allowed option set do.
     */
    static String schemaFingerprint(List<PublicAtsQuestionPreview.Question> questions) {
        StringBuilder canonical = new StringBuilder();
        int questionCount = questions == null ? 0
            : Math.min(questions.size(), PublicAtsQuestionPreview.MAX_QUESTIONS);
        appendSchemaToken(canonical, Integer.toString(questionCount));
        for (int i = 0; i < questionCount; i++) {
            PublicAtsQuestionPreview.Question question = questions.get(i);
            if (question == null) {
                appendSchemaToken(canonical, "null-question");
                continue;
            }
            appendSchemaToken(canonical, schemaText(question.label, 300));
            appendSchemaToken(canonical, question.required ? "required" : "optional");
            int fieldCount = question.fields == null ? 0
                : Math.min(question.fields.size(), PublicAtsQuestionPreview.MAX_FIELDS_PER_QUESTION);
            appendSchemaToken(canonical, Integer.toString(fieldCount));
            for (int j = 0; j < fieldCount; j++) {
                PublicAtsQuestionPreview.Field field = question.fields.get(j);
                if (field == null) {
                    appendSchemaToken(canonical, "null-field");
                    continue;
                }
                appendSchemaToken(canonical, schemaText(field.name, 120));
                appendSchemaToken(canonical, normalize(field.type));
                List<String> options = cleanOptions(field.options);
                List<String> canonicalOptions = new ArrayList<>();
                for (String option : options) {
                    canonicalOptions.add(schemaText(option, MAX_OPTION_CHARS));
                }
                // Provider option order is presentational; the allowed value set is semantic.
                canonicalOptions.sort(String::compareTo);
                appendSchemaToken(canonical, Integer.toString(canonicalOptions.size()));
                for (String option : canonicalOptions) appendSchemaToken(canonical, option);
            }
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                int unsigned = value & 0xff;
                if (unsigned < 16) hex.append('0');
                hex.append(Integer.toHexString(unsigned));
            }
            return hex.toString();
        } catch (Exception unavailable) {
            throw new IllegalStateException("SHA-256 is unavailable", unavailable);
        }
    }

    private static void appendSchemaToken(StringBuilder target, String value) {
        String safe = value == null ? "" : value;
        target.append(safe.length()).append(':').append(safe).append(';');
    }

    private static String schemaText(String value, int maxChars) {
        String clean = value == null ? "" : value
            .replaceAll("[\\p{Cntrl}]", " ")
            .replaceAll("\\s+", " ").trim()
            .toLowerCase(Locale.ROOT);
        if (clean.length() > maxChars) {
            int end = maxChars;
            if (end > 0 && Character.isHighSurrogate(clean.charAt(end - 1))) end--;
            clean = clean.substring(0, end);
        }
        return clean;
    }

    private static List<String> selectAllowedOptions(List<String> selected, List<String> options,
                                                      boolean multiSelect) {
        List<String> allowed = cleanOptions(options);
        if (selected == null || selected.isEmpty() || allowed.isEmpty()) return new ArrayList<>();
        Set<String> requested = new LinkedHashSet<>();
        for (String value : selected) {
            if (value == null) continue;
            String clean = value.replaceAll("[\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
            if (!clean.isEmpty()) requested.add(clean.toLowerCase(Locale.ROOT));
        }
        List<String> result = new ArrayList<>();
        for (String option : allowed) {
            if (requested.contains(option.toLowerCase(Locale.ROOT))) {
                result.add(option);
                if (!multiSelect) break;
            }
        }
        return result;
    }

    private static List<String> parseEncodedSelection(String encoded) {
        List<String> parsed = new ArrayList<>();
        if (encoded == null || encoded.isEmpty() || encoded.length() > MAX_OPTIONS * (MAX_OPTION_CHARS + 4)) {
            return parsed;
        }
        int cursor = 0;
        while (cursor < encoded.length()) {
            int colon = encoded.indexOf(':', cursor);
            if (colon <= cursor || colon - cursor > 3) return new ArrayList<>();
            for (int i = cursor; i < colon; i++) {
                if (!Character.isDigit(encoded.charAt(i))) return new ArrayList<>();
            }
            int length;
            try {
                length = Integer.parseInt(encoded.substring(cursor, colon));
            } catch (NumberFormatException invalid) {
                return new ArrayList<>();
            }
            if (length <= 0 || length > MAX_OPTION_CHARS) return new ArrayList<>();
            int start = colon + 1;
            int end = start + length;
            if (end > encoded.length()) return new ArrayList<>();
            String value = encoded.substring(start, end);
            if (value.trim().isEmpty()) return new ArrayList<>();
            parsed.add(value);
            if (parsed.size() > MAX_OPTIONS) return new ArrayList<>();
            cursor = end;
        }
        return parsed;
    }

    /** Derives first/last-name fields only from the user's saved full name. */
    private static String namePart(String fullName, boolean first) {
        String clean = cleanProfileText(fullName, 2000);
        if (clean.isEmpty()) return "";
        int split = clean.indexOf(' ');
        if (split < 0) return first ? clean : "";
        return first ? clean.substring(0, split) : clean.substring(split + 1).trim();
    }

    /** Normalizes Unicode whitespace/control separators for names and readable contact fields. */
    private static String cleanProfileText(String value, int maxChars) {
        if (value == null || value.isEmpty()) return "";
        StringBuilder clean = new StringBuilder(Math.min(value.length(), maxChars));
        boolean pendingSpace = false;
        for (int offset = 0; offset < value.length();) {
            int cp = value.codePointAt(offset);
            offset += Character.charCount(cp);
            if (Character.isISOControl(cp) || Character.isWhitespace(cp) || Character.isSpaceChar(cp)) {
                pendingSpace = clean.length() > 0;
                continue;
            }
            if (pendingSpace) {
                if (clean.length() >= maxChars) break;
                clean.append(' ');
                pendingSpace = false;
            }
            int count = Character.charCount(cp);
            if (clean.length() + count > maxChars) break;
            clean.appendCodePoint(cp);
        }
        return clean.toString().trim();
    }

    /** Email values must not acquire spaces from CR/LF, NBSP or other formatting separators. */
    private static String cleanEmail(String value, int maxChars) {
        if (value == null || value.isEmpty()) return "";
        StringBuilder clean = new StringBuilder(Math.min(value.length(), maxChars));
        for (int offset = 0; offset < value.length();) {
            int cp = value.codePointAt(offset);
            offset += Character.charCount(cp);
            if (Character.isISOControl(cp) || Character.isWhitespace(cp) || Character.isSpaceChar(cp)) continue;
            if (clean.length() + Character.charCount(cp) > maxChars) break;
            clean.appendCodePoint(cp);
        }
        return clean.toString();
    }

    private static boolean isTextType(String type) {
        return "input_text".equals(type) || "input_textarea".equals(type) || "textarea".equals(type);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_+|_+$", "");
    }
}
