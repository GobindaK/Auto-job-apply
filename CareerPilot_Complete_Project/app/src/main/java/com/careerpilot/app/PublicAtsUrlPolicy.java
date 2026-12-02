package com.careerpilot.app;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Client-side gate for documented public Greenhouse, Lever, Ashby and SmartRecruiters job-detail APIs. */
public final class PublicAtsUrlPolicy {
    private static final Pattern BOARD = Pattern.compile("[A-Za-z0-9_-]{1,80}");
    private static final Pattern GREENHOUSE_ID = Pattern.compile("[0-9]{1,20}");
    private static final Pattern LEVER_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
    private static final Pattern ASHBY_POSTING_ID = Pattern.compile(
        "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private static final Pattern SMARTRECRUITERS_COMPANY = Pattern.compile("[A-Za-z0-9_-]{1,80}");
    private static final Pattern SMARTRECRUITERS_POSTING = Pattern.compile(
        "(?i)((?:[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}|[0-9]{1,20}))(?:-[A-Za-z0-9][A-Za-z0-9-]{0,120})?");

    private PublicAtsUrlPolicy() { }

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

    public static boolean isSupported(String value) {
        if (value == null || value.trim().isEmpty() || value.length() > 2048) return false;
        try {
            URI uri = new URI(value.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getFragment() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)) return false;
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String rawPath = uri.getRawPath();
            if (rawPath == null || rawPath.indexOf('%') >= 0 || rawPath.indexOf('\\') >= 0) return false;
            String[] segments = pathSegments(rawPath);
            if (segments == null) return false;
            if ("boards.greenhouse.io".equals(host)) {
                return segments.length == 4
                    && BOARD.matcher(segments[1]).matches()
                    && "jobs".equals(segments[2])
                    && GREENHOUSE_ID.matcher(segments[3]).matches();
            }
            if ("jobs.lever.co".equals(host) || "jobs.eu.lever.co".equals(host)) {
                return (segments.length == 3 || segments.length == 4)
                    && BOARD.matcher(segments[1]).matches()
                    && LEVER_ID.matcher(segments[2]).matches()
                    && (segments.length == 3 || "apply".equals(segments[3]));
            }
            if ("jobs.ashbyhq.com".equals(host)) {
                return (segments.length == 3 || segments.length == 4)
                    && BOARD.matcher(segments[1]).matches()
                    && ASHBY_POSTING_ID.matcher(segments[2]).matches()
                    && (segments.length == 3
                        || "apply".equals(segments[3]) || "application".equals(segments[3]));
            }
            if ("jobs.smartrecruiters.com".equals(host) || "careers.smartrecruiters.com".equals(host)) {
                return segments.length == 3
                    && SMARTRECRUITERS_COMPANY.matcher(segments[1]).matches()
                    && SMARTRECRUITERS_POSTING.matcher(segments[2]).matches();
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }
}
