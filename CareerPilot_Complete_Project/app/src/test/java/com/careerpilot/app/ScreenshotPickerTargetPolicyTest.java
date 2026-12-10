package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScreenshotPickerTargetPolicyTest {
    @Test public void globalImportMayCreateNewJobDraft() {
        assertTrue(ScreenshotPickerTargetPolicy.canProcess(false, ""));
    }

    @Test public void jobScopedImportRequiresRestoredStableJobId() {
        assertTrue(ScreenshotPickerTargetPolicy.canProcess(true, "job-A"));
        assertTrue(ScreenshotPickerTargetPolicy.canProcess(true, " job-A "));
        assertFalse(ScreenshotPickerTargetPolicy.canProcess(true, ""));
        assertFalse(ScreenshotPickerTargetPolicy.canProcess(true, "  "));
        assertFalse(ScreenshotPickerTargetPolicy.canProcess(true, null));
    }

    @Test public void missingJobTargetCannotFallBackToGlobalImport() {
        // A process-recreated job-details picker must never silently become a new Discover job.
        assertFalse(ScreenshotPickerTargetPolicy.canProcess(true, null));
    }
}
