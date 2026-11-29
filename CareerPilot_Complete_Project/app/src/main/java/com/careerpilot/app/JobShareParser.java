package com.careerpilot.app;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses only text explicitly shared by the user from a supported job board.
 * It never fetches listing pages or follows redirects.
 */
final class JobShareParser {
    private static final Pattern URL_PATTERN =
        Pattern.compile("https?://[^\\s<>\\\"']+", Pattern.CASE_INSENSITIVE);

    private JobShareParser() { }

    static ParsedJob parse(String sharedText, String subject) {
        if (sharedText == null || sharedText.trim().isEmpty()) return null;
        String originalUrl = "";
        String source = "";
        Matcher matcher = URL_PATTERN.matcher(sharedText);
        while (matcher.find()) {
            String candidate = matcher.group().replaceAll("[),.?!]+$", "");
            try {
                URI uri = new URI(candidate);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null) continue;
                String host = uri.getHost();
                String path = uri.getPath();
                if (host == null || path == null) continue;
                host = host.toLowerCase(Locale.ROOT);
                path = path.toLowerCase(Locale.ROOT);
                if (isDomain(host, "linkedin.com") &&
                    (path.startsWith("/jobs/view/") || path.equals("/jobs/view"))) {
                    originalUrl = candidate;
                    source = "LinkedIn";
                    break;
                }
                if (isDomain(host, "naukri.com") &&
                    (path.startsWith("/job-listings-") || path.contains("/job/") || path.contains("/job-details/"))) {
                    originalUrl = candidate;
                    source = "Naukri";
                    break;
                }
            } catch (Exception ignored) { }
        }
        if (originalUrl.isEmpty()) return null;

        String title = cleanTitle(subject);
        if (title.isEmpty()) title = firstUsefulLine(sharedText);
        String description = descriptionFrom(sharedText, title);
        return new ParsedJob(title.isEmpty() ? "Job opening" : title, source, originalUrl, description);
    }

    private static boolean isDomain(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }

    private static String cleanTitle(String value) {
        if (value == null) return "";
        String title = URL_PATTERN.matcher(value).replaceAll(" ").trim();
        title = title.replaceAll("(?i)\\s*[-|·]\\s*(linkedin|naukri)(\\.com)?\\s*$", "").trim();
        String lower = title.toLowerCase(Locale.ROOT);
        if (lower.isEmpty() || lower.equals("share") || lower.equals("linkedin") || lower.equals("naukri")
            || lower.contains("job alert") || lower.contains("jobs for you")
            || lower.contains("job recommendations")) return "";
        return title;
    }

    private static String firstUsefulLine(String text) {
        for (String line : text.split("\\r?\\n")) {
            String candidate = cleanLine(line);
            if (!candidate.isEmpty()) return candidate;
        }
        return "";
    }

    private static String descriptionFrom(String text, String title) {
        String withoutUrls = URL_PATTERN.matcher(text).replaceAll(" ");
        StringBuilder description = new StringBuilder();
        for (String line : withoutUrls.split("\\r?\\n")) {
            String candidate = cleanLine(line);
            if (candidate.isEmpty() || candidate.equalsIgnoreCase(title)) continue;
            if (description.length() > 0) description.append('\n');
            description.append(candidate);
            if (description.length() >= 12000) break;
        }
        String result = description.toString().trim();
        return result.length() > 12000 ? result.substring(0, 12000) : result;
    }

    private static String cleanLine(String line) {
        String candidate = URL_PATTERN.matcher(line == null ? "" : line).replaceAll(" ").trim();
        String lower = candidate.toLowerCase(Locale.ROOT);
        if (candidate.isEmpty() || lower.equals("share") || lower.equals("linkedin") || lower.equals("naukri")
            || lower.contains("job alert") || lower.contains("jobs for you") || lower.contains("job recommendations")
            || lower.equals("view job") || lower.equals("view job on linkedin") || lower.equals("view job on naukri")
            || lower.equals("unsubscribe") || lower.equals("open in app")) return "";
        return candidate;
    }

    static final class ParsedJob {
        final String title;
        final String source;
        final String url;
        final String description;

        ParsedJob(String title, String source, String url, String description) {
            this.title = title;
            this.source = source;
            this.url = url;
            this.description = description;
        }
    }
}
