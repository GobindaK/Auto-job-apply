package com.careerpilot.app;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Builds an editable application draft only from user-saved profile and job facts. */
public final class ApplicationDraftBuilder {
    private ApplicationDraftBuilder() {}

    public static LinkedHashMap<String,String> build(Map<String,String> profile, Map<String,String> job) {
        LinkedHashMap<String,String> result = new LinkedHashMap<>();
        put(result,"jobTitle",job,"jobTitle");
        put(result,"company",job,"company");
        put(result,"jobLocation",job,"jobLocation");
        put(result,"jobDescriptionFingerprint",job,"jobDescriptionFingerprint");
        put(result,"originalListingUrl",job,"originalListingUrl");
        put(result,"fullName",profile,"fullName");
        put(result,"email",profile,"email");
        put(result,"phone",profile,"phone");
        put(result,"experience",profile,"experience");
        put(result,"preferredLocation",profile,"preferredLocation");
        put(result,"currentCtc",profile,"currentCtc");
        put(result,"expectedCtc",profile,"expectedCtc");
        put(result,"noticePeriod",profile,"noticePeriod");
        put(result,"skills",profile,"skills");
        put(result,"resumeName",profile,"resumeName");
        put(result,"resumeFingerprint",profile,"resumeFingerprint");
        return result;
    }

    private static void put(Map<String,String> target,String key,Map<String,String> source,String sourceKey) {
        String value = source == null ? "" : source.get(sourceKey);
        target.put(key,value == null ? "" : value.trim());
    }

    public static List<String> missingRequiredFields(Map<String,String> fields, boolean hasResume) {
        List<String> missing = new ArrayList<>();
        require(fields,"fullName","Full name",missing);
        require(fields,"email","Email address",missing);
        require(fields,"phone","Mobile number",missing);
        require(fields,"jobTitle","Job title",missing);
        require(fields,"company","Company",missing);
        require(fields,"originalListingUrl","Original listing URL",missing);
        if (!hasResume) missing.add("Resume PDF");
        return missing;
    }

    private static void require(Map<String,String> fields,String key,String label,List<String> missing) {
        String value = fields == null ? "" : fields.get(key);
        if (value == null || value.trim().isEmpty()) missing.add(label);
    }

    public static String coverLetter(Map<String,String> fields, boolean hasResume) {
        String name = value(fields,"fullName");
        String title = value(fields,"jobTitle");
        String company = value(fields,"company");
        String experience = value(fields,"experience");
        String skills = value(fields,"skills");

        StringBuilder letter = new StringBuilder("Dear Hiring Team,\n\n");
        letter.append("I am interested in the ")
            .append(title.isEmpty() ? "open" : title)
            .append(" role");
        if (!company.isEmpty()) letter.append(" at ").append(company);
        letter.append(".\n\n");

        List<String> facts = new ArrayList<>();
        String normalizedExperience = experience.replaceAll("(?i)\\s*(?:years?|yrs?)\\s*$","").trim();
        if (!normalizedExperience.isEmpty()) facts.add("My profile lists " + normalizedExperience + " years of experience");
        if (!skills.isEmpty()) facts.add("my listed skills include " + skills);
        if (!facts.isEmpty()) letter.append(String.join(". ",facts)).append(".\n\n");
        if (hasResume) letter.append("I have a current resume available for your review.\n\n");
        letter.append("I would welcome the opportunity to discuss how my background aligns with the role.")
            .append("\n\nRegards,\n")
            .append(name.isEmpty() ? "[Your name]" : name);
        return letter.toString();
    }

    public static String fingerprint(String jobKey, Map<String,String> fields, String coverLetter) {
        try {
            StringBuilder canonical = new StringBuilder();
            append(canonical,"job",jobKey == null ? "" : jobKey);
            Map<String,String> sorted = new TreeMap<>();
            if (fields != null) sorted.putAll(fields);
            for (Map.Entry<String,String> entry : sorted.entrySet())
                append(canonical,entry.getKey(),entry.getValue());
            append(canonical,"coverLetter",coverLetter == null ? "" : coverLetter);
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) hex.append(String.format("%02x",value & 0xff));
            return hex.toString();
        } catch (Exception error) {
            throw new IllegalStateException("Unable to fingerprint application draft",error);
        }
    }

    private static void append(StringBuilder target,String key,String value) {
        String safe = value == null ? "" : value;
        target.append(key.length()).append(':').append(key)
            .append(safe.length()).append(':').append(safe).append('\n');
    }

    public static boolean mayAutoSubmit(boolean optedIn, int minimumScore, int score,
                                        boolean recommended, boolean officialIntegrationAvailable,
                                        String authorizedFingerprint, String currentFingerprint) {
        return optedIn
            && officialIntegrationAvailable
            && recommended
            && score >= minimumScore
            && currentFingerprint != null
            && !currentFingerprint.isEmpty()
            && currentFingerprint.equals(authorizedFingerprint);
    }

    private static String value(Map<String,String> fields,String key) {
        if (fields == null) return "";
        String value = fields.get(key);
        return value == null ? "" : value.trim();
    }
}
