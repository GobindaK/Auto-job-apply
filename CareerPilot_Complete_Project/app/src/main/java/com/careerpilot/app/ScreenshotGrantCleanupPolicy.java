package com.careerpilot.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Determines which persisted Android URI grants are safe to release after a job edit. */
final class ScreenshotGrantCleanupPolicy {
    private ScreenshotGrantCleanupPolicy() { }

    static List<String> unreferencedUris(Iterable<String> candidates, Set<String> retained) {
        LinkedHashSet<String> release = new LinkedHashSet<>();
        if (candidates == null) return new ArrayList<>();
        for (String value : candidates) {
            if (value == null || value.trim().isEmpty()) continue;
            String uri = value.trim();
            if (retained == null || !retained.contains(uri)) release.add(uri);
        }
        return new ArrayList<>(release);
    }
}
