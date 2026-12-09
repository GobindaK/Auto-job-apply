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
}
