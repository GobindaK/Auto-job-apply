package com.careerpilot.app;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import static org.junit.Assert.*;

public class ScreenshotGrantCleanupPolicyTest {
    @Test public void releasesOnlyUrisNoLongerReferencedByAnyJob() {
        assertEquals(Arrays.asList("content://new", "content://removed"),
            ScreenshotGrantCleanupPolicy.unreferencedUris(
                Arrays.asList("content://new", "content://kept", "content://removed", "content://new", " "),
                new HashSet<>(Collections.singletonList("content://kept"))));
    }

    @Test public void nullCandidatesAndNullEntriesAreSafe() {
        assertTrue(ScreenshotGrantCleanupPolicy.unreferencedUris(null, Collections.emptySet()).isEmpty());
        assertTrue(ScreenshotGrantCleanupPolicy.unreferencedUris(Arrays.asList(null, "", "  "),
            Collections.emptySet()).isEmpty());
    }

    @Test public void emptyRetainedSetReleasesCandidates() {
        assertEquals(Collections.singletonList("content://orphan"),
            ScreenshotGrantCleanupPolicy.unreferencedUris(
                Collections.singletonList("content://orphan"), Collections.emptySet()));
    }
}
