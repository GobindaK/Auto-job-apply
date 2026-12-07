package com.careerpilot.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.text.Normalizer;

/** Candidate-target profile suggestions; the single master resume is never copied or mutated. */
final class TargetProfilePolicy {
    private TargetProfilePolicy() {}
    static final int MIN_CLEAR_SCORE = 60;
    static final int MIN_CLEAR_MARGIN = 15;

    static final class Profile {
        final String id, name, role, skills;
        Profile(String id, String name, String role, String skills) {
            this.id = clean(id).isEmpty() ? UUID.randomUUID().toString() : clean(id);
            this.name = clean(name);
            this.role = clean(role);
            this.skills = clean(skills);
        }
    }
    /** Contextual TalkBack label for repeated Edit buttons in the target-profile list. */
    static String editActionLabel(String profileName) {
        String name = profileName == null ? "" : profileName.replaceAll("\\s+", " ").trim();
        if (name.isEmpty()) return "Edit target profile";
        if (name.length() > 80) name = name.substring(0, 80).trim();
        return "Edit target profile: " + name;
    }

    static final class Decision {
        final Profile suggested;
        final boolean requiresChoice;
        final int score, margin;
        Decision(Profile suggested, boolean requiresChoice, int score, int margin) {
            this.suggested = suggested; this.requiresChoice = requiresChoice;
            this.score = score; this.margin = margin;
        }
    }
    static Decision decide(List<Profile> profiles, String title, String description, String selectedId) {
        if (profiles == null || profiles.isEmpty()) return new Decision(null, true, 0, 0);
        if (selectedId != null) for (Profile p : profiles)
            if (p != null && selectedId.equals(p.id)) return new Decision(p, false, 100, 100);
        List<Profile> valid = new ArrayList<>();
        for (Profile p : profiles) if (p != null) valid.add(p);
        if (valid.size() == 1) {
            Profile only = valid.get(0);
            int onlyScore = score(only, title, description);
            // A sole profile is not automatically a match when the job text provides no
            // evidence for it. Keep the candidate visible, but require confirmation.
            return new Decision(only, onlyScore < MIN_CLEAR_SCORE, onlyScore, 100);
        }
        Profile first = null, second = null; int top = -1, next = -1;
        for (Profile p : valid) {
            int value = score(p, title, description);
            if (value > top) { second = first; next = top; first = p; top = value; }
            else if (value > next) { second = p; next = value; }
        }
        int margin = top - Math.max(0, next);
        boolean clear = first != null && top >= MIN_CLEAR_SCORE && margin >= MIN_CLEAR_MARGIN;
        return new Decision(first, !clear, Math.max(0, top), margin);
    }
    static int score(Profile profile, String title, String description) {
        Set<String> job = tokens((safe(title) + " " + safe(description)).toLowerCase(Locale.ROOT));
        Set<String> role = tokens(profile.role.toLowerCase(Locale.ROOT));
        Set<String> skills = tokens(profile.skills.toLowerCase(Locale.ROOT));
        int roleScore = overlap(role, job);
        int skillScore = overlap(skills, job);
        if (role.isEmpty() && skills.isEmpty()) return 0;
        if (role.isEmpty()) return skillScore;
        if (skills.isEmpty()) return roleScore;
        return Math.min(100, (int)Math.round(roleScore * 0.45 + skillScore * 0.55));
    }
    private static int overlap(Set<String> expected, Set<String> actual) {
        if (expected.isEmpty()) return 0;
        int found = 0; for (String token : expected) if (actual.contains(token)) found++;
        return (int)Math.round(100.0 * found / expected.size());
    }
    /**
     * Tokenize Unicode role/skill text without dropping meaningful one-letter
     * language names such as C and R. The previous ASCII-only expression also
     * made profiles written in Bengali and other scripts score as empty.
     */
    private static Set<String> tokens(String value) {
        Set<String> result = new LinkedHashSet<>();
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        StringBuilder token = new StringBuilder();
        for (int offset = 0; offset < normalized.length();) {
            int codePoint = normalized.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (Character.isLetterOrDigit(codePoint)
                    || (isCombiningMark(codePoint) && token.length() > 0)
                    || codePoint == '+' || codePoint == '#') {
                token.appendCodePoint(codePoint);
            } else {
                addToken(result, token);
            }
        }
        addToken(result, token);
        return result;
    }

    private static boolean isCombiningMark(int codePoint) {
        int type = Character.getType(codePoint);
        return type == Character.NON_SPACING_MARK
            || type == Character.COMBINING_SPACING_MARK
            || type == Character.ENCLOSING_MARK;
    }

    private static void addToken(Set<String> result, StringBuilder token) {
        if (token.length() == 0) return;
        String value = token.toString();
        int count = value.codePointCount(0, value.length());
        Character.UnicodeScript script = Character.UnicodeScript.of(value.codePointAt(0));
        // Keep C/R and non-Latin single-code-point words; discard ordinary Latin noise.
        if (count > 1 || "c".equals(value) || "r".equals(value)
                || (script != Character.UnicodeScript.LATIN
                    && script != Character.UnicodeScript.COMMON
                    && script != Character.UnicodeScript.INHERITED)) result.add(value);
        token.setLength(0);
    }
    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static String safe(String value) { return value == null ? "" : value; }
}
