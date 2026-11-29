package com.careerpilot.ai.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalMiniLmEncoderIntegrationTest {
    @TempDir
    Path modelDirectory;

    @Test
    void loadsPinnedMiniLmOnnxModelAndComparesSentenceMeaning() {
        LocalMiniLmEncoder encoder = new LocalMiniLmEncoder(modelDirectory.toString());

        double related = encoder.similarity(
            "Java backend developer building Spring Boot REST services",
            "Backend software engineer developing Java APIs"
        );
        double unrelated = encoder.similarity(
            "Java backend developer building Spring Boot REST services",
            "A recipe for baking chocolate cake"
        );

        assertTrue(related >= 0.35, "Expected related software engineering descriptions to be semantically close");
        assertTrue(related > unrelated, "Expected related descriptions to score above unrelated text");
    }
}
