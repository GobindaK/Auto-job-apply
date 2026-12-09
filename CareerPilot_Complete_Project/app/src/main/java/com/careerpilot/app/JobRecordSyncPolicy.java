package com.careerpilot.app;

import org.json.JSONObject;

/** Stable record identity for synchronizing persisted mirrors of one job. */
final class JobRecordSyncPolicy {
    private JobRecordSyncPolicy() { }

    static boolean isSameRecord(JSONObject source, JSONObject candidate) {
        return source != null && candidate != null
            && isSameRecord(source.optString("jobId", ""), candidate.optString("jobId", ""));
    }

    static boolean isSameRecord(String sourceJobId, String candidateJobId) {
        if (sourceJobId == null || candidateJobId == null) return false;
        String source = sourceJobId.trim();
        String candidate = candidateJobId.trim();
        return !source.isEmpty() && source.equals(candidate);
    }
}
