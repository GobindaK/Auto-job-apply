package com.careerpilot.ai.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import static org.junit.jupiter.api.Assertions.*;

class PublicJobPageExtractorTest {
    @Test
    void acceptsOnlyDirectSupportedHttpsListingUrls() {
        assertDoesNotThrow(() -> PublicJobPageExtractor.validate("https://www.linkedin.com/jobs/view/123456/"));
        assertDoesNotThrow(() -> PublicJobPageExtractor.validate("https://www.naukri.com/job-listings-network-engineer-123"));
        assertDoesNotThrow(() -> PublicJobPageExtractor.validate("https://www.linkedin.com/jobs/view?id=123456"));
    }

    @Test
    void rejectsSearchPagesAndUnsupportedDomains() {
        assertThrows(ResponseStatusException.class, () -> PublicJobPageExtractor.validate("https://www.linkedin.com/jobs/search/?keywords=java"));
        assertThrows(ResponseStatusException.class, () -> PublicJobPageExtractor.validate("https://example.com/jobs/view/123"));
        assertThrows(ResponseStatusException.class, () -> PublicJobPageExtractor.validate("https://linkedin.com.evil.example/jobs/view/123"));
    }

    @Test
    void rejectsHttpCredentialsUnexpectedPortsAndOversizedUrls() {
        assertThrows(ResponseStatusException.class, () -> PublicJobPageExtractor.validate("http://www.naukri.com/job-listings-engineer-123"));
        assertThrows(ResponseStatusException.class, () -> PublicJobPageExtractor.validate("https://user:pass@www.linkedin.com/jobs/view/123"));
        assertThrows(ResponseStatusException.class, () -> PublicJobPageExtractor.validate("https://www.linkedin.com:8443/jobs/view/123"));
        assertThrows(ResponseStatusException.class, () -> PublicJobPageExtractor.validate("https://www.linkedin.com/jobs/view/" + "1".repeat(5000)));
    }

    @Test
    void extractsJobPostingFromJsonLdGraphAndNormalizesHtml() {
        String html = "<html><head><meta property='og:title' content='Fallback title'></head><body>"
            + "<script type='application/ld+json'>{\\"@graph\\":[{\\"@type\\":[\\"Thing\\",\\"JobPosting\\"],"
            + "\\"title\\":\\"Senior Network Engineer\\","
            + "\\"hiringOrganization\\":{\\"name\\":\\"Example Networks\\"},"
            + "\\"jobLocation\\":[{\\"address\\":{\\"addressLocality\\":\\"Bengaluru\\",\\"addressRegion\\":\\"Karnataka\\",\\"addressCountry\\":\\"India\\"}}],"
            + "\\"description\\":\\"<p>Build <b>network</b> software and maintain Linux systems. "
            + "Work with C, C++, TCP/IP, packet processing and distributed systems.</p>\\"}]}</script></body></html>";
        PublicJobPageExtractor.JobDetails details = PublicJobPageExtractor.parseHtml(
            html,URI.create("https://www.linkedin.com/jobs/view/123"),"LinkedIn");
        assertEquals("Senior Network Engineer",details.title());
        assertEquals("Example Networks",details.company());
        assertEquals("Bengaluru, Karnataka, India",details.location());
        assertTrue(details.description().contains("Build network software"));
        assertEquals("complete",details.status());
    }

    @Test
    void fallsBackToPublicOpenGraphAndMetaDescription() {
        String html = "<html><head>"
            + "<meta property='og:title' content='C Developer - Naukri.com'/>"
            + "<meta name='author' content='Example Ltd'/>"
            + "<meta name='description' content='Develop C networking software and Linux packet processing systems with TCP/IP and socket programming requirements.'/>"
            + "</head><body></body></html>";
        PublicJobPageExtractor.JobDetails details = PublicJobPageExtractor.parseHtml(
            html,URI.create("https://www.naukri.com/job-listings-c-developer-123"),"Naukri");
        assertEquals("C Developer",details.title());
        assertEquals("Example Ltd",details.company());
        assertTrue(details.description().contains("socket programming"));
    }

    @Test
    void doesNotInventDetailsWhenPageContainsNoJobMetadata() {
        PublicJobPageExtractor.JobDetails details = PublicJobPageExtractor.parseHtml(
            "<html><body><h1>Sign in</h1></body></html>",
            URI.create("https://www.linkedin.com/jobs/view/123"),"LinkedIn");
        assertEquals("unavailable",details.status());
        assertTrue(details.title().isEmpty());
        assertTrue(details.description().isEmpty());
    }
}
