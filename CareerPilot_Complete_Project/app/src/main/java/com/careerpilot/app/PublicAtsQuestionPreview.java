package com.careerpilot.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Formats public ATS form metadata as a preview; it never creates or guesses answers. */
final class PublicAtsQuestionPreview {
    static final int MAX_QUESTIONS = 100;
    static final int MAX_FIELDS_PER_QUESTION = 20;
    static final int MAX_OPTIONS_PER_FIELD = 50;
    private static final int MAX_PREVIEW_QUESTIONS = 12;
    private static final int MAX_PREVIEW_FIELDS = 4;
    private static final int MAX_PREVIEW_OPTIONS = 6;

    private PublicAtsQuestionPreview() { }

    static String format(List<Question> questions) {
        if (questions == null || questions.isEmpty()) return "";
        StringBuilder result = new StringBuilder();
        int shown = 0;
        for (Question question : questions) {
            if (question == null) continue;
            String label = safe(question.label, 300);
            if (label.isEmpty()) continue;
            if (shown >= MAX_PREVIEW_QUESTIONS) break;
            if (result.length() > 0) result.append('\n');
            result.append("• ").append(label);
            if (question.required) result.append(" (Required)");
            appendFieldSummary(result, question.fields);
            shown++;
        }
        int remaining = Math.max(0, questions.size() - shown);
        if (remaining > 0) {
            if (result.length() > 0) result.append('\n');
            result.append("… and ").append(remaining).append(" more employer questions not shown");
        }
        return result.toString();
    }

    private static void appendFieldSummary(StringBuilder result, List<Field> fields) {
        if (fields == null || fields.isEmpty()) return;
        List<String> summaries = new ArrayList<>();
        int fieldCount = 0;
        for (Field field : fields) {
            if (field == null || fieldCount >= MAX_PREVIEW_FIELDS) continue;
            String type = safe(field.type, 80);
            List<String> options = new ArrayList<>();
            if (field.options != null) {
                for (String option : field.options) {
                    String clean = safe(option, 120);
                    if (!clean.isEmpty() && options.size() < MAX_PREVIEW_OPTIONS) options.add(clean);
                }
            }
            StringBuilder summary = new StringBuilder();
            if (!type.isEmpty()) summary.append(type);
            if (!options.isEmpty()) {
                if (summary.length() > 0) summary.append(": ");
                summary.append(String.join(" / ", options));
            }
            if (summary.length() > 0) summaries.add(summary.toString());
            fieldCount++;
        }
        if (!summaries.isEmpty()) result.append(" — ").append(String.join("; ", summaries));
        if (fields.size() > MAX_PREVIEW_FIELDS) result.append("; additional fields omitted");
    }

    private static String safe(String value, int maxChars) {
        if (value == null || value.isEmpty()) return "";
        String clean = value.replaceAll("(?is)<[^>]*>", " ")
            .replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", " ")
            .replaceAll("\\s+", " ").trim();
        if (clean.length() > maxChars) clean = clean.substring(0, maxChars);
        return clean;
    }

    static final class Question {
        final String label;
        final boolean required;
        final List<Field> fields;

        Question(String label, boolean required, List<Field> fields) {
            this.label = label == null ? "" : label;
            this.required = required;
            this.fields = fields == null ? Collections.emptyList() : new ArrayList<>(fields);
        }
    }

    static final class Field {
        final String name;
        final String type;
        final List<String> options;

        Field(String type, List<String> options) {
            this("", type, options);
        }

        Field(String name, String type, List<String> options) {
            this.name = name == null ? "" : name;
            this.type = type == null ? "" : type;
            this.options = options == null ? Collections.emptyList() : new ArrayList<>(options);
        }
    }
}
