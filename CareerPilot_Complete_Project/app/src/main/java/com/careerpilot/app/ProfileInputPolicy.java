package com.careerpilot.app;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Conservative validation for optional student profile fields. */
final class ProfileInputPolicy {
    private static final Pattern EMAIL = Pattern.compile(
        "^[A-Za-z0-9.!#$%&'*+/=?^`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$");
    private static final Pattern PHONE_CHARS = Pattern.compile("\\+?[0-9() .-]+");
    private static final Pattern DECIMAL = Pattern.compile("[0-9]{1,10}(?:\\.[0-9]{1,2})?");
    private static final Pattern INTEGER = Pattern.compile("[0-9]{1,5}");

    private ProfileInputPolicy() { }

    static boolean isOptionalEmailValid(String value) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) return true;
        if (clean.length() > 254 || clean.contains("..")) return false;
        int at = clean.indexOf('@');
        if (at <= 0 || at != clean.lastIndexOf('@') || at > 64) return false;
        return EMAIL.matcher(clean).matches();
    }

    static boolean isOptionalPhoneValid(String value) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) return true;
        if (!PHONE_CHARS.matcher(clean).matches()) return false;
        String digits = clean.replaceAll("[^0-9]", "");
        return digits.length() >= 7 && digits.length() <= 15;
    }

    static boolean isOptionalNonNegativeDecimal(String value) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) return true;
        if (clean.length() > 13 || !DECIMAL.matcher(clean).matches()) return false;
        try {
            return new BigDecimal(clean).signum() >= 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    static boolean isOptionalNonNegativeInteger(String value) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) return true;
        if (!INTEGER.matcher(clean).matches()) return false;
        try {
            return Integer.parseInt(clean) >= 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}
