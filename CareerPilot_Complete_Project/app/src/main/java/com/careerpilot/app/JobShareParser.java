package com.careerpilot.app;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses only text explicitly shared by the user from a supported job board.
 * Public-page resolution, when configured, is handled separately by the backend.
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
            String candidate = matcher.group().replaceAll("(?i)&amp;", "&").replaceAll("(?i)&#0*38;", "&").replaceAll("(?i)&#x0*26;", "&").replaceAll("[),.?!]+$", "");
            try {
                URI uri = new URI(candidate);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) continue;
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

        String normalizedText = normalizeSharedText(sharedText);
        String title = cleanTitle(subject);
        if (title.isEmpty()) title = firstUsefulLine(normalizedText);
        String company = companyFrom(normalizedText, title);
        String location = locationFrom(normalizedText);
        String description = descriptionFrom(normalizedText, title);
        return new ParsedJob(title.isEmpty() ? "Job opening" : title, company, location, source, originalUrl, description);
    }

    /**
     * Stable comparison key for duplicate detection. The original URL is never changed
     * or replaced in storage; only common tracking parameters are ignored here.
     */
    static String canonicalKey(String value) {
        if (value == null || value.trim().isEmpty()) return "";
        try {
            URI uri = new URI(value.trim());
            String host = uri.getHost();
            if (host == null) return value.trim().toLowerCase(Locale.ROOT);
            host = host.toLowerCase(Locale.ROOT);
            if (host.startsWith("www.")) host = host.substring(4);
            String path = uri.getPath() == null ? "" : uri.getPath();
            while (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
            java.util.SortedSet<String> query = new java.util.TreeSet<>();
            String rawQuery = uri.getRawQuery();
            if (rawQuery != null) {
                for (String pair : rawQuery.split("&")) {
                    if (pair.isEmpty()) continue;
                    String name = pair.contains("=") ? pair.substring(0, pair.indexOf('=')) : pair;
                    String key = name.toLowerCase(Locale.ROOT);
                    if (key.startsWith("utm_") || key.equals("trackingid") || key.equals("refid")
                        || key.equals("trk") || key.equals("trkinfo") || key.equals("from")
                        || key.equals("src") || key.equals("fbclid") || key.equals("gclid")) continue;
                    query.add(pair);
                }
            }
            String port = uri.getPort() == -1 || uri.getPort() == 443 ? "" : ":" + uri.getPort();
            return host + port + path + (query.isEmpty() ? "" : "?" + String.join("&", query));
        } catch (Exception ignored) {
            return value.trim().toLowerCase(Locale.ROOT);
        }
    }

    static String identityKey(String url, String title, String company) {
        String canonical = canonicalKey(url);
        if (!canonical.isEmpty()) return "url:" + canonical;
        String normalizedTitle = normalizeIdentity(title);
        String normalizedCompany = normalizeIdentity(company);
        if (normalizedTitle.isEmpty() || normalizedCompany.isEmpty()) return "";
        return "text:" + normalizedCompany + "|" + normalizedTitle;
    }

    private static String normalizeIdentity(String value) {
        return normalizeSharedText(value).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static boolean isDomain(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }

    private static String cleanTitle(String value) {
        if (value == null) return "";
        String title = URL_PATTERN.matcher(normalizeSharedText(value)).replaceAll(" ").trim();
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

    private static String companyFrom(String text, String title) {
        if (text == null) return "";
        for (String line : text.split("\\r?\\n")) {
            String candidate = cleanLine(line);
            if (candidate.isEmpty() || candidate.equalsIgnoreCase(title)) continue;
            String lower = candidate.toLowerCase(Locale.ROOT);
            if (lower.startsWith("company:")) return candidate.substring(candidate.indexOf(':') + 1).trim();
            if (candidate.contains(" · ")) return candidate.substring(0, candidate.indexOf(" · ")).trim();
            if (candidate.contains(" | ")) return candidate.substring(0, candidate.indexOf(" | ")).trim();
            if (candidate.matches("(?i)^.+\\s+at\\s+.+$")) return candidate.replaceFirst("(?i)^.+?\\s+at\\s+", "").trim();
        }
        return "";
    }

    private static String locationFrom(String text) {
        if (text == null) return "";
        for (String line : text.split("\\r?\\n")) {
            String candidate = cleanLine(line);
            if (candidate.isEmpty()) continue;
            String lower = candidate.toLowerCase(Locale.ROOT);
            if (lower.startsWith("location:")) return candidate.substring(candidate.indexOf(':') + 1).trim();
            if (candidate.contains(" · ")) return candidate.substring(candidate.indexOf(" · ") + 3).trim();
            if (candidate.contains(" | ")) {
                String[] parts = candidate.split("\\s+\\|\\s+");
                if (parts.length > 1 && (parts[parts.length - 1].contains(",") || parts[parts.length - 1].matches("(?i).*(india|bengaluru|bangalore|hyderabad|pune|mumbai|delhi|remote).*")))
                    return parts[parts.length - 1].trim();
            }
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

    private static String normalizeSharedText(String value) {
        if (value == null) return "";
        String text = value.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", " ");
        text = text.replaceAll("(?i)<br\\s*/?>", "\n");
        text = text.replaceAll("(?i)</(p|div|li|h[1-6]|section|article|tr)>", "\n");
        text = text.replaceAll("(?i)<[^>]+>", " ");
        return text.replace("&nbsp;", " ").replace("&#160;", " ")
            .replace("&amp;", "&").replace("&quot;", String.valueOf('"'))
            .replace("&#39;", "'").replace("&#x27;", "'")
            .replace("&lt;", "<").replace("&gt;", ">");
    }

    private static String cleanLine(String line) {
        String candidate = URL_PATTERN.matcher(normalizeSharedText(line)).replaceAll(" ").trim();
        String lower = candidate.toLowerCase(Locale.ROOT);
        if (candidate.isEmpty() || lower.equals("share") || lower.equals("linkedin") || lower.equals("naukri")
            || lower.contains("job alert") || lower.contains("jobs for you") || lower.contains("job recommendations")
            || lower.equals("view job") || lower.equals("view job on linkedin") || lower.equals("view job on naukri")
            || lower.equals("unsubscribe") || lower.equals("open in app")) return "";
        return candidate;
    }

    static final class ParsedJob {
        final String title;
        final String company;
        final String location;
        final String source;
        final String url;
        final String description;

        ParsedJob(String title, String company, String location, String source, String url, String description) {
            this.title = title;
            this.company = company;
            this.location = location;
            this.source = source;
            this.url = url;
            this.description = description;
        }
    }
}
