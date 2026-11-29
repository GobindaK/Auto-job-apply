package com.careerpilot.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Builds job-board search terms from the user's profile and locally extracted resume text. */
public final class CandidateSearchProfile {
    private static final String[] RESUME_SKILLS = {
        "JavaScript", "TypeScript", "React Native", "Spring Boot", "Socket Programming",
        "Linux Kernel", "Network Security", "Computer Networks", "System Programming",
        "C++", "C", "Python", "Java", "Go", "Rust", "Kotlin", "Swift",
        "Node.js", "React", "Android", "Flutter",
        "TCP/IP", "Networking", "DPDK", "eBPF", "5G Core", "UPF", "SMF",
        "PFCP", "GTP", "DHCP", "QoS", "Ethernet", "Linux",
        "REST API", "PostgreSQL", "MySQL", "MongoDB", "Redis", "Kafka", "SQL",
        "Kubernetes", "Docker", "AWS", "Azure", "GCP", "Terraform", "Jenkins",
        "GitHub Actions", "Git", "Multithreading", "IPC", "ARP", "ICMP",
        "Data Structures", "Algorithms", "Machine Learning", "Deep Learning",
        "Cybersecurity", "HTML", "CSS", "Bash", "CI/CD"
    };

    private CandidateSearchProfile() {}

    public static List<String> extractResumeSkills(String resumeText) {
        String source = resumeText == null ? "" : resumeText;
        List<String> found = new ArrayList<>();
        for (String skill : RESUME_SKILLS) {
            boolean present = "C".equals(skill)
                ? hasStandaloneC(source)
                : containsPhrase(source, skill);
            if (present) found.add(skill);
        }
        return found;
    }

    public static String skillsText(String profileSkills, String resumeText) {
        Map<String, String> unique = new LinkedHashMap<>();
        if (profileSkills != null) {
            for (String item : profileSkills.split("[,;\\n\\r]+")) add(unique, item);
        }
        for (String skill : extractResumeSkills(resumeText)) add(unique, skill);
        return String.join(", ", unique.values());
    }

    public static String inferredRole(String profileSkills, String resumeText) {
        return inferRole(skillsText(profileSkills, resumeText));
    }

    public static String searchQuery(String targetRole, String profileSkills, String resumeText) {
        String skills = skillsText(profileSkills, resumeText);
        String role = targetRole == null ? "" : targetRole.trim();
        if (role.isEmpty()) role = inferRole(skills);

        Map<String, String> terms = new LinkedHashMap<>();
        add(terms, role);
        if (!skills.isEmpty()) {
            for (String skill : skills.split("[,;\\n\\r]+")) {
                if (terms.size() >= 5) break;
                add(terms, skill);
            }
        }
        if (terms.isEmpty()) return "Software Engineer";
        return String.join(" ", terms.values());
    }

    private static String inferRole(String skills) {
        String value = skills == null ? "" : skills.toLowerCase(Locale.ROOT);
        if (containsAny(value, "dpdk", "ebpf", "5g core", "networking", "tcp/ip",
                "socket programming", "computer networks", "network security")) {
            return "Network Software Engineer";
        }
        if (containsAny(value, "android", "kotlin", "flutter", "react native")) {
            return "Android Developer";
        }
        if (containsAny(value, "javascript", "typescript", "react", "node.js")) {
            return "Frontend Developer";
        }
        if (containsAny(value, "java", "spring boot")) return "Java Developer";
        if (containsAny(value, "python")) return "Python Developer";
        if (containsAny(value, "aws", "azure", "gcp", "kubernetes", "docker", "terraform")) {
            return "Cloud Engineer";
        }
        return "Software Engineer";
    }

    private static boolean containsAny(String value, String... candidates) {
        for (String candidate : candidates) {
            if (containsPhrase(value, candidate)) return true;
        }
        return false;
    }

    private static void add(Map<String, String> values, String raw) {
        if (raw == null) return;
        String value = raw.trim().replaceAll("\\s+", " ");
        if (value.isEmpty()) return;
        values.putIfAbsent(value.toLowerCase(Locale.ROOT), value);
    }

    private static boolean hasStandaloneC(String text) {
        return Pattern.compile("(?i)(?<![A-Za-z0-9])C(?!\\s*\\+)(?![A-Za-z0-9])")
            .matcher(text == null ? "" : text).find();
    }

    private static boolean containsPhrase(String text, String phrase) {
        String normalized = (text == null ? "" : text).toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9+#./ -]", " ").replaceAll("\\s+", " ");
        String quoted = Pattern.quote(phrase.toLowerCase(Locale.ROOT)).replace(" ", "\\E\\s+\\Q");
        return Pattern.compile("(?<![a-z0-9])" + quoted + "(?![a-z0-9])")
            .matcher(" " + normalized + " ").find();
    }
}
