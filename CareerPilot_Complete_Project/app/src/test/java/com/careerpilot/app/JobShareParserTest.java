package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class JobShareParserTest {
    @Test public void parsesLinkedInJobAndKeepsOriginalUrl() {
        String url = "https://www.linkedin.com/jobs/view/123456789/?trackingId=abc&refId=xyz";
        JobShareParser.ParsedJob job = JobShareParser.parse(
            "Senior C Developer\nCisco · Bengaluru\nRequired: C, Linux and TCP/IP\n" + url,
            "Senior C Developer | LinkedIn");
        assertNotNull(job);
        assertEquals("LinkedIn", job.source);
        assertEquals(url, job.url);
        assertEquals("Senior C Developer", job.title);
        assertEquals("Cisco", job.company);
        assertEquals("Bengaluru", job.location);
        assertTrue(job.description.contains("Required: C, Linux and TCP/IP"));
        assertFalse(job.description.contains("https://"));
    }

    @Test public void parsesNaukriJobListing() {
        String url = "https://www.naukri.com/job-listings-senior-network-engineer-12345";
        JobShareParser.ParsedJob job = JobShareParser.parse("Network Engineer\n3-5 years\n" + url, "");
        assertNotNull(job);
        assertEquals("Naukri", job.source);
        assertEquals(url, job.url);
        assertEquals("Network Engineer", job.title);
    }

    @Test public void unwrapsLinkedInSafetyRedirectToJob() {
        String target = "https%3A%2F%2Fwww.linkedin.com%2Fjobs%2Fview%2F123456789%2F";
        JobShareParser.ParsedJob job = JobShareParser.parse(
            "https://www.linkedin.com/safety/go?url=" + target, "Share");
        assertNotNull(job);
        assertEquals("https://www.linkedin.com/jobs/view/123456789/", job.url);
    }

    @Test public void convertsLinkedInSelectedJobSearchShareToCanonicalJobUrl() {
        JobShareParser.ParsedJob job = JobShareParser.parse(
            "https://www.linkedin.com/jobs/search/?currentJobId=123456789&f_TPR=r604800", "");
        assertNotNull(job);
        assertEquals("https://www.linkedin.com/jobs/view/123456789/", job.url);
    }

    @Test public void rejectsLookalikeDomains() {
        assertNull(JobShareParser.parse(
            "Senior Engineer\nhttps://linkedin.com.evil.example/jobs/view/123", ""));
    }

    @Test public void rejectsSearchPagesWithoutSelectedJobAndNonHttpsLinks() {
        assertNull(JobShareParser.parse("https://www.linkedin.com/jobs/search/?keywords=C", ""));
        assertNull(JobShareParser.parse("http://www.linkedin.com/jobs/view/123", ""));
    }

    @Test public void linkOnlyShareIsImportedWithoutInventingDescription() {
        JobShareParser.ParsedJob job = JobShareParser.parse(
            "https://www.linkedin.com/jobs/view/123", "Share");
        assertNotNull(job);
        assertEquals("Job opening", job.title);
        assertEquals("", job.company);
        assertEquals("", job.location);
        assertEquals("", job.description);
    }

    @Test public void canonicalKeyIgnoresTrackingParametersButKeepsJobIdentity() {
        String first = "https://www.linkedin.com/jobs/view/123456789/?trackingId=abc&refId=xyz&utm_source=email";
        String second = "https://linkedin.com/jobs/view/123456789";
        assertEquals(JobShareParser.canonicalKey(first), JobShareParser.canonicalKey(second));
        assertNotEquals(JobShareParser.canonicalKey(second),
            JobShareParser.canonicalKey("https://linkedin.com/jobs/view/987654321"));
    }

    @Test public void canonicalKeyRetainsMeaningfulNaukriQueryParameters() {
        String first = "https://www.naukri.com/job/engineer?jobId=123&utm_campaign=alert";
        String second = "https://naukri.com/job/engineer?jobId=456";
        assertNotEquals(JobShareParser.canonicalKey(first), JobShareParser.canonicalKey(second));
    }
}
