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
        // Listing URL identity is intentionally not part of mirror synchronization:
        // distinct application records may use the same source posting URL.
        String sameOriginalUrl = "https://www.linkedin.com/jobs/view/123";
        assertFalse(sameOriginalUrl.isEmpty());
        assertFalse(JobRecordSyncPolicy.isSameRecord("application-A", "application-B"));
        assertTrue(JobRecordSyncPolicy.isSameRecord("application-A", "application-A"));
    }

    @Test public void missingIdsNeverCauseBroadSynchronization() {
        assertFalse(JobRecordSyncPolicy.isSameRecord("", ""));
        assertFalse(JobRecordSyncPolicy.isSameRecord(null, "job-A"));
        assertFalse(JobRecordSyncPolicy.isSameRecord("job-A", null));
        assertFalse(JobRecordSyncPolicy.isSameRecord("  ", " "));
    }
}
