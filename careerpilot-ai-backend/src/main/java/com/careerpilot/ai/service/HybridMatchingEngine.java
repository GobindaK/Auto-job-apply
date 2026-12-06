package com.careerpilot.ai.service;

import com.careerpilot.ai.api.MatchRequest;
import com.careerpilot.ai.api.MatchResponse;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.*;

@Service
public class HybridMatchingEngine {
    private static final Map<String, Set<String>> SKILL_GROUPS = Map.ofEntries(
        Map.entry("C", Set.of("c programming", " c ", "embedded c")),
        Map.entry("C++", Set.of("c++", "cpp")),
        Map.entry("Java", Set.of("java", "spring boot")),
        Map.entry("Python", Set.of("python")),
        Map.entry("Linux", Set.of("linux", "unix", "kernel")),
        Map.entry("Networking", Set.of("networking", "tcp/ip", "tcp", "udp", "osi", "ethernet", "routing", "switching")),
        Map.entry("Socket Programming", Set.of("socket programming", "sockets", "unix domain socket")),
        Map.entry("Data Structures", Set.of("data structures", "algorithms", "dsa")),
        Map.entry("Multithreading", Set.of("multithreading", "multi-threading", "concurrency", "threads")),
        Map.entry("SQL", Set.of("sql", "mysql", "postgresql")),
        Map.entry("Cloud", Set.of("aws", "azure", "gcp", "cloud")),
        Map.entry("Docker", Set.of("docker", "containers")),
        Map.entry("Kubernetes", Set.of("kubernetes", "k8s")),
        Map.entry("DPDK", Set.of("dpdk")),
        Map.entry("eBPF", Set.of("ebpf", "e-bpf")),
        Map.entry("5G Core", Set.of("5g core", "5gc", "upf", "smf", "amf", "pfcp", "gtp")),
        Map.entry("DHCP", Set.of("dhcp")),
        Map.entry("QoS", Set.of("qos", "quality of service")),
        Map.entry("REST APIs", Set.of("rest api", "restful", "http api")),
        Map.entry("Git", Set.of("git", "github"))
    );

    private final LocalMiniLmEncoder encoder;

    public HybridMatchingEngine(LocalMiniLmEncoder encoder) { this.encoder = encoder; }

    public MatchResponse match(MatchRequest input) {
        String resume = safe(input.resumeText());
        String job = safe(input.jobDescription());
        String title = safe(input.jobTitle());
        String target = safe(input.targetRole());
        Set<String> required = extractSkills(job + " " + title);
        Set<String> candidate = extractSkills(resume);
        Set<String> selectedProfileSkills = extractSkills(safe(input.targetSkills()));
        candidate.addAll(selectedProfileSkills);
        Set<String> matched = new TreeSet<>(required);
        matched.retainAll(candidate);
        Set<String> missing = new TreeSet<>(required);
        missing.removeAll(candidate);

        double coverage = required.isEmpty() ? 0.50 : (double) matched.size() / required.size();
        double semantic;
        boolean semanticModelAvailable = true;
        try {
            semantic = encoder.similarity(resume, title + ". " + job);
        } catch (RuntimeException modelFailure) {
            semantic = lexicalSimilarity(resume, title + " " + job);
            semanticModelAvailable = false;
        }
        double role = roleRelevance(resume, target, title);
        double experience = experienceFit(safe(input.experience()), job);

        int score = (int) Math.round(100 * (0.50 * coverage + 0.25 * semantic + 0.15 * role + 0.10 * experience));
        score = Math.max(0, Math.min(100, score));

        List<String> reasons = new ArrayList<>();
        reasons.add("Required-skill coverage: " + matched.size() + " of " + required.size() + " detected skills.");
        if (!selectedProfileSkills.isEmpty())
            reasons.add("The selected job target profile contributed " + selectedProfileSkills.size()
                + " user-entered skills alongside the single saved resume.");
        reasons.add(semanticModelAvailable
            ? "Semantic similarity: " + Math.round(semantic * 100) + "% using the local MiniLM model."
            : "Semantic similarity used a local lexical fallback because the MiniLM model was unavailable.");
        reasons.add("Role relevance: " + Math.round(role * 100) + "% based on role and resume terminology.");
        if (required.isEmpty()) reasons.add("The job description did not contain enough recognized skills; score confidence is limited.");
        if (!missing.isEmpty()) reasons.add("Some job requirements were not found in the supplied resume.");
        if (experience < 0.5) reasons.add("The resume may not show the minimum experience requested by the job.");

        List<String> improvements = missing.stream().limit(10)
            .map(skill -> "If you have real experience with " + skill + ", add a specific project or achievement demonstrating it.")
            .toList();
        if (improvements.isEmpty()) improvements = List.of("Add measurable outcomes and project details that demonstrate the skills relevant to this role.");

        String summary = required.isEmpty()
            ? "Not enough recognized job requirements to make a reliable recommendation. Add a fuller job description."
            : score >= 80 ? "Strong match based on the supplied resume and job description."
            : score >= 70 ? "Good potential match. Review the missing requirements before applying."
            : score >= 50 ? "Partial match. Strengthen evidence for the job's key requirements."
            : "Low match based on the evidence currently present in the resume.";
        return new MatchResponse(score, !required.isEmpty() && score >= 70, summary, new ArrayList<>(matched),
            new ArrayList<>(missing), reasons, improvements);
    }

