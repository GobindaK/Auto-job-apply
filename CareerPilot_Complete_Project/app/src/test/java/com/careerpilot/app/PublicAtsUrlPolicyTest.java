package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class PublicAtsUrlPolicyTest {
    @Test public void acceptsPublishedGreenhouseJobBoardUrl() {
        assertTrue(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io/acme/jobs/123456?gh_src=share"));
    }

    @Test public void acceptsGlobalAndEuLeverPostingAndApplyUrls() {
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.lever.co/acme/12345678-1234-4234-9234-123456789abc"));
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.eu.lever.co/acme/12345678-1234-4234-9234-123456789abc/apply"));
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.lever.co/acme/shortid"));
    }

    @Test public void acceptsAshbyPostingAndApplicationUrls() {
        String id = "12345678-1234-4234-9234-123456789abc";
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/" + id));
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/" + id + "/"));
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/" + id + "/application"));
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/" + id + "/apply?source=share"));
    }

    @Test public void acceptsPublishedSmartRecruitersPostingUrls() {
        assertTrue(PublicAtsUrlPolicy.isSupported(
            "https://jobs.smartrecruiters.com/acme/12345678-senior-network-engineer"));
        assertTrue(PublicAtsUrlPolicy.isSupported(
            "https://careers.smartrecruiters.com/acme/12345678-senior-network-engineer/"));
        assertTrue(PublicAtsUrlPolicy.isSupported(
            "https://jobs.smartrecruiters.com/acme/12345678?source=share"));
        assertTrue(PublicAtsUrlPolicy.isSupported(
            "https://jobs.smartrecruiters.com/acme/12345678-1234-4234-9234-123456789abc-network-engineer"));
    }

    @Test public void rejectsMalformedSmartRecruitersPostingUrls() {
        assertFalse(PublicAtsUrlPolicy.isSupported("http://jobs.smartrecruiters.com/acme/123-job"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.smartrecruiters.com/acme/not-a-posting"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.smartrecruiters.com/acme/123-job/admin"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://evil.example/acme/123-job"));
    }

    @Test public void rejectsLinkedInNaukriAndUnknownHosts() {
        assertFalse(PublicAtsUrlPolicy.isSupported("https://www.linkedin.com/jobs/view/123"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://www.naukri.com/job-listings-test-123"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://example.com/acme/jobs/123"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/not-a-uuid"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/12345678-1234-0234-9234-123456789abc"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/12345678-1234-4234-1234-123456789abc"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc/admin"));
    }

    @Test public void rejectsUnsafeOrMalformedUrls() {
        assertFalse(PublicAtsUrlPolicy.isSupported("http://boards.greenhouse.io/acme/jobs/123"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://user:pass@boards.greenhouse.io/acme/jobs/123"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io:8443/acme/jobs/123"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io/acme%2Fother/jobs/123"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io/acme/jobs/123#fragment"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.lever.co/acme/not-valid!"));
    }

    @Test public void acceptsOneTrailingSlashButRejectsEmptyPathSegments() {
        assertTrue(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io/acme/jobs/123456/"));
        assertTrue(PublicAtsUrlPolicy.isSupported("https://jobs.lever.co/acme/shortid/"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io//acme/jobs/123456"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io/acme//jobs/123456"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://boards.greenhouse.io/acme/jobs/123456//"));
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.lever.co/acme//shortid"));
    }

    @Test public void rejectsOtherLeverPathSuffixes() {
        assertFalse(PublicAtsUrlPolicy.isSupported("https://jobs.lever.co/acme/12345678-1234-4234-9234-123456789abc/admin"));
    }
}
