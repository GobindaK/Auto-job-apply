package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class JobRecordSyncPolicyTest {
    @Test public void synchronizesOnlyCopiesWithTheSameStableJobId() {
        assertTrue(JobRecordSyncPolicy.isSameRecord("job-A", "job-A"));
        assertTrue(JobRecordSyncPolicy.isSameRecord(" job-A ", "job-A"));
        assertFalse(JobRecordSyncPolicy.isSameRecord("job-A", "job-B"));
    }

    @Test public void identicalListingUrlsDoNotMakeSeparateRecordsTheSame() {
        // URL identity is intentionally not part of this policy: a user may track
        // multiple applications/versions from one employer listing independently.
        assertFalse(JobRecordSyncPolicy.isSameRecord("record-1", "record-2"));
    }

    @Test public void missingIdsNeverCauseBroadSynchronization() {
        assertFalse(JobRecordSyncPolicy.isSameRecord("", ""));
        assertFalse(JobRecordSyncPolicy.isSameRecord(null, "job-A"));
        assertFalse(JobRecordSyncPolicy.isSameRecord("job-A", null));
        assertFalse(JobRecordSyncPolicy.isSameRecord("  ", " "));
    }

    @Test public void separateRecordsWithSameOriginalUrlNeverShareApplicationState() throws Exception {
        org.json.JSONObject jobA = new org.json.JSONObject()
            .put("jobId", "application-A")
            .put("url", "https://www.linkedin.com/jobs/view/123")
            .put("targetProfileId", "networking")
            .put("description", "PFCP and 5G core");
        org.json.JSONObject jobB = new org.json.JSONObject()
            .put("jobId", "application-B")
            .put("url", "https://www.linkedin.com/jobs/view/123")
            .put("targetProfileId", "linux")
            .put("description", "Linux kernel and drivers");
        assertFalse(JobRecordSyncPolicy.isSameRecord(jobA, jobB));
        assertFalse(JobRecordSyncPolicy.isSameRecord(jobA.optString("jobId"), jobB.optString("jobId")));
        assertEquals("networking", jobA.optString("targetProfileId"));
        assertEquals("linux", jobB.optString("targetProfileId"));
        assertEquals("PFCP and 5G core", jobA.optString("description"));
        assertEquals("Linux kernel and drivers", jobB.optString("description"));
    }

    @Test public void onlySavedAndImportedMirrorsWithSameIdAreSynchronized() throws Exception {
        org.json.JSONObject savedMirror = new org.json.JSONObject().put("jobId", "job-shared");
        org.json.JSONObject importedMirror = new org.json.JSONObject().put("jobId", "job-shared");
        org.json.JSONObject anotherApplication = new org.json.JSONObject().put("jobId", "job-other");
        assertTrue(JobRecordSyncPolicy.isSameRecord(savedMirror, importedMirror));
        assertFalse(JobRecordSyncPolicy.isSameRecord(savedMirror, anotherApplication));
        assertFalse(JobRecordSyncPolicy.isSameRecord(savedMirror, new org.json.JSONObject()));
    }
}
