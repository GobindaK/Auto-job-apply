package com.careerpilot.app;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Short-lived, single-use authorization ticket for a future supported submission adapter.
 *
 * The caller may issue a ticket only after an explicit user action reviewing the exact
 * job and draft. The ticket stores a job identity and SHA-256 draft fingerprint, not
 * application field values or resume content. This primitive is deliberately not wired
 * to browser automation or a submission adapter; current CareerPilot remains handoff-only.
 */
public final class SubmissionAuthorizationTicket {
    public static final long MAX_VALIDITY_MILLIS = 15L * 60L * 1000L;

    private final String jobIdentity;
    private final String draftFingerprint;
    private final long issuedAtMillis;
    private final long expiresAtMillis;
    private boolean consumed;
    private boolean invalidated;

    private SubmissionAuthorizationTicket(String jobIdentity, String draftFingerprint,
                                         long issuedAtMillis, long expiresAtMillis) {
        this.jobIdentity = jobIdentity;
        this.draftFingerprint = draftFingerprint;
        this.issuedAtMillis = issuedAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    /**
     * Creates a ticket only when the caller confirms that the user explicitly approved
     * this exact job and draft. A fingerprint must be a lowercase/uppercase SHA-256 hex.
     */
    public static SubmissionAuthorizationTicket issue(boolean explicitUserApproval,
                                                     String jobIdentity,
                                                     String draftFingerprint,
                                                     long nowMillis,
                                                     long validityMillis) {
        String job = jobIdentity == null ? "" : jobIdentity.trim();
        String fingerprint = draftFingerprint == null ? "" : draftFingerprint.trim();
        if (!explicitUserApproval || job.isEmpty() || job.length() > 512
            || !isSha256(fingerprint) || nowMillis <= 0
            || validityMillis <= 0 || validityMillis > MAX_VALIDITY_MILLIS
            || nowMillis > Long.MAX_VALUE - validityMillis) {
            return null;
        }
        return new SubmissionAuthorizationTicket(job, fingerprint.toLowerCase(),
            nowMillis, nowMillis + validityMillis);
    }

    /**
     * Consumes approval for one exact job/draft pair.
     *
     * A mismatch does not consume approval, allowing the legitimate draft to be retried.
     * Observing expiry or a clock rollback permanently invalidates this ticket so a later
     * timestamp correction cannot revive stale authorization. Callers should supply a
     * monotonic elapsed-time value, not wall-clock time.
     */
    public synchronized boolean consume(String requestedJobIdentity,
                                        String requestedFingerprint,
                                        long nowMillis) {
        if (consumed || invalidated) return false;
        if (nowMillis < issuedAtMillis || nowMillis >= expiresAtMillis) {
            invalidated = true;
            return false;
        }
        String job = requestedJobIdentity == null ? "" : requestedJobIdentity.trim();
        String fingerprint = requestedFingerprint == null
            ? "" : requestedFingerprint.trim().toLowerCase();
        if (!constantTimeEquals(jobIdentity, job)
            || !constantTimeEquals(draftFingerprint, fingerprint)) return false;
        consumed = true;
        return true;
    }

    public long expiresAtMillis() {
        return expiresAtMillis;
    }

    public synchronized boolean isConsumed() {
        return consumed;
    }

    synchronized boolean isInvalidated() {
        return invalidated;
    }

    private static boolean isSha256(String value) {
        if (value.length() != 64) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')
                || (c >= 'A' && c <= 'F'))) return false;
        }
        return true;
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
            actual.getBytes(StandardCharsets.UTF_8));
    }
}
