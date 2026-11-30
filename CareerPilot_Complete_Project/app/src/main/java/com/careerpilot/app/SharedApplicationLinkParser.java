package com.careerpilot.app;

import java.net.URI;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds a possible external Apply link only in the exact text/HTML the user shared.
 * A result is always unverified. This class never fetches, resolves or opens a URL.
 */
final class SharedApplicationLinkParser {
    private static final Pattern ANCHOR_PATTERN =
        Pattern.compile("(?is)<a\\b([^>]*)>(.*?)</a\\s*>");
    private static final Pattern LABELLED_URL_PATTERN =
        Pattern.compile("(?im)\\b(apply(?:\\s+now|\\s+here|\\s+on\\s+(?:the\\s+)?company\\s+website)?|application\\s+link|company\\s+careers|careers\\s+page)\\s*[:\\-–>]*\\s*(https://[^\\s<>\"']+)");
    private static final Pattern HREF_PATTERN =
        Pattern.compile("(?is)\\bhref\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    private static final Pattern ARIA_PATTERN =
        Pattern.compile("(?is)\\baria-label\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    private static final Pattern TITLE_PATTERN =
        Pattern.compile("(?is)\\btitle\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    private static final Set<String> SHORTENERS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "lnkd.in", "bit.ly", "t.co", "tinyurl.com", "tiny.cc", "is.gd",
        "cutt.ly", "shorturl.at", "ow.ly", "rebrand.ly", "goo.gl"
    )));

    private SharedApplicationLinkParser() { }

    static Result findCandidate(String sharedPayload, String originalListingUrl) {
        if (sharedPayload == null || sharedPayload.trim().isEmpty()) return null;
        Map<String, Candidate> candidates = new LinkedHashMap<>();

        Matcher anchors = ANCHOR_PATTERN.matcher(sharedPayload);
        while (anchors.find()) {
            String attributes = anchors.group(1);
            String href = attribute(attributes, HREF_PATTERN);
            if (href.isEmpty()) continue;
            String label = normalizeLabel(stripTags(anchors.group(2)));
            if (label.isEmpty()) label = normalizeLabel(attribute(attributes, ARIA_PATTERN));
            if (label.isEmpty()) label = normalizeLabel(attribute(attributes, TITLE_PATTERN));
            addCandidate(candidates, href, label, originalListingUrl);
        }

        Matcher labelled = LABELLED_URL_PATTERN.matcher(sharedPayload);
        while (labelled.find()) {
            addCandidate(candidates, labelled.group(2), normalizeLabel(labelled.group(1)),
                originalListingUrl);
        }

        if (candidates.isEmpty()) return null;
        List<Candidate> ranked = new ArrayList<>(candidates.values());
        ranked.sort((left, right) -> Integer.compare(right.score, left.score));
        int bestScore = ranked.get(0).score;
        List<Candidate> best = new ArrayList<>();
        for (Candidate candidate : ranked) {
            if (candidate.score == bestScore) best.add(candidate);
        }
        if (best.size() > 1) {
            return new Result("", "Multiple possible Apply links", best.size(), true);
        }
        Candidate selected = best.get(0);
        return new Result(selected.url, selected.label, 1, false);
    }

    private static void addCandidate(Map<String, Candidate> candidates, String rawUrl,
                                     String label, String listingUrl) {
        int score = labelScore(label);
        if (score == 0) return;
        String url = decodeEntities(rawUrl == null ? "" : rawUrl).trim()
            .replaceAll("[),.;!?]+$", "");
        if (!isSafeExternalHttpsUrl(url) || sameUrl(url, listingUrl)) return;
        String key = comparisonKey(url);
        if (key.isEmpty()) return;
        Candidate previous = candidates.get(key);
        if (previous == null || score > previous.score) {
            candidates.put(key, new Candidate(url, label, score));
        }
    }