    private Set<String> extractSkills(String text) {
        String normalized = " " + safe(text).toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9+#./ -]", " ").replaceAll("\\s+", " ") + " ";
        Set<String> found = new TreeSet<>();
        for (var entry : SKILL_GROUPS.entrySet()) {
            if ("C".equals(entry.getKey())) {
                boolean explicitC = containsAlias(normalized, "c programming")
                    || containsAlias(normalized, "embedded c")
                    || Pattern.compile("(?<![a-z0-9])c(?!\\s*\\+)(?![a-z0-9])").matcher(normalized).find();
                if (explicitC) found.add("C");
                continue;
            }
            for (String alias : entry.getValue()) {
                if (containsAlias(normalized, alias)) {
                    found.add(entry.getKey());
                    break;
                }
            }
        }
        return found;
    }

    private boolean containsAlias(String text, String alias) {
        String quoted = Pattern.quote(alias.trim().toLowerCase(Locale.ROOT)).replace(" ", "\\E\\s+\\Q");
        return Pattern.compile("(?<![a-z0-9])" + quoted + "(?![a-z0-9])")
            .matcher(text).find();
    }

    private double lexicalSimilarity(String left, String right) {
        Set<String> a = terms(left);
        Set<String> b = terms(right);
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) intersection.size() / union.size();
    }

    private double roleRelevance(String resume, String target, String title) {
        Set<String> targetTerms = terms(target + " " + title);
        if (targetTerms.isEmpty()) return 0.5;
        Set<String> resumeTerms = terms(resume);
        long overlap = targetTerms.stream().filter(resumeTerms::contains).count();
        return Math.min(1.0, (double) overlap / Math.max(1, Math.min(targetTerms.size(), 6)));
    }

    private Set<String> terms(String text) {
        Set<String> result = new HashSet<>(Arrays.asList(text.toLowerCase(Locale.ROOT).split("[^a-z0-9+#]+")));
        result.removeIf(s -> s.length() < 3 || Set.of("the","and","for","with","you","our","are","this","that","job","role").contains(s));
        return result;
    }

    private double experienceFit(String candidateExperience, String jobDescription) {
        Matcher candidate = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*\\+?\\s*(?:years|yrs)").matcher(candidateExperience.toLowerCase(Locale.ROOT));
        Matcher required = Pattern.compile("(?:minimum of |at least |min\\.? )?(\\d+(?:\\.\\d+)?)\\s*\\+?\\s*(?:years|yrs)").matcher(jobDescription.toLowerCase(Locale.ROOT));
        if (!required.find()) return 0.75;
        if (!candidate.find()) return 0.40;
        double have = Double.parseDouble(candidate.group(1));
        double need = Double.parseDouble(required.group(1));
        return need <= 0 ? 0.75 : Math.min(1.0, have / need);
    }

    private String safe(String value) { return value == null ? "" : value; }
}
