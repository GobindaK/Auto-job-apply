package com.careerpilot.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Creates a conservative, local-only evidence index for a job-specific resume copy.
 *
 * The planner never rewrites candidate statements. Every excerpt is copied from
 * the extracted source resume text, and every listed term must occur in both the
 * job description and the resume text. A keyword overlap is not a proficiency claim.
 */
public final class TailoredResumePlanner {
    private static final int MIN_JOB_DESCRIPTION_LENGTH = 80;
    private static final int MAX_EXCERPTS = 6;
    private static final int MAX_EXCERPT_LENGTH = 360;
    private static final int MAX_TOTAL_EXCERPT_LENGTH = 1800;

    private TailoredResumePlanner() { }

    public static Plan create(String jobTitle, String company, String jobDescription, String resumeText) {
        String description = normalize(jobDescription);
        String resume = normalize(resumeText);
        if (description.length() < MIN_JOB_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException("Add the full job responsibilities and requirements first.");
        }
        if (resume.length() < 20) {
            throw new IllegalArgumentException("Import a text-based resume before creating a job-focused copy.");
        }

        List<String> jobTerms = CandidateSearchProfile.extractResumeSkills(description);
        Set<String> resumeTerms = new LinkedHashSet<>(CandidateSearchProfile.extractResumeSkills(resume));
        List<String> overlap = new ArrayList<>();
        for (String term : jobTerms) {
            if (resumeTerms.contains(term)) overlap.add(term);
        }

        List<RankedExcerpt> candidates = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        String[] lines = resume.split("\\r?\\n");
        for (int index = 0; index < lines.length; index++) {
            String sourceLine = lines[index].trim();
            if (sourceLine.length() < 8 || sourceLine.length() > MAX_EXCERPT_LENGTH
                || isContactLike(sourceLine)) continue;

            List<String> lineTerms = CandidateSearchProfile.extractResumeSkills(sourceLine);
            int score = 0;
            for (String term : overlap) if (lineTerms.contains(term)) score++;
            if (score == 0) continue;

            String identity = sourceLine.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            if (seen.add(identity)) candidates.add(new RankedExcerpt(sourceLine, score, index));
        }

        // Put the most relevant source lines first while retaining source order for ties.
        candidates.sort(Comparator.comparingInt((RankedExcerpt item) -> item.score).reversed()
            .thenComparingInt(item -> item.sourceIndex));

        List<String> excerpts = new ArrayList<>();
        int total = 0;
        for (RankedExcerpt candidate : candidates) {
            if (excerpts.size() >= MAX_EXCERPTS) break;
            if (total + candidate.text.length() > MAX_TOTAL_EXCERPT_LENGTH) continue;
            excerpts.add(candidate.text);
            total += candidate.text.length();
        }

        return new Plan(
            safeLabel(jobTitle),
            safeLabel(company),
            overlap,
            excerpts
        );
    }

    private static String normalize(String value) {
        return value == null ? "" : value.replace("\\r\\n", "\\n").replace('\\r', '\\n').trim();
    }

    private static String safeLabel(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private static boolean isContactLike(String line) {
        String lower = line.toLowerCase(Locale.ROOT);
        return lower.contains("@") || lower.contains("phone:")
            || lower.contains("mobile:") || lower.contains("email:")
            || lower.contains("linkedin.com/in/")
            || line.matches(".*(?:\\+?\\d[\\d ()-]{8,}\\d).*");
    }

    private static final class RankedExcerpt {
        final String text;
        final int score;
        final int sourceIndex;

        RankedExcerpt(String text, int score, int sourceIndex) {
            this.text = text;
            this.score = score;
            this.sourceIndex = sourceIndex;
        }
    }

    public static final class Plan {
        public final String jobTitle;
        public final String company;
        public final List<String> sharedTerms;
        public final List<String> sourceExcerpts;

        private Plan(String jobTitle, String company, List<String> sharedTerms, List<String> sourceExcerpts) {
            this.jobTitle = jobTitle;
            this.company = company;
            this.sharedTerms = Collections.unmodifiableList(new ArrayList<>(sharedTerms));
            this.sourceExcerpts = Collections.unmodifiableList(new ArrayList<>(sourceExcerpts));
        }
    }
}
