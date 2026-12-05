package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class JobCardTitlePolicyTest {
    @Test
    public void titleUsesConsistentThreeLineVisualLimit() {
        assertEquals(3, JobCardTitlePolicy.maxVisibleLines(1.0f));
    }

    @Test
    public void visibleTitleLinesIncreaseForLargeAccessibilityText() {
        assertEquals(3, JobCardTitlePolicy.maxVisibleLines(1.0f));
        assertEquals(3, JobCardTitlePolicy.maxVisibleLines(1.29f));
        assertEquals(4, JobCardTitlePolicy.maxVisibleLines(1.3f));
        assertEquals(4, JobCardTitlePolicy.maxVisibleLines(1.99f));
        assertEquals(5, JobCardTitlePolicy.maxVisibleLines(2.0f));
        assertEquals(5, JobCardTitlePolicy.maxVisibleLines(3.0f));
        assertEquals(3, JobCardTitlePolicy.maxVisibleLines(Float.NaN));
        assertEquals(3, JobCardTitlePolicy.maxVisibleLines(Float.POSITIVE_INFINITY));
    }

    @Test
    public void accessibleTitleNormalizesWhitespaceWithoutLosingPunctuation() {
        assertEquals("Job title: Senior C++ Engineer — 5G Core",
            JobCardTitlePolicy.accessibilityDescription("  Senior C++ Engineer  —  5G Core  "));
    }

    @Test
    public void missingTitleUsesHelpfulFallback() {
        assertEquals("Job title: Job opening", JobCardTitlePolicy.accessibilityDescription("  "));
        assertEquals("Job title: Job opening", JobCardTitlePolicy.accessibilityDescription(null));
    }

    @Test
    public void pathologicalTitleIsBoundedByCodePoints() {
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < 300; i++) source.append("😀");
        String description = JobCardTitlePolicy.accessibilityDescription(source.toString());
        assertTrue(description.codePointCount(0, description.length()) <= 252);
        assertTrue(description.endsWith("…"));
    }
}
