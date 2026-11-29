package com.careerpilot.ai.service;

import com.careerpilot.ai.api.MatchRequest;
import com.careerpilot.ai.api.MatchResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class HybridMatchingEngineTest {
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
