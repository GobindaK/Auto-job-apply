package com.careerpilot.app;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Client-side gate for the two documented public ATS detail APIs supported by CareerPilot. */
public final class PublicAtsUrlPolicy {
    private static final Pattern BOARD = Pattern.compile("[A-Za-z0-9_-]{1,80}");
    private static final Pattern GREENHOUSE_ID = Pattern.compile("[0-9]{1,20}");
    private static final Pattern LEVER_ID = Pattern.compile("[A-Za-z0-9_-]{8,128}");

    private PublicAtsUrlPolicy() { }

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
            String[] segments = rawPath.split("/");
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
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }
}
