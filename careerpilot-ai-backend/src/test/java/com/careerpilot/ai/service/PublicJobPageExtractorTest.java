package com.careerpilot.ai.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertThrows;

class PublicJobPageExtractorTest {
    private final PublicJobPageExtractor extractor = new PublicJobPageExtractor();

    @Test
    void rejectsNonJobDomains() {
        assertThrows(ResponseStatusException.class,
            () -> extractor.extract("https://example.com/jobs/view/123"));
    }

    @Test
    void rejectsSearchPages() {
        assertThrows(ResponseStatusException.class,
            () -> extractor.extract("https://www.linkedin.com/jobs/search/?keywords=java"));
    }

    @Test
    void rejectsHttpLinks() {
        assertThrows(ResponseStatusException.class,
            () -> extractor.extract("http://www.naukri.com/job-listings-engineer-123"));
    }

    @Test
    void rejectsUrlsWithCredentialsOrUnexpectedPort() {
        assertThrows(ResponseStatusException.class,
            () -> extractor.extract("https://user:pass@www.linkedin.com/jobs/view/123"));
        assertThrows(ResponseStatusException.class,
            () -> extractor.extract("https://www.linkedin.com:8443/jobs/view/123"));
    }
}
