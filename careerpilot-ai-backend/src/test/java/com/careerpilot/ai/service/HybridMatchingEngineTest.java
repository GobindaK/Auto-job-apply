package com.careerpilot.ai.service;

import com.careerpilot.ai.api.MatchRequest;
import com.careerpilot.ai.api.MatchResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class HybridMatchingEngineTest {
    @Test
    void usesSkillsFromSelectedTargetProfileWithoutDuplicatingTheResume() {
        LocalMiniLmEncoder encoder = mock(LocalMiniLmEncoder.class);
        when(encoder.similarity(anyString(), anyString())).thenReturn(0.80);
        HybridMatchingEngine engine = new HybridMatchingEngine(encoder);
        MatchRequest request = new MatchRequest(
            "C developer with Linux experience.", "5G Protocol Engineer", null, "3 years", null,
            "5G Core Developer", null, null, "PFCP, GTP, DHCP, UPF and Linux required.",
            "PFCP, GTP, DHCP, UPF"
        );
        MatchResponse response = engine.match(request);
        assertTrue(response.matchedSkills().contains("5G Core"));
        assertTrue(response.matchedSkills().contains("DHCP"));
        assertTrue(response.reasons().stream().anyMatch(reason -> reason.contains("selected job target profile")));
    }

    @Test
    void doesNotTreatSubstringsInsideJavaScriptNoSqlOrDigitalAsSkills() {
        LocalMiniLmEncoder encoder = mock(LocalMiniLmEncoder.class);
        when(encoder.similarity(anyString(), anyString())).thenReturn(0.90);
        HybridMatchingEngine engine = new HybridMatchingEngine(encoder);

        MatchRequest request = new MatchRequest(
            "JavaScript developer using NoSQL databases and digital product tools.",
            "Web Developer", null, "3 years", null, "Web Developer",
            null, null, "JavaScript, NoSQL and digital product experience."
        );

        MatchResponse response = engine.match(request);

        assertFalse(response.matchedSkills().contains("Java"));
        assertFalse(response.matchedSkills().contains("SQL"));
        assertFalse(response.matchedSkills().contains("Git"));
        assertTrue(response.matchedSkills().isEmpty());
    }

    @Test
    void doesNotRecommendWhenJobDescriptionHasNoRecognizedRequirementsEvenAboveSeventy() {
        LocalMiniLmEncoder encoder = mock(LocalMiniLmEncoder.class);
        when(encoder.similarity(anyString(), anyString())).thenReturn(0.95);
        HybridMatchingEngine engine = new HybridMatchingEngine(encoder);

        MatchRequest request = new MatchRequest(
            "Project Manager with 5 years leading teams and delivering projects.",
            "Project Manager", null, "5 years", null, "Project Manager",
            null, null, "Coordinate stakeholders, budgets, timelines and project delivery."
        );

        MatchResponse response = engine.match(request);

        assertTrue(response.score() >= 70);
        assertFalse(response.recommended());
        assertTrue(response.summary().contains("Not enough recognized job requirements"));
    }

    @Test
    void identifiesCAndCppWithoutConfusingCppForC() {
        LocalMiniLmEncoder encoder = mock(LocalMiniLmEncoder.class);
        when(encoder.similarity(anyString(), anyString())).thenReturn(0.80);
        HybridMatchingEngine engine = new HybridMatchingEngine(encoder);

        MatchRequest cppOnly = new MatchRequest(
            "C++ developer with Linux experience.", "C++ Developer", null, "2 years",
            null, "C++ Developer", null, null, "C++ and Linux required."
        );
        MatchResponse cppResponse = engine.match(cppOnly);
        assertTrue(cppResponse.matchedSkills().contains("C++"));
        assertFalse(cppResponse.matchedSkills().contains("C"));

        MatchRequest both = new MatchRequest(
            "C programming and C++ developer with Linux experience.", "Network Developer",
            null, "2 years", null, "C/C++ Developer", null, null,
            "C programming, C++ and Linux required."
        );
        MatchResponse bothResponse = engine.match(both);
        assertTrue(bothResponse.matchedSkills().contains("C"));
        assertTrue(bothResponse.matchedSkills().contains("C++"));
    }

    @Test
    void combinesSkillSemanticRoleAndExperienceSignalsWithoutChangingResponseContract() {
        LocalMiniLmEncoder encoder = mock(LocalMiniLmEncoder.class);
        when(encoder.similarity(anyString(), anyString())).thenReturn(0.82);
        HybridMatchingEngine engine = new HybridMatchingEngine(encoder);

        MatchRequest request = new MatchRequest(
            "Senior network software engineer with 4 years of experience in C++, Linux, TCP/IP, socket programming and DPDK.",
            "Network Software Engineer", "Bengaluru", "4 years", null,
            "Senior C++ Network Engineer", "Example", "Bengaluru",
            "Requirements: C++, Linux, TCP/IP, socket programming, DPDK and minimum 3 years of experience."
        );

        MatchResponse response = engine.match(request);

        assertTrue(response.score() >= 70);
        assertTrue(response.recommended());
        assertTrue(response.matchedSkills().contains("C++"));
        assertTrue(response.matchedSkills().contains("Linux"));
        assertTrue(response.matchedSkills().contains("Socket Programming"));
        assertTrue(response.missingSkills().isEmpty());
        assertEquals(3, response.reasons().size());
        verify(encoder, times(1)).similarity(anyString(), anyString());
    }

    @Test
    void fallsBackLocallyWhenEmbeddingModelCannotLoad() {
        LocalMiniLmEncoder encoder = mock(LocalMiniLmEncoder.class);
        when(encoder.similarity(anyString(), anyString())).thenThrow(new IllegalStateException("model missing"));
        HybridMatchingEngine engine = new HybridMatchingEngine(encoder);

        MatchRequest request = new MatchRequest(
            "Java developer with Spring Boot and REST API experience.",
            "Java Developer", null, "2 years", null, "Java Backend Developer",
            null, null, "Java, Spring Boot, REST API and 2 years of experience required."
        );

        MatchResponse response = engine.match(request);

        assertTrue(response.score() >= 0 && response.score() <= 100);
        assertTrue(response.reasons().stream().anyMatch(reason -> reason.contains("lexical fallback")));
        assertFalse(response.matchedSkills().isEmpty());
    }

    @Test
    void marksRequiredSkillsMissingWhenNotFoundInResume() {
        LocalMiniLmEncoder encoder = mock(LocalMiniLmEncoder.class);
        when(encoder.similarity(anyString(), anyString())).thenReturn(0.5);
        HybridMatchingEngine engine = new HybridMatchingEngine(encoder);

        MatchRequest request = new MatchRequest(
            "Java developer with Spring Boot experience.",
            "Java Developer", null, "2 years", null, "Java Backend Developer",
            null, null, "Java, Spring Boot, Kubernetes and Docker required."
        );

        MatchResponse response = engine.match(request);

        assertTrue(response.missingSkills().contains("Kubernetes"));
        assertTrue(response.missingSkills().contains("Docker"));
        assertFalse(response.resumeImprovements().isEmpty());
    }
}
