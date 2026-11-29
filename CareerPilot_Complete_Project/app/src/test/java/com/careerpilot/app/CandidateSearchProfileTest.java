package com.careerpilot.app;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class CandidateSearchProfileTest {
    @Test public void extractsSkillsWithoutSubstringFalsePositives() {
        List<String> skills = CandidateSearchProfile.extractResumeSkills(
            "CareerPilot developer using JavaScript, TypeScript, NoSQL and digital products."
        );
        assertTrue(skills.contains("JavaScript"));
        assertTrue(skills.contains("TypeScript"));
        assertFalse(skills.contains("Java"));
        assertFalse(skills.contains("SQL"));
        assertFalse(skills.contains("Git"));
        assertFalse(skills.contains("C"));
    }

    @Test public void distinguishesCFromCppAndFindsNetworkingSkills() {
        List<String> cppOnly = CandidateSearchProfile.extractResumeSkills("C++ developer on Linux with DPDK.");
        assertTrue(cppOnly.contains("C++"));
        assertFalse(cppOnly.contains("C"));

        List<String> both = CandidateSearchProfile.extractResumeSkills(
            "C programming and C++ development with TCP/IP, DPDK and 5G Core."
        );
        assertTrue(both.contains("C"));
        assertTrue(both.contains("C++"));
        assertTrue(both.contains("TCP/IP"));
        assertTrue(both.contains("DPDK"));
        assertTrue(both.contains("5G Core"));
    }

    @Test public void combinesSavedSkillsAndResumeSkillsIntoSearchTerms() {
        assertEquals("Backend Developer Java SQL Python Docker",
            CandidateSearchProfile.searchQuery("Backend Developer", "Java, SQL", "Python and Docker"));
    }

    @Test public void infersSearchRoleFromResumeWhenProfileRoleIsBlank() {
        assertEquals("Network Software Engineer TCP/IP DPDK 5G Core Linux",
            CandidateSearchProfile.searchQuery("", "", "DPDK, Linux, TCP/IP and 5G Core"));
    }

    @Test public void usesResumeInferredRoleForAiMatchingWhenNoTargetRoleIsSaved() {
        assertEquals("Network Software Engineer",
            CandidateSearchProfile.inferredRole("", "C++, DPDK, Linux and TCP/IP"));
        assertEquals("Frontend Developer",
            CandidateSearchProfile.inferredRole("", "JavaScript, TypeScript and React"));
    }

    @Test public void doesNotInferJavaRoleFromJavaScript() {
        assertEquals("Frontend Developer JavaScript TypeScript React",
            CandidateSearchProfile.searchQuery("", "", "JavaScript, TypeScript and React"));
    }

    @Test public void providesNeutralFallbackForAnEmptyStudentProfile() {
        assertEquals("Software Engineer",
            CandidateSearchProfile.searchQuery("", "", ""));
    }
}
