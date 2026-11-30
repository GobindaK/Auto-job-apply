package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class SharedApplicationLinkParserTest {
    @Test public void extractsApplyNowAnchorAsUnverifiedCandidate() {
        String payload = "<a href=\"https://jobs.lever.co/acme/123\">Apply Now</a>";
        SharedApplicationLinkParser.Result result =
            SharedApplicationLinkParser.findCandidate(payload, "https://www.linkedin.com/jobs/view/123");
        assertNotNull(result);
        assertFalse(result.ambiguous);
        assertEquals("https://jobs.lever.co/acme/123", result.url);
        assertEquals("Apply Now", result.label);
    }

    @Test public void decodesHtmlEscapedQuerySeparators() {
        String payload = "<a href=\"https://careers.acme.com/apply?id=123&amp;source=share\">Apply now</a>";
        SharedApplicationLinkParser.Result result =
            SharedApplicationLinkParser.findCandidate(payload, "https://www.naukri.com/job/123");
        assertNotNull(result);
        assertEquals("https://careers.acme.com/apply?id=123&source=share", result.url);
    }

    @Test public void ignoresLinkedInAndNaukriLinksEvenWhenLabelledApply() {
        assertNull(SharedApplicationLinkParser.findCandidate(
            "<a href=\"https://www.linkedin.com/jobs/view/456\">Apply now</a>",
            "https://www.linkedin.com/jobs/view/123"));
        assertNull(SharedApplicationLinkParser.findCandidate(
            "<a href=\"https://www.naukri.com/job/456\">Apply</a>",
            "https://www.naukri.com/job/123"));
    }

    @Test public void rejectsShortenersRedirectWrappersAndUnsafeUrls() {
        String[] urls = {
            "http://careers.acme.com/apply",
            "https://user:pass@careers.acme.com/apply",
            "https://careers.acme.com:8443/apply",
            "https://bit.ly/abc",
            "https://careers.acme.com/apply?redirect=https%3A%2F%2Fevil.example",
            "https://localhost/apply",
            "https://127.0.0.1/apply"
        };
        for (String url : urls) {
            assertNull(url, SharedApplicationLinkParser.findCandidate(
                "<a href=\"" + url + "\">Apply now</a>",
                "https://www.linkedin.com/jobs/view/123"));
        }
    }

    @Test public void ignoresUnlabelledAndRelativeAnchors() {
        assertNull(SharedApplicationLinkParser.findCandidate(
            "<a href=\"https://careers.acme.com/jobs/123\">View details</a>",
            "https://www.linkedin.com/jobs/view/123"));
        assertNull(SharedApplicationLinkParser.findCandidate(
            "<a href=\"/apply/123\">Apply now</a>",
            "https://www.linkedin.com/jobs/view/123"));
    }

    @Test public void rejectsTheOriginalListingUrlAsAnApplyCandidate() {
        String listing = "https://www.linkedin.com/jobs/view/123";
        assertNull(SharedApplicationLinkParser.findCandidate(
            "<a href=\"" + listing + "\">Apply now</a>", listing));
    }

    @Test public void reportsAmbiguousApplyLinksInsteadOfGuessing() {
        String payload = "<a href=\"https://careers.acme.com/apply\">Apply now</a>"
            + "<a href=\"https://jobs.lever.co/acme/123\">Apply now</a>";
        SharedApplicationLinkParser.Result result =
            SharedApplicationLinkParser.findCandidate(payload, "https://www.linkedin.com/jobs/view/123");
        assertNotNull(result);
        assertTrue(result.ambiguous);
        assertEquals(2, result.matchCount);
        assertEquals("", result.url);
    }

    @Test public void prefersExplicitApplyActionOverGenericCareersLink() {
        String payload = "<a href=\"https://careers.acme.com\">Careers</a>"
            + "<a href=\"https://jobs.lever.co/acme/123\">Apply now</a>";
        SharedApplicationLinkParser.Result result =
            SharedApplicationLinkParser.findCandidate(payload, "https://www.linkedin.com/jobs/view/123");
        assertNotNull(result);
        assertFalse(result.ambiguous);
        assertEquals("https://jobs.lever.co/acme/123", result.url);
    }

    @Test public void parsesClearlyLabelledPlainTextLink() {
        String payload = "Senior Engineer at Acme\nApply now: https://jobs.lever.co/acme/123";
        SharedApplicationLinkParser.Result result =
            SharedApplicationLinkParser.findCandidate(payload, "https://www.naukri.com/job/123");
        assertNotNull(result);
        assertEquals("https://jobs.lever.co/acme/123", result.url);
    }

    @Test public void doesNotSelectWhenTopRankedLinksConflict() {
        String payload = "<a href=\"https://jobs.lever.co/acme/1\">Apply</a>"
            + "<a href=\"https://jobs.lever.co/acme/2\">Apply</a>";
        SharedApplicationLinkParser.Result result =
            SharedApplicationLinkParser.findCandidate(payload, "https://www.linkedin.com/jobs/view/123");
        assertNotNull(result);
        assertTrue(result.ambiguous);
    }
}
