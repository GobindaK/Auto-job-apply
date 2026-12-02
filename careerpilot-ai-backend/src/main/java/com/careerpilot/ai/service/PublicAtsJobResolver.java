package com.careerpilot.ai.service;

import com.careerpilot.ai.api.JobResolveResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.util.HtmlUtils;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Retrieves only published job details from documented public Greenhouse, Lever, Ashby,
 * and SmartRecruiters Posting APIs. It never fetches the user-supplied page itself.
 */
@Service
public class PublicAtsJobResolver {
    static final int MAX_RESPONSE_BYTES = 1_048_576;
    static final int MAX_ASHBY_RESPONSE_BYTES = 8 * 1_048_576;
    static final int MAX_DESCRIPTION_CHARS = 50_000;
    static final int MAX_QUESTIONS = 100;
    static final int MAX_FIELDS_PER_QUESTION = 20;
    static final int MAX_OPTIONS_PER_FIELD = 50;
    static final int MAX_QUESTION_LABEL_CHARS = 300;
    static final int MAX_FIELD_TEXT_CHARS = 120;
    static final int MAX_OPTION_LABEL_CHARS = 200;
    static final int MAX_QUESTION_METADATA_CHARS = 40_000;
    private static final Pattern GREENHOUSE_TOKEN = Pattern.compile("[A-Za-z0-9_-]{1,80}");
    private static final Pattern GREENHOUSE_ID = Pattern.compile("[0-9]{1,20}");
    private static final Pattern LEVER_SITE = Pattern.compile("[A-Za-z0-9_-]{1,80}");
    private static final Pattern LEVER_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
    private static final Pattern ASHBY_BOARD = Pattern.compile("[A-Za-z0-9_-]{1,80}");
    private static final Pattern ASHBY_POSTING_ID = Pattern.compile(
        "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private static final Pattern SMARTRECRUITERS_COMPANY = Pattern.compile("[A-Za-z0-9_-]{1,80}");
    private static final Pattern SMARTRECRUITERS_POSTING = Pattern.compile(
        "(?i)((?:[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}|[0-9]{1,20}))(?:-[A-Za-z0-9][A-Za-z0-9-]{0,120})?");

    private final ObjectMapper mapper;
    private final HttpClient client;

    @Autowired
    public PublicAtsJobResolver(ObjectMapper mapper) {
        this(mapper, HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build());
    }

    PublicAtsJobResolver(ObjectMapper mapper, HttpClient client) {
        this.mapper = mapper;
        this.client = client;
    }

    public JobResolveResponse resolve(String value) {
        Target target = targetFor(value);
        if (target == null) {
            return response("unsupported", "", "", "", "", "", value, "", "",
                "Only direct published Greenhouse, Lever, Ashby, and SmartRecruiters job URLs can be resolved through supported public APIs.", List.of());
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(target.apiUri())
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .header("User-Agent", "CareerPilot/2.2.0")
                .GET()
                .build();
            HttpResponse<InputStream> result = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            int status = result.statusCode();
            if (status != 200) {
                closeQuietly(result.body());
                if (status == 404) return unavailable(target, "not_found", "This public ATS posting is no longer available.");
                if (status == 429) return unavailable(target, "rate_limited", "The public ATS API rate limit was reached. Retry later.");
                return unavailable(target, "unavailable", "The public ATS API is temporarily unavailable.");
            }

            int responseLimit = target.provider() == Provider.ASHBY
                ? MAX_ASHBY_RESPONSE_BYTES : MAX_RESPONSE_BYTES;
            byte[] bytes;
            try (InputStream body = result.body()) {
                if (body == null) return unavailable(target, "unavailable", "The public ATS API returned an empty response.");
                bytes = body.readNBytes(responseLimit + 1);
            }
            if (bytes.length > responseLimit) {
                return unavailable(target, "unavailable", "The public ATS response exceeded CareerPilot's size limit.");
            }

            JsonNode root = mapper.readTree(bytes);
            if (root == null || !root.isObject()) {
                return unavailable(target, "unavailable", "The public ATS API returned an invalid response.");
            }
            if (target.provider() == Provider.GREENHOUSE) return mapGreenhouse(target, root);
            if (target.provider() == Provider.LEVER) return mapLever(target, root);
            if (target.provider() == Provider.ASHBY) return mapAshby(target, root);
            return mapSmartRecruiters(target, root);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return unavailable(target, "unavailable", "The public ATS lookup was interrupted. Retry later.");
        } catch (Exception ignored) {
            return unavailable(target, "unavailable", "Could not retrieve public ATS job details. The original URL is preserved.");
        }
    }

    private static String[] pathSegments(String rawPath) {
        if (rawPath == null || rawPath.isEmpty() || rawPath.indexOf('%') >= 0
            || rawPath.indexOf('\\') >= 0) return null;
        String path = rawPath;
        if (path.endsWith("/") && !path.endsWith("//")) {
            path = path.substring(0, path.length() - 1);
        }
        String[] segments = path.split("/", -1);
        if (segments.length < 2 || !segments[0].isEmpty()) return null;
        for (int i = 1; i < segments.length; i++) {
            if (segments[i].isEmpty()) return null;
        }
        return segments;
    }

    static Target targetFor(String value) {
        if (value == null || value.isBlank() || value.length() > 2048) return null;
        try {
            URI uri = new URI(value.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getFragment() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)) return null;

            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String rawPath = uri.getRawPath();
            if (rawPath == null || rawPath.isEmpty() || rawPath.indexOf('%') >= 0 || rawPath.indexOf('\\') >= 0) return null;
            String[] segments = pathSegments(rawPath);
            if (segments == null) return null;

            if ("boards.greenhouse.io".equals(host)) {
                if (segments.length != 4 || !GREENHOUSE_TOKEN.matcher(segments[1]).matches()
                    || !"jobs".equals(segments[2]) || !GREENHOUSE_ID.matcher(segments[3]).matches()) return null;
                String token = segments[1];
                String id = segments[3];
                URI api = URI.create("https://boards-api.greenhouse.io/v1/boards/" + token + "/jobs/" + id + "?questions=true");
                return new Target(Provider.GREENHOUSE, token, id, uri.toASCIIString(), api);
            }

            if ("jobs.lever.co".equals(host) || "jobs.eu.lever.co".equals(host)) {
                if ((segments.length != 3 && segments.length != 4)
                    || !LEVER_SITE.matcher(segments[1]).matches()
                    || !LEVER_ID.matcher(segments[2]).matches()
                    || (segments.length == 4 && !"apply".equals(segments[3]))) return null;
                String site = segments[1];
                String id = segments[2];
                String apiHost = "jobs.eu.lever.co".equals(host) ? "api.eu.lever.co" : "api.lever.co";
                URI api = URI.create("https://" + apiHost + "/v0/postings/" + site + "/" + id + "?mode=json");
                return new Target(Provider.LEVER, site, id, uri.toASCIIString(), api);
            }

            if ("jobs.ashbyhq.com".equals(host)) {
                if ((segments.length != 3 && segments.length != 4)
                    || !ASHBY_BOARD.matcher(segments[1]).matches()
                    || !ASHBY_POSTING_ID.matcher(segments[2]).matches()
                    || (segments.length == 4
                        && !("apply".equals(segments[3]) || "application".equals(segments[3])))) return null;
                String board = segments[1];
                String id = segments[2];
                URI api = URI.create("https://api.ashbyhq.com/posting-api/job-board/" + board);
                return new Target(Provider.ASHBY, board, id, uri.toASCIIString(), api);
            }

            if ("jobs.smartrecruiters.com".equals(host) || "careers.smartrecruiters.com".equals(host)) {
                if (segments.length != 3 || !SMARTRECRUITERS_COMPANY.matcher(segments[1]).matches()) return null;
                java.util.regex.Matcher posting = SMARTRECRUITERS_POSTING.matcher(segments[2]);
                if (!posting.matches()) return null;
                String company = segments[1];
                String id = posting.group(1);
                URI api = URI.create("https://api.smartrecruiters.com/v1/companies/" + company
                    + "/postings/" + id);
                return new Target(Provider.SMARTRECRUITERS, company, id, uri.toASCIIString(), api);
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private JobResolveResponse mapGreenhouse(Target target, JsonNode root) {
        if (!target.jobId().equals(text(root, "id"))) {
            return unavailable(target, "unavailable", "The Greenhouse response did not match the requested posting.");
        }
        String title = boundedHtml(text(root, "title"), 300);
        String company = boundedHtml(text(root, "company_name"), 200);
        String location = boundedHtml(text(root.path("location"), "name"), 300);
        String description = cleanHtml(text(root, "content"));
        String hosted = matchingProviderUrl(text(root, "absolute_url"), target) ? text(root, "absolute_url") : target.originalUrl();
        List<JobResolveResponse.JobQuestion> questions = greenhouseQuestions(root);
        String status = description.length() >= 80 ? "complete" : "partial";
        String message = "Retrieved public job details from the Greenhouse Job Board API. Review employer-specific questions on the official application page.";
        if ("partial".equals(status)) message = "Greenhouse returned only partial public details. Add or review the full description before AI matching.";
        return response(status, "GREENHOUSE", title, company, location, description,
            target.originalUrl(), hosted, "", message, questions);
    }

    private JobResolveResponse mapLever(Target target, JsonNode root) {
        if (!target.jobId().equals(text(root, "id"))) {
            return unavailable(target, "unavailable", "The Lever response did not match the requested posting.");
        }
        String title = boundedHtml(text(root, "text"), 300);
        JsonNode categories = root.path("categories");
        String location = boundedHtml(text(categories, "location"), 300);
        String description = text(root, "descriptionPlain");
        if (description.isBlank()) description = cleanHtml(text(root, "description"));
        String hostedValue = text(root, "hostedUrl");
        String applyValue = text(root, "applyUrl");
        String hosted = matchingProviderUrl(hostedValue, target) ? hostedValue : target.originalUrl();
        String applyCandidate = matchingProviderUrl(applyValue, target) ? applyValue : "";
        String status = description.length() >= 80 ? "complete" : "partial";
        String message = "Retrieved published job details from the Lever Postings API. Lever's public API does not expose custom screening questions; review the employer form before submission.";
        if ("partial".equals(status)) message = "Lever returned only partial public details. Add or review the full description before AI matching.";
        return response(status, "LEVER", title, "", location, cleanText(description),
            target.originalUrl(), hosted, applyCandidate, message, List.of());
    }

    private JobResolveResponse mapAshby(Target target, JsonNode root) {
        JsonNode jobs = root.path("jobs");
        if (!jobs.isArray()) {
            return unavailable(target, "unavailable", "The Ashby public job board returned an invalid posting list.");
        }
        JsonNode matched = null;
        int matches = 0;
        for (JsonNode job : jobs) {
            if (matchingProviderUrl(text(job, "jobUrl"), target)
                || matchingProviderUrl(text(job, "applyUrl"), target)) {
                matched = job;
                matches++;
            }
        }
        if (matches == 0) {
            return unavailable(target, "not_found", "The requested posting was not present in the published Ashby job board response.");
        }
        if (matches != 1) {
            return unavailable(target, "unavailable", "More than one Ashby posting matched this URL. Review the original listing.");
        }

        String title = boundedHtml(text(matched, "title"), 300);
        String location = boundedHtml(text(matched, "location"), 300);
        String description = text(matched, "descriptionPlain");
        if (description.isBlank()) description = cleanHtml(text(matched, "descriptionHtml"));
        description = cleanText(description);
        String hostedValue = text(matched, "jobUrl");
        String applyValue = text(matched, "applyUrl");
        String hosted = matchingProviderUrl(hostedValue, target) ? hostedValue : target.originalUrl();
        String applyCandidate = matchingProviderUrl(applyValue, target) ? applyValue : "";
        String status = description.length() >= 80 ? "complete" : "partial";
        String message = "Retrieved public job details from Ashby's Job Postings API. The public feed does not expose application-question schemas; review the employer application page.";
        if ("partial".equals(status)) {
            message = "Ashby returned only partial public details. Add or review the full description before AI matching.";
        }
        return response(status, "ASHBY", title, "", location, description,
            target.originalUrl(), hosted, applyCandidate, message, List.of());
    }

    private JobResolveResponse mapSmartRecruiters(Target target, JsonNode root) {
        String responseId = text(root, "id");
        String responseUuid = text(root, "uuid");
        if (!target.jobId().equals(responseId) && !target.jobId().equalsIgnoreCase(responseUuid)) {
            return unavailable(target, "unavailable", "The SmartRecruiters response did not match the requested posting.");
        }
        String companyIdentifier = text(root.path("company"), "identifier");
        if (!target.boardOrSite().equalsIgnoreCase(companyIdentifier)) {
            return unavailable(target, "unavailable", "The SmartRecruiters response did not match the requested company.");
        }
        JsonNode active = root.path("active");
        if (!root.hasNonNull("active") || !active.isBoolean()) {
            return unavailable(target, "unavailable",
                "The SmartRecruiters response did not include a verifiable posting status.");
        }
        if (!active.asBoolean()) {
            return unavailable(target, "not_found", "This SmartRecruiters posting is no longer active.");
        }

        String title = boundedHtml(text(root, "name"), 300);
        String company = boundedHtml(text(root.path("company"), "name"), 200);
        JsonNode place = root.path("location");
        List<String> locationParts = new ArrayList<>();
        for (String key : List.of("city", "region", "country")) {
            String value = boundedHtml(text(place, key), 100);
            if (!value.isBlank()) locationParts.add(value);
        }
        if (place.path("remote").asBoolean(false)) locationParts.add("Remote");
        String location = String.join(", ", locationParts);

        JsonNode sections = root.path("jobAd").path("sections");
        StringBuilder descriptionBuilder = new StringBuilder();
        appendSmartRecruitersSection(descriptionBuilder, sections.path("jobDescription"), "Job description");
        appendSmartRecruitersSection(descriptionBuilder, sections.path("qualifications"), "Qualifications");
        appendSmartRecruitersSection(descriptionBuilder, sections.path("additionalInformation"), "Additional information");
        String description = cleanText(descriptionBuilder.toString());

        String postingValue = text(root, "postingUrl");
        String applyValue = text(root, "applyUrl");
        String hosted = matchingSmartRecruitersUrl(postingValue, target, responseId, responseUuid)
            ? postingValue : target.originalUrl();
        String applyCandidate = matchingSmartRecruitersUrl(applyValue, target, responseId, responseUuid)
            ? applyValue : "";
        String status = description.length() >= 80 ? "complete" : "partial";
        String message = "Retrieved published job details from the SmartRecruiters Posting API. Its public feed does not expose application screening questions; review the employer form yourself.";
        if ("partial".equals(status)) {
            message = "SmartRecruiters returned only partial public details. Add or review the full description before AI matching.";
        }
        return response(status, "SMARTRECRUITERS", title, company, location, description,
            target.originalUrl(), hosted, applyCandidate, message, List.of());
    }

    private boolean matchingSmartRecruitersUrl(String candidate, Target target,
                                                String responseId, String responseUuid) {
        Target parsed = targetFor(candidate);
        if (parsed == null || parsed.provider() != Provider.SMARTRECRUITERS
            || !parsed.boardOrSite().equalsIgnoreCase(target.boardOrSite())) return false;
        return parsed.jobId().equals(responseId)
            || (!responseUuid.isBlank() && parsed.jobId().equalsIgnoreCase(responseUuid));
    }

    private void appendSmartRecruitersSection(StringBuilder target, JsonNode section, String fallbackTitle) {
        String content = cleanHtml(text(section, "text"));
        if (content.isBlank()) return;
        String heading = boundedHtml(text(section, "title"), 120);
        if (heading.isBlank()) heading = fallbackTitle;
        if (target.length() > 0) target.append("\n\n");
        target.append(heading).append('\n').append(content);
    }

    private List<JobResolveResponse.JobQuestion> greenhouseQuestions(JsonNode root) {
        List<JobResolveResponse.JobQuestion> result = new ArrayList<>();
        int[] remainingChars = {MAX_QUESTION_METADATA_CHARS};
        addGreenhouseQuestions(result, root.path("questions"), remainingChars);
        addGreenhouseQuestions(result, root.path("location_questions"), remainingChars);
        return result;
    }

    private void addGreenhouseQuestions(List<JobResolveResponse.JobQuestion> result, JsonNode nodes,
                                        int[] remainingChars) {
        if (!nodes.isArray() || result.size() >= MAX_QUESTIONS || remainingChars[0] <= 0) return;
        for (JsonNode question : nodes) {
            if (result.size() >= MAX_QUESTIONS || remainingChars[0] <= 0) break;
            String label = boundedHtml(text(question, "label"),
                Math.min(MAX_QUESTION_LABEL_CHARS, remainingChars[0]));
            if (label.isBlank()) continue;
            int usedChars = label.length();
            List<JobResolveResponse.JobQuestionField> fields = new ArrayList<>();
            JsonNode fieldNodes = question.path("fields");
            if (fieldNodes.isArray()) {
                for (JsonNode field : fieldNodes) {
                    if (fields.size() >= MAX_FIELDS_PER_QUESTION || usedChars >= remainingChars[0]) break;
                    String name = boundedText(text(field, "name"),
                        Math.min(MAX_FIELD_TEXT_CHARS, remainingChars[0] - usedChars));
                    usedChars += name.length();
                    String type = boundedText(text(field, "type"),
                        Math.min(MAX_FIELD_TEXT_CHARS, remainingChars[0] - usedChars));
                    usedChars += type.length();
                    List<String> options = new ArrayList<>();
                    JsonNode values = field.path("values");
                    if (values.isArray()) {
                        for (JsonNode option : values) {
                            if (options.size() >= MAX_OPTIONS_PER_FIELD || usedChars >= remainingChars[0]) break;
                            String optionLabel = boundedHtml(text(option, "label"),
                                Math.min(MAX_OPTION_LABEL_CHARS, remainingChars[0] - usedChars));
                            if (!optionLabel.isBlank()) {
                                options.add(optionLabel);
                                usedChars += optionLabel.length();
                            }
                        }
                    }
                    if (!name.isBlank() || !type.isBlank()) {
                        fields.add(new JobResolveResponse.JobQuestionField(name, type, options));
                    }
                }
            }
            result.add(new JobResolveResponse.JobQuestion(label,
                question.path("required").asBoolean(false), fields));
            remainingChars[0] -= usedChars;
        }
    }

    private boolean matchingProviderUrl(String candidate, Target target) {
        Target parsed = targetFor(candidate);
        return parsed != null
            && parsed.provider() == target.provider()
            && parsed.boardOrSite().equals(target.boardOrSite())
            && parsed.jobId().equals(target.jobId());
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() ? "" : value.asText("").trim();
    }

    static String cleanHtml(String html) {
        if (html == null || html.isBlank()) return "";
        String decoded = HtmlUtils.htmlUnescape(HtmlUtils.htmlUnescape(html));
        String safe = decoded.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", " ");
        safe = safe.replaceAll("(?i)<br\\s*/?>", "\n")
            .replaceAll("(?i)</(p|li|div|h[1-6])\\s*>", "\n")
            .replaceAll("(?s)<[^>]*>", " ");
        return cleanText(HtmlUtils.htmlUnescape(safe));
    }

    private static String boundedHtml(String value, int maxChars) {
        return limit(cleanHtml(value), maxChars);
    }

    private static String boundedText(String value, int maxChars) {
        return limit(cleanText(value), maxChars);
    }

    private static String limit(String value, int maxChars) {
        if (value == null || value.length() <= maxChars) return value == null ? "" : value;
        int end = maxChars;
        if (end > 0 && Character.isHighSurrogate(value.charAt(end - 1))) end--;
        return value.substring(0, end);
    }

    static String cleanText(String value) {
        if (value == null) return "";
        String cleaned = value.replace('\u00a0', ' ')
            .replaceAll("[\\t\\x0B\\f\\r ]+", " ")
            .replaceAll(" *\\n *", "\n")
            .trim();
        if (cleaned.length() > MAX_DESCRIPTION_CHARS) {
            int end = MAX_DESCRIPTION_CHARS;
            if (Character.isHighSurrogate(cleaned.charAt(end - 1))) end--;
            cleaned = cleaned.substring(0, end);
        }
        return cleaned;
    }

    private JobResolveResponse unavailable(Target target, String status, String message) {
        return response(status, target.provider().name(), "", "", "", "", target.originalUrl(),
            target.originalUrl(), "", message, List.of());
    }

    private JobResolveResponse response(String status, String provider, String title, String company,
                                        String location, String description, String originalUrl,
                                        String hostedUrl, String applyUrlCandidate, String message,
                                        List<JobResolveResponse.JobQuestion> questions) {
        return new JobResolveResponse(status, provider, title, company, location, description,
            originalUrl == null ? "" : originalUrl, hostedUrl == null ? "" : hostedUrl,
            applyUrlCandidate == null ? "" : applyUrlCandidate, message, questions);
    }

    private static void closeQuietly(InputStream stream) {
        if (stream == null) return;
        try { stream.close(); } catch (Exception ignored) { }
    }

    enum Provider { GREENHOUSE, LEVER, ASHBY, SMARTRECRUITERS }
    record Target(Provider provider, String boardOrSite, String jobId, String originalUrl, URI apiUri) { }
}
