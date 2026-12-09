package com.careerpilot.app;

/** Stable record identity for synchronizing persisted mirrors of one job. */
final class JobRecordSyncPolicy {
    private JobRecordSyncPolicy() { }

    static boolean isSameRecord(String sourceJobId, String candidateJobId) {
        if (sourceJobId == null || candidateJobId == null) return false;
        String source = sourceJobId.trim();
        String candidate = candidateJobId.trim();
        return !source.isEmpty() && source.equals(candidate);
    }
}
