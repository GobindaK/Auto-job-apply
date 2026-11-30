package com.careerpilot.app;

import java.net.URI;
import java.util.Locale;

/** Validation and explicit-confirmation policy for employer application routes. */
public final class ApplicationRoutePolicy {
    private ApplicationRoutePolicy() { }

    public static boolean isSafeHttpsUrl(String value) {
        if (value == null || value.trim().isEmpty() || value.length() > 2048) return false;
        try {
            URI uri = new URI(value.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)) return false;

            String host = uri.getHost().toLowerCase(Locale.ROOT);
            if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
            if (host.length() < 4 || !host.contains(".") || host.contains(":")) return false;
            if (!host.matches("[a-z0-9.-]+")) return false;
            if (host.equals("localhost") || host.endsWith(".localhost")
                || host.endsWith(".local") || host.endsWith(".internal")
                || host.endsWith(".test") || host.endsWith(".invalid")
                || host.endsWith(".example")) return false;
            if (host.matches("[0-9]+(\\.[0-9]+){3}")) return false;

            String[] labels = host.split("\\.");
            for (String label : labels) {
                if (label.isEmpty() || label.length() > 63
                    || label.startsWith("-") || label.endsWith("-")) return false;
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /** A safe URL alone is insufficient: the user must explicitly verify the employer route. */
    public static boolean mayUseEmployerRoute(String value, boolean userVerified) {
        return userVerified && isSafeHttpsUrl(value);
    }
}
