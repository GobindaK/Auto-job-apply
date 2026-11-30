package com.careerpilot.app;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Central fail-closed gate for a future approved employer submission adapter.
 * A stored preference is not authorization: every submission must match the
 * exact job/application fingerprint explicitly approved for that submission.
 */
public final class AutoApplyPolicy {
    private AutoApplyPolicy() { }

    public static boolean maySubmit(boolean userOptedIn,
                                    boolean officialIntegrationAvailable,
                                    boolean verifiedEmployerRoute,
                                    boolean completeDraft,
                                    boolean recommended,
                                    int score,
                                    int minimumScore,
                                    String approvedFingerprint,
                                    String currentFingerprint) {
        if (!userOptedIn || !officialIntegrationAvailable || !verifiedEmployerRoute
            || !completeDraft || !recommended) return false;
        if (minimumScore < 70 || minimumScore > 100 || score < minimumScore || score > 100) return false;
        if (approvedFingerprint == null || currentFingerprint == null
            || approvedFingerprint.isEmpty() || currentFingerprint.isEmpty()) return false;
        return MessageDigest.isEqual(
            approvedFingerprint.getBytes(StandardCharsets.UTF_8),
            currentFingerprint.getBytes(StandardCharsets.UTF_8)
        );
    }
}
