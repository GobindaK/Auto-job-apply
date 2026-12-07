package com.careerpilot.app;

import java.net.URI;
import java.net.URLDecoder;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses only text explicitly shared by the user from a supported job board.
 * It never fetches listing pages or follows redirects.
 */
final class JobShareParser {
    private static final Pattern URL_PATTERN =
        Pattern.compile("(?:https?://)?(?:(?:www|m|[a-z]{2})\\.)?(?:linkedin\\.com|naukri\\.com)/[^\\s<>\\\"']+", Pattern.CASE_INSENSITIVE);

    private JobShareParser() { }

    static ParsedJob parse(String sharedText, String subject) {
        if (sharedText == null || sharedText.trim().isEmpty()) return null;
        String originalUrl = "";
        String identityUrl = "";
        String source = "";
        Matcher matcher = URL_PATTERN.matcher(sharedText);
        while (matcher.find()) {
            String candidate = matcher.group();
            // A few Android share providers omit the scheme. Accept only the
            // constrained supported-board host pattern and normalize to HTTPS.
            if (!candidate.regionMatches(true, 0, "https://", 0, 8)
                && !candidate.regionMatches(true, 0, "http://", 0, 7)) {
                candidate = "https://" + candidate;
            }
            candidate = candidate.replaceAll("(?i)&amp;", "&")
                .replaceAll("(?i)&#0*38;", "&").replaceAll("(?i)&#x0*26;", "&")
                .replaceAll("[),.?!;]+$", "");
            String resolvedJobUrl = resolveSharedJobUrl(candidate, 0);
            if (!resolvedJobUrl.isEmpty()) {
                // Preserve the usable user-shared URL for opening and display.
                // Only a missing scheme is normalized; identity remains separate.
                originalUrl = candidate;
                identityUrl = resolvedJobUrl;
                source = sourceFor(resolvedJobUrl);
                break;
            }
        }
        if (originalUrl.isEmpty()) return null;

        String normalizedText = normalizeSharedText(sharedText);
        String title = cleanTitle(subject);
        if (title.isEmpty()) title = firstUsefulLine(normalizedText);
        String company = companyFrom(normalizedText, title);
        String location = locationFrom(normalizedText);
        String description = descriptionFrom(normalizedText, title);
        return new ParsedJob(title.isEmpty() ? "Job opening" : title, company, location, source, originalUrl, identityUrl, description);
    }

    /**
     * Resolve only local share-wrapper formats into a supported job identity.
     * This method performs no network request and never follows a redirect.
     */
    private static String resolveSharedJobUrl(String value, int depth) {
        if (value == null || value.trim().isEmpty() || depth > 2) return "";
        try {
            URI uri = new URI(value.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || uri.getRawFragment() != null) return "";
            String host = uri.getHost();
            if (host == null) return "";
            host = host.toLowerCase(Locale.ROOT);
            // Validate the raw path before URI decoding. Encoded separators can otherwise
            // turn an ambiguous path into a seemingly valid LinkedIn/Naukri route.
            String rawPath = uri.getRawPath();
            if (rawPath == null || rawPath.indexOf('%') >= 0 || rawPath.indexOf('\\') >= 0
                || rawPath.contains("//")) return "";
            String path = rawPath.toLowerCase(Locale.ROOT);
            if (path.contains("/./") || path.endsWith("/.") || path.contains("/../") || path.endsWith("/..")) return "";

            if (isDomain(host, "linkedin.com")) {
                if (path.matches("^/jobs/view/\\d+/?$")) return uri.toASCIIString();

                if (isLinkedInSelectedJobPage(path)) {
                    String id = queryValue(uri.getRawQuery(), "currentJobId");
                    if (id.matches("\\d{5,20}")) {
                        return "https://www.linkedin.com/jobs/view/" + id + "/";
                    }
                }

                if (isLinkedInShareWrapper(path)) {
                    String target = redirectTarget(uri.getRawQuery());
                    if (!target.isEmpty()) {
                        String resolved = resolveSharedJobUrl(target, depth + 1);
                        if (!resolved.isEmpty() && "LinkedIn".equals(sourceFor(resolved))) return resolved;
                    }
                }
                return "";
            }

            if (isDomain(host, "naukri.com")
                && (path.startsWith("/job-listings-") || path.contains("/job/")
                    || path.contains("/job-details/") || path.startsWith("/job-listing/"))) {
                return uri.toASCIIString();
            }
            return "";
        } catch (Exception ignored) {
            return "";
        }
    }

