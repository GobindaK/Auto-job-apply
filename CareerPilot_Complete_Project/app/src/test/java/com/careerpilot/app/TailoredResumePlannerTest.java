package com.careerpilot.app;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class TailoredResumePlannerTest {
    private static final String JOB = "Requirements include C++, Linux, DPDK, TCP/IP and Docker. "
        + "The engineer will develop and maintain network software, debug production issues, "
        + "collaborate with teams and document technical changes.";

    @Test
    public void reportsOnlyTermsFoundInBothJobAndResume() {
        TailoredResumePlanner.Plan plan = TailoredResumePlanner.create(
            "Network Software Engineer", "Example Networks", JOB,
            "C++ and Linux developer. Experience with DPDK and socket programming."
        );

        assertEquals(3, plan.sharedTerms.size());
        assertTrue(plan.sharedTerms.contains("C++"));
        assertTrue(plan.sharedTerms.contains("Linux"));
        assertTrue(plan.sharedTerms.contains("DPDK"));
        assertFalse(plan.sharedTerms.contains("Docker"));
        assertFalse(plan.sharedTerms.contains("TCP/IP"));
    }

    @Test
    public void copiesExactSourceLinesAndRanksTheMostRelevantFirst() {
        String first = "Developed C++ services on Linux.";
        String second = "Built DPDK packet processing with C++ and Linux.";
        String resume = first + "\nCollaborated with QA teams.\n" + second;

        TailoredResumePlanner.Plan plan = TailoredResumePlanner.create("Network Engineer", "Example", JOB, resume);

        assertEquals(2, plan.sourceExcerpts.size());
        assertEquals(second, plan.sourceExcerpts.get(0));
        assertEquals(first, plan.sourceExcerpts.get(1));
        assertFalse(plan.sourceExcerpts.contains("Led a team of 20 engineers."));
    }

    @Test
    public void doesNotInventEvidenceWhenNoRecognizedTermsOverlap() {
        TailoredResumePlanner.Plan plan = TailoredResumePlanner.create(
            "Network Engineer", "Example", JOB,
            "Managed schedules, prepared reports and coordinated stakeholder meetings."
        );

        assertTrue(plan.sharedTerms.isEmpty());
        assertTrue(plan.sourceExcerpts.isEmpty());
    }

    @Test
    public void rejectsShortJobPreviewsAndMissingResumeText() {
        try {
            TailoredResumePlanner.create("Engineer", "Example", "Java and Linux required.", "Java developer with Linux.");
            fail("Short job previews must not be treated as complete requirements.");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("full job"));
        }

        try {
            TailoredResumePlanner.create("Engineer", "Example", JOB, "");
            fail("An empty resume must be rejected.");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("resume"));
        }
    }

    @Test
    public void excludesContactDetailsFromTheNewEvidenceIndex() {
        TailoredResumePlanner.Plan plan = TailoredResumePlanner.create(
            "Network Engineer", "Example", JOB,
            "Gobinda Karmakar | gobinda@example.com | +91 9876543210\n"
                + "C++ and Linux developer with DPDK experience."
        );

        assertEquals(1, plan.sourceExcerpts.size());
        assertEquals("C++ and Linux developer with DPDK experience.", plan.sourceExcerpts.get(0));
    }

    @Test
    public void returnsImmutableEvidenceLists() {
        TailoredResumePlanner.Plan plan = TailoredResumePlanner.create(
            "Network Engineer", "Example", JOB, "C++ and Linux developer with DPDK experience."
        );
        try {
            plan.sharedTerms.add("Java");
            fail("Evidence list must be immutable.");
        } catch (UnsupportedOperationException expected) {
            assertFalse(plan.sharedTerms.contains("Java"));
        }
    }
}
