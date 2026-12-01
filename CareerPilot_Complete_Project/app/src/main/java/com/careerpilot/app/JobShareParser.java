package com.careerpilot.app;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses URLs and text explicitly shared by the user from supported job boards.
 * Redirect wrappers are unwrapped only when their destination is a supported
 * LinkedIn or Naukri job listing. No arbitrary host is trusted.
 */
final class JobShareParser {
    private static final Pattern URL_PATTERN =
        Pattern.compile("https?://[^\\s<>\\\"']+", Pattern.CASE_INSENSITIVE);
    private static final Pattern LINKEDIN_JOB_ID =
        Pattern.compile("(?i)(?:^|/)jobs/view/(\\d+)");
    private static final String[] REDIRECT_KEYS = {
        "url", "target", "redirect", "redirecturl", "destination", "dest", "u", "url_for_job"
    };

    private JobShareParser() { }

    static ParsedJob parse(String sharedText, String subject) {
        if (sharedText == null || sharedText.trim().isEmpty()) return null;

        String originalUrl = "";
        String source = "";
        Matcher matcher = URL_PATTERN.matcher(sharedText);
        while (matcher.find()) {
            String candidate = trimUrl(matcher.group());
            String supported = unwrapSupportedJobUrl(candidate, 0);
            if (supported.isEmpty()) continue;
            originalUrl = supported;
            source = sourceFor(supported);
            break;
        }
        if (originalUrl.isEmpty()) return null;

        String title = cleanTitle(subject);
        if (title.isEmpty()) title = firstUsefulLine(sharedText);
        String company = companyFrom(sharedText, title);
        String location = locationFrom(sharedText);
        String description = descriptionFrom(sharedText, title);
        return new ParsedJob(title.isEmpty() ? "Job opening" : title, company, location, source, originalUrl, description);
    }

    private static String trimUrl(String value) {
        return value == null ? "" : value.replaceAll("[),.?!;]+$", "");
    }

    private static String unwrapSupportedJobUrl(String value, int depth) {
        if (value == null || value.trim().isEmpty() || depth > 3) return "";
        try {
            URI uri = new URI(trimUrl(value.trim()));
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null) return "";
            String host = uri.getHost();
            if (host == null) return "";
            host = host.toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();

            if (isDomain(host, "linkedin.com")) {
                if (isLinkedInJobPath(path)) return uri.toASCIIString();
                String query = uri.getRawQuery();
                String nested = findRedirectTarget(query);
                if (!nested.isEmpty()) {
                    String resolved = unwrapSupportedJobUrl(nested, depth + 1);
                    if (!resolved.isEmpty()) return resolved;
                }
                // LinkedIn job search/share links often identify the selected job
                // using currentJobId instead of /jobs/view/<id>.
                String id = queryValue(query, "currentJobId");
                if (id.matches("\\d{5,}")) return "https://www.linkedin.com/jobs/view/" + id + "/";
                return "";
            }

            if (isDomain(host, "naukri.com")) {
                String lowerPath = path.toLowerCase(Locale.ROOT);
                if (lowerPath.startsWith("/job-listings-") || lowerPath.contains("/job/") ||
                    lowerPath.contains("/job-details/") || lowerPath.startsWith("/job-listing/")) {
                    return uri.toASCIIString();
                }
                String nested = findRedirectTarget(uri.getRawQuery());
                return nested.isEmpty() ? "" : unwrapSupportedJobUrl(nested, depth + 1);
            }

            // Some share sheets wrap the real URL in a generic redirect query.
            String nested = findRedirectTarget(uri.getRawQuery());
            return nested.isEmpty() ? "" : unwrapSupportedJobUrl(nested, depth + 1);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static boolean isLinkedInJobPath(String path) {
        String lower = path == null ? "" : path.toLowerCase(Locale.ROOT);
        return lower.matches(".*/jobs/view/\\d+/?") ||
            lower.matches(".*/jobs/view/\\d+/.*");
    }

    private static String findRedirectTarget(String rawQuery) {
        if (rawQuery == null || rawQuery.isEmpty()) return "";
        for (String pair : rawQuery.split("&")) {
            int split = pair.indexOf('=');
            if (split < 0) continue;
            String key = decode(pair.substring(0, split)).toLowerCase(Locale.ROOT);
            for (String accepted : REDIRECT_KEYS) {
                if (key.equals(accepted)) {
                    String candidate = decode(pair.substring(split + 1));
                    if (candidate.startsWith("https://")) return candidate;
                }
            }
        }
        return "";
    }

    private static String queryValue(String rawQuery, String wanted) {
        if (rawQuery == null) return "";
        for (String pair : rawQuery.split("&")) {
            int split = pair.indexOf('=');
            if (split < 0) continue;
            if (decode(pair.substring(0, split)).equalsIgnoreCase(wanted))
                return decode(pair.substring(split + 1));
        }
        return "";
    }

    private static String decode(String value) {
        try { return URLDecoder.decode(value, StandardCharsets.UTF_8.name()); }
        catch (Exception ignored) { return value; }
    }

    private static String sourceFor(String url) {
        try {
            String host = new URI(url).getHost();
            return host != null && isDomain(host.toLowerCase(Locale.ROOT), "naukri.com")
                ? "Naukri" : "LinkedIn";
        } catch (Exception ignored) { return "Job board"; }
    }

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
            if (description.length() > 0) description.append('\\n');
            description.append(candidate);
            if (description.length() >= 12000) break;
        }
        String result = description.toString().trim();
        return result.length() > 12000 ? result.substring(0, 12000) : result;
    }

    private static String cleanLine(String line) {
        String candidate = URL_PATTERN.matcher(line == null ? "" : line).replaceAll(" ")
            .replaceAll("<[^>]*>", " ").replace("&nbsp;", " ").replace("&amp;", "&").trim();
        String lower = candidate.toLowerCase(Locale.ROOT);
        if (candidate.isEmpty() || lower.equals("share") || lower.equals("linkedin") || lower.equals("naukri")
            || lower.contains("job alert") || lower.contains("jobs for you") || lower.contains("job recommendations")
            || lower.equals("view job") || lower.equals("view job on linkedin") || lower.equals("view job on naukri")
            || lower.equals("unsubscribe") || lower.equals("open in app")) return "";
        return candidate;
    }

    static final class ParsedJob {
        final String title, company, location, source, url, description;
        ParsedJob(String title, String company, String location, String source, String url, String description) {
            this.title = title; this.company = company; this.location = location;
            this.source = source; this.url = url; this.description = description;
        }
    }
}