    /** Returns a validated normalized job identity for a shared URL without making a network request. */
    static String identityUrlFor(String originalUrl) {
        return resolveSharedJobUrl(originalUrl, 0);
    }

    private static boolean isLinkedInSelectedJobPage(String path) {
        return "/jobs/search".equals(path) || "/jobs/search/".equals(path)
            || path.startsWith("/jobs/collections/");
    }

    private static boolean isLinkedInShareWrapper(String path) {
        return "/safety/go".equals(path) || "/safety/go/".equals(path)
            || "/redir/redirect".equals(path) || "/redir/redirect/".equals(path);
    }

    private static String redirectTarget(String rawQuery) {
        if (rawQuery == null || rawQuery.isEmpty()) return "";
        String[] allowedKeys = {"url", "target", "redirect", "redirecturl", "destination", "dest", "u"};
        for (String pair : rawQuery.split("&")) {
            int split = pair.indexOf('=');
            if (split < 0) continue;
            String key = decodeQueryPart(pair.substring(0, split)).toLowerCase(Locale.ROOT);
            boolean allowed = false;
            for (String allowedKey : allowedKeys) if (allowedKey.equals(key)) { allowed = true; break; }
            if (!allowed) continue;
            String candidate = pair.substring(split + 1);
            for (int i = 0; i < 2 && !candidate.toLowerCase(Locale.ROOT).startsWith("https://"); i++) {
                candidate = decodeQueryPart(candidate);
            }
            if (candidate.toLowerCase(Locale.ROOT).startsWith("https://")) return candidate;
        }
        return "";
    }

    private static String queryValue(String rawQuery, String wantedKey) {
        if (rawQuery == null || rawQuery.isEmpty()) return "";
        for (String pair : rawQuery.split("&")) {
            int split = pair.indexOf('=');
            if (split < 0) continue;
            if (wantedKey.equalsIgnoreCase(decodeQueryPart(pair.substring(0, split)))) {
                return decodeQueryPart(pair.substring(split + 1));
            }
        }
        return "";
    }

    private static String decodeQueryPart(String value) {
        try { return URLDecoder.decode(value, "UTF-8"); }
        catch (Exception ignored) { return value; }
    }

    private static String sourceFor(String url) {
        try {
            String host = new URI(url).getHost();
            if (host == null) return "";
            host = host.toLowerCase(Locale.ROOT);
            if (isDomain(host, "linkedin.com")) return "LinkedIn";
            if (isDomain(host, "naukri.com")) return "Naukri";
        } catch (Exception ignored) { }
        return "";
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
            if (isDomain(host, "linkedin.com")) host = "linkedin.com";
            else if (isDomain(host, "naukri.com")) host = "naukri.com";
            else if (host.startsWith("www.")) host = host.substring(4);
            // Mobile, regional and www hostnames on these supported job boards
            // identify the same listing. Canonicalize only the duplicate key;
            // never rewrite the original URL used for display or browser handoff.
            String path = uri.getPath() == null ? "" : uri.getPath();
            while (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
            java.util.SortedSet<String> query = new java.util.TreeSet<>();
            String rawQuery = uri.getRawQuery();
            if (rawQuery != null) {
                for (String pair : rawQuery.split("&")) {
                    if (pair.isEmpty()) continue;
                    String name = pair.contains("=") ? pair.substring(0, pair.indexOf('=')) : pair;
                    // Decode only the parameter name for duplicate identity. Job-board
                    // share providers sometimes percent-encode tracking keys; those aliases
                    // must not create duplicate saved jobs. Values and meaningful keys stay intact.
                    String key = decodeQueryPart(name).toLowerCase(Locale.ROOT);
                    if (isTrackingParameter(key)) continue;
                    query.add(pair);
                }
            }
            String port = uri.getPort() == -1 || uri.getPort() == 443 ? "" : ":" + uri.getPort();
            return host + port + path + (query.isEmpty() ? "" : "?" + String.join("&", query));
        } catch (Exception ignored) {
            return value.trim().toLowerCase(Locale.ROOT);
        }
    }

