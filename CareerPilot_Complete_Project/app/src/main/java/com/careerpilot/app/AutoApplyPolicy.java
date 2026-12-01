package com.careerpilot.app;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Fail-closed guard for a future approved employer submission adapter.
 * This class is intentionally not wired to a Profile toggle while no approved
 * submission adapter exists. A real integration must add an explicit opt-in
 * and per-job authorization UX at the same time it adds the adapter.
 */
public final class AutoApplyPolicy {
    public static final int MINIMUM_RECOMMENDED_SCORE = 70;

    private AutoApplyPolicy() { }

    public static boolean maySubmit(boolean userOptedIn,
                                    boolean officialIntegrationAvailable,
                                    boolean verifiedEmployerRoute,
                                    boolean completeDraft,
                                    boolean recommended,
                                    int score,
                                    String approvedFingerprint,
                                    String currentFingerprint) {
        if (!userOptedIn || !officialIntegrationAvailable || !verifiedEmployerRoute
            || !completeDraft || !recommended) return false;
        if (score < MINIMUM_RECOMMENDED_SCORE || score > 100) return false;
        if (approvedFingerprint == null || currentFingerprint == null
            || approvedFingerprint.isEmpty() || currentFingerprint.isEmpty()) return false;
        return MessageDigest.isEqual(
            approvedFingerprint.getBytes(StandardCharsets.UTF_8),
            currentFingerprint.getBytes(StandardCharsets.UTF_8)
        );
    }
}
