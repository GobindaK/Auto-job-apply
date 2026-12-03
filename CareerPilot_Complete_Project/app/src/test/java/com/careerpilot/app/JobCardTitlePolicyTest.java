package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class JobCardTitlePolicyTest {
    @Test
    public void titleUsesConsistentThreeLineVisualLimit() {
        assertEquals(3, JobCardTitlePolicy.maxVisibleLines());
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