    static boolean isSafeExternalHttpsUrl(String value) {
        if (!ApplicationRoutePolicy.isSafeHttpsUrl(value)) return false;
        try {
            URI uri = new URI(value.trim());
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            if (host.contains("linkedin.com") || host.contains("naukri.com")) return false;
            for (String shortener : SHORTENERS) {
                if (host.equals(shortener) || host.endsWith("." + shortener)) return false;
            }
            return !hasExternalRedirectParameter(uri);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean hasExternalRedirectParameter(URI uri) {
        String query = uri.getRawQuery();
        if (query == null) return false;
        Set<String> redirectNames = new HashSet<>(Arrays.asList(
            "url", "redirect", "redirect_url", "redirecturl", "target",
            "dest", "destination", "next", "continue", "return", "returnurl", "to"
        ));
        for (String pair : query.split("&")) {
            int separator = pair.indexOf('=');
            if (separator < 0) continue;
            String name = decodeEntities(pair.substring(0, separator)).toLowerCase(Locale.ROOT);
            if (!redirectNames.contains(name)) continue;
            String value;
            try {
                value = URLDecoder.decode(pair.substring(separator + 1), "UTF-8");
            } catch (Exception ignored) {
                value = pair.substring(separator + 1);
            }
            value = value.trim().toLowerCase(Locale.ROOT);
            if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("//")) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameUrl(String first, String second) {
        if (second == null || second.trim().isEmpty()) return false;
        String left = comparisonKey(first);
        String right = comparisonKey(second);
        return !left.isEmpty() && left.equals(right);
    }

    private static String comparisonKey(String value) {
        try {
            URI uri = new URI(value.trim());
            String host = uri.getHost();
            if (host == null) return "";
            String path = uri.getPath() == null ? "" : uri.getPath();
            while (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            int port = uri.getPort();
            return uri.getScheme().toLowerCase(Locale.ROOT) + "://"
                + host.toLowerCase(Locale.ROOT) + (port == -1 || port == 443 ? "" : ":" + port)
                + path + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
        } catch (Exception ignored) {
            return "";
        }
    }

    private static int labelScore(String label) {
        String normalized = normalizeLabel(label).toLowerCase(Locale.ROOT);
        if (normalized.contains("apply on") && normalized.contains("company website")) return 120;
        if (normalized.equals("apply now") || normalized.startsWith("apply now ")) return 110;
        if (normalized.equals("apply here")) return 105;
        if (normalized.equals("apply")) return 100;
        if (normalized.startsWith("apply ")) return 90;
        if (normalized.contains("application link")) return 80;
        if (normalized.contains("company website")) return 70;
        if (normalized.contains("careers")) return 60;
        return 0;
    }

    private static String attribute(String attributes, Pattern pattern) {
        Matcher matcher = pattern.matcher(attributes == null ? "" : attributes);
        if (!matcher.find()) return "";
        for (int i = 1; i <= 3; i++) {
            if (matcher.group(i) != null) return decodeEntities(matcher.group(i).trim());
        }
        return "";
    }

    private static String stripTags(String value) {
        return value == null ? "" : value.replaceAll("(?is)<[^>]+>", " ");
    }

    private static String normalizeLabel(String value) {
        return decodeEntities(value == null ? "" : value)
            .replaceAll("\\s+", " ").trim();
    }

    private static String decodeEntities(String value) {
        return value.replaceAll("(?i)&amp;|&#0*38;|&#x0*26;", "&")
            .replaceAll("(?i)&quot;|&#0*34;|&#x0*22;", "\"")
            .replaceAll("(?i)&apos;|&#0*39;|&#x0*27;", "'")
            .replaceAll("(?i)&nbsp;|&#0*160;", " ")
            .replaceAll("(?i)&lt;", "<")
            .replaceAll("(?i)&gt;", ">");
    }

    static final class Result {
        final String url;
        final String label;
        final int matchCount;
        final boolean ambiguous;

        Result(String url, String label, int matchCount, boolean ambiguous) {
            this.url = url == null ? "" : url;
            this.label = label == null ? "" : label;
            this.matchCount = matchCount;
            this.ambiguous = ambiguous;
        }

        boolean hasCandidate() {
            return ambiguous || !url.isEmpty();
        }
    }

    private static final class Candidate {
        final String url;
        final String label;
        final int score;

        Candidate(String url, String label, int score) {
            this.url = url;
            this.label = label;
            this.score = score;
        }
    }
}