    private static boolean isTrackingParameter(String key) {
        if (key == null || key.isEmpty()) return false;
        return key.startsWith("utm_")
            || key.equals("trackingid") || key.equals("refid")
            || key.equals("trk") || key.equals("trkinfo") || key.equals("trkemail")
            || key.equals("from") || key.equals("src") || key.equals("sid") || key.equals("xp")
            || key.equals("fbclid") || key.equals("gclid")
            || key.equals("lipi") || key.equals("lici") || key.equals("litp")
            || key.equals("midtoken") || key.equals("midsig")
            || key.equals("originalsubdomain") || key.equals("position")
            || key.equals("pagenum") || key.equals("ebp");
    }

    static String identityKey(String originalUrl, String identityUrl, String title, String company) {
        String preferred = identityUrl == null || identityUrl.trim().isEmpty()
            ? originalUrl : identityUrl;
        return identityKey(preferred, title, company);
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

    /** Strictly recognize generic share captions without rejecting real role names. */
    private static boolean isGenericBoardShareSubject(String value) {
        if (value == null) return false;
        String normalized = value.toLowerCase(Locale.ROOT)
            .replaceAll("[\\p{Z}\\s]+", " ")
            .replaceAll("[.!?]+$", "").trim();
        return normalized.matches("^(?:(?:check out|view|see|open|discover) (?:this )?(?:job|role|opportunity)|(?:job|role|opportunity) (?:shared|posted|found|listed)) (?:on|at|via|from) (?:linkedin|naukri)(?:\\.com)?$")
            || normalized.matches("^(?:shared|recommended) (?:job|role|opportunity) (?:on|at|via|from) (?:linkedin|naukri)(?:\\.com)?$");
    }

    private static String cleanTitle(String value) {
        if (value == null) return "";
        String title = URL_PATTERN.matcher(normalizeSharedText(value)).replaceAll(" ").trim();
        title = title.replaceAll("(?i)\\s*[-|·]\\s*(linkedin|naukri)(\\.com)?\\s*$", "").trim();
        String lower = title.toLowerCase(Locale.ROOT);
        if (isGenericBoardShareSubject(title)
            || lower.isEmpty() || lower.equals("share") || lower.equals("linkedin") || lower.equals("naukri")
            || lower.equals("job") || lower.equals("job opportunity")
            || lower.equals("linkedin job") || lower.equals("naukri job")
            || lower.equals("job from linkedin") || lower.equals("job from naukri")
            || lower.equals("job on linkedin") || lower.equals("job on naukri")
            || lower.equals("shared from linkedin") || lower.equals("shared from naukri")
            || lower.equals("shared job from linkedin") || lower.equals("shared job from naukri")
            || lower.equals("job opportunity on linkedin") || lower.equals("job opportunity on naukri")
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
        // Normalize all Android share line endings before extracting fields.
        String text = value.replace("\r\n", "\n").replace('\r', '\n');
        text = text.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", " ");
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
            || isGenericBoardShareSubject(candidate)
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
        final String identityUrl;
        final String description;

        ParsedJob(String title, String company, String location, String source, String url,
                  String identityUrl, String description) {
            this.title = title;
            this.company = company;
            this.location = location;
            this.source = source;
            this.url = url;
            this.identityUrl = identityUrl;
            this.description = description;
        }
    }
}
