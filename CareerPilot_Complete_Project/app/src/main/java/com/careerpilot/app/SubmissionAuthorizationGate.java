package com.careerpilot.app;

/**
 * Composes the existing fail-closed auto-apply policy with the per-job,
 * exact-draft, single-use approval ticket.
 *
 * This gate authorizes a caller to attempt a supported submission; it does not
 * perform a network request or prove that an employer accepted an application.
 * Call it immediately before an approved adapter's irreversible submit action.
 */
public final class SubmissionAuthorizationGate {
    public enum Result {
        POLICY_DENIED,
        INVALID_OR_EXPIRED_AUTHORIZATION,
        AUTHORIZED
    }

    private SubmissionAuthorizationGate() { }

    public static Result authorize(boolean userOptedIn,
                                  boolean officialIntegrationAvailable,
                                  boolean verifiedEmployerRoute,
                                  boolean completeDraft,
                                  boolean recommended,
                                  int score,
                                  String approvedFingerprint,
                                  String currentFingerprint,
                                  SubmissionAuthorizationTicket ticket,
                                  String jobIdentity,
                                  long nowMillis) {
        if (!AutoApplyPolicy.maySubmit(userOptedIn, officialIntegrationAvailable,
                verifiedEmployerRoute, completeDraft, recommended, score,
                approvedFingerprint, currentFingerprint)) {
            return Result.POLICY_DENIED;
        }
        if (ticket == null || jobIdentity == null || jobIdentity.trim().isEmpty()
                || currentFingerprint == null || currentFingerprint.trim().isEmpty()
                || !ticket.consume(jobIdentity, currentFingerprint, nowMillis)) {
            return Result.INVALID_OR_EXPIRED_AUTHORIZATION;
        }
        return Result.AUTHORIZED;
    }
}
