package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class JobShareParserTest {
    @Test public void rejectsGenericBoardSharePhrasesAndFallsBackToPayloadTitle() {
        String payload = "Staff Network Engineer\\nAcme · Bengaluru\\n"
            + "Linux, C, packet processing\\nhttps://www.linkedin.com/jobs/view/123456789";
        String[] genericSubjects = {
            "Check out this job on LinkedIn", "View this role via Naukri",
            "Job shared on LinkedIn.com", "Opportunity posted from Naukri"
        };
        for (String subject : genericSubjects) {
            JobShareParser.ParsedJob job = JobShareParser.parse(payload, subject);
            assertNotNull(subject, job);
            assertEquals(subject, "Staff Network Engineer", job.title);
        }
    }

    @Test public void doesNotRejectActualRoleTitlesThatMentionBoardWords() {
        JobShareParser.ParsedJob job = JobShareParser.parse(
            "https://www.linkedin.com/jobs/view/123456789", "Naukri Integration Engineer");
        assertNotNull(job);
        assertEquals("Naukri Integration Engineer", job.title);
    }


    @Test public void ignoresAndroidShareSubjectBoilerplateAndUsesSharedJobTitle() {
        String payload = "Senior Protocol Engineer\nNiral Networks · Bengaluru\n"
            + "C, Linux, 5G Core\nhttps://www.linkedin.com/jobs/view/123456789";
        JobShareParser.ParsedJob linkedin = JobShareParser.parse(payload, "Job from LinkedIn");
        assertNotNull(linkedin);
        assertEquals("Senior Protocol Engineer", linkedin.title);
        assertEquals("Niral Networks", linkedin.company);
        assertEquals("Bengaluru", linkedin.location);

        JobShareParser.ParsedJob naukri = JobShareParser.parse(
            "Network Software Engineer\nAcme · Remote\nhttps://www.naukri.com/job-listings-network-123",
            "Shared job from Naukri");
        assertNotNull(naukri);
        assertEquals("Network Software Engineer", naukri.title);
    }

    @Test public void preservesRealTitlesContainingJobBoardNames() {
        JobShareParser.ParsedJob job = JobShareParser.parse(
            "https://www.linkedin.com/jobs/view/123456789", "LinkedIn Software Engineer");
        assertNotNull(job);
        assertEquals("LinkedIn Software Engineer", job.title);
    }

    @Test public void parsesHtmlSharePayloadLocallyAndPreservesTheListingUrl() {
        String url = "https://www.linkedin.com/jobs/view/123456789";
        String html = "<div><a href=\"" + url + "\">Senior Java Developer</a></div>"
            + "<p>Acme · Remote</p>"
            + "<p>Requirements: Java, Spring Boot &amp; SQL</p>";

        JobShareParser.ParsedJob job = JobShareParser.parse(html, "");

        assertNotNull(job);
        assertEquals(url, job.url);
        assertEquals("Senior Java Developer", job.title);
        assertEquals("Acme", job.company);
        assertEquals("Remote", job.location);
        assertTrue(job.description.contains("Requirements: Java, Spring Boot & SQL"));
    }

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

    @Test public void unwrapsLinkedInSafetyShareLocallyAndPreservesOriginalUrl() {
        String original = "https://www.linkedin.com/safety/go?url=https%3A%2F%2Fwww.linkedin.com%2Fjobs%2Fview%2F123456789%3FtrackingId%3Dabc";
        JobShareParser.ParsedJob job = JobShareParser.parse("Senior Engineer\n" + original, "");
        assertNotNull(job);
        assertEquals(original, job.url);
        assertEquals("https://www.linkedin.com/jobs/view/123456789?trackingId=abc", job.identityUrl);
        assertEquals(JobShareParser.identityKey(job.url, job.identityUrl, job.title, job.company),
            JobShareParser.identityKey("https://www.linkedin.com/jobs/view/123456789", "", job.title, job.company));
    }

    @Test public void normalizesLinkedInCurrentJobIdButKeepsSharedSearchUrl() {
        String original = "https://www.linkedin.com/jobs/search/?currentJobId=123456789&keywords=Java";
        JobShareParser.ParsedJob job = JobShareParser.parse("Java Engineer\n" + original, "");
        assertNotNull(job);
        assertEquals(original, job.url);
        assertEquals("https://www.linkedin.com/jobs/view/123456789/", job.identityUrl);
    }

    @Test public void rejectsUntrustedRedirectWrappersEvenWhenTheyContainLinkedInUrl() {
        assertNull(JobShareParser.parse(
            "https://evil.example/redirect?url=https%3A%2F%2Fwww.linkedin.com%2Fjobs%2Fview%2F123456789", ""));
    }

    @Test public void rejectsLinkedInSafetyWrapperWithLookalikeDestination() {
        assertNull(JobShareParser.parse(
            "https://www.linkedin.com/safety/go?url=https%3A%2F%2Flinkedin.com.evil.example%2Fjobs%2Fview%2F123456789", ""));
    }

    @Test public void rejectsLookalikeDomains() {
        assertNull(JobShareParser.parse(
            "Senior Engineer\nhttps://linkedin.com.evil.example/jobs/view/123", ""));
    }

    @Test public void rejectsUnexpectedHttpsPorts() {
        assertNull(JobShareParser.parse("https://www.linkedin.com:8443/jobs/view/123", ""));
    }

    @Test public void decodesHtmlEscapedQuerySeparatorsInSharedLink() {
        String html = "<a href=\"https://www.linkedin.com/jobs/view/123?trackingId=a&amp;refId=b\">Engineer</a>";
        JobShareParser.ParsedJob job = JobShareParser.parse(html, "");
        assertNotNull(job);
        assertEquals("https://www.linkedin.com/jobs/view/123?trackingId=a&refId=b", job.url);
    }

    @Test public void rejectsSearchPagesAndNonHttpsLinks() {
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

    @Test public void identityKeyFallsBackToCompanyAndTitleForManualJobs() {
        assertEquals(JobShareParser.identityKey("", "Backend Engineer", "Acme, Inc."),
            JobShareParser.identityKey("", "Backend Engineer", "ACME INC"));
        assertNotEquals(JobShareParser.identityKey("", "Backend Engineer", "Acme, Inc."),
            JobShareParser.identityKey("", "Backend Engineer", "Other Company"));
    }

    @Test public void identityKeyPrefersCanonicalUrlWhenAvailable() {
        assertEquals(
            JobShareParser.identityKey("https://www.linkedin.com/jobs/view/123?trackingId=x", "Engineer", "Acme"),
            JobShareParser.identityKey("https://linkedin.com/jobs/view/123", "Different title", "Different company"));
    }

    @Test public void canonicalKeyRetainsMeaningfulNaukriQueryParameters() {
        String first = "https://www.naukri.com/job/engineer?jobId=123&utm_campaign=alert";
        String second = "https://naukri.com/job/engineer?jobId=456";
        assertNotEquals(JobShareParser.canonicalKey(first), JobShareParser.canonicalKey(second));
    }

    @Test public void identityUrlForResolvesKnownLinkedInShareWrapperLocally() {
        String wrapper = "https://www.linkedin.com/safety/go?url=https%3A%2F%2Fwww.linkedin.com%2Fjobs%2Fview%2F123456789%3FtrackingId%3Dabc";
        assertEquals("https://www.linkedin.com/jobs/view/123456789?trackingId=abc",
            JobShareParser.identityUrlFor(wrapper));
    }

    @Test public void identityUrlForResolvesSelectedJobAndRejectsUntrustedWrappers() {
        assertEquals("https://www.linkedin.com/jobs/view/123456789/",
            JobShareParser.identityUrlFor("https://www.linkedin.com/jobs/search/?currentJobId=123456789"));
        assertEquals("", JobShareParser.identityUrlFor(
            "https://evil.example/redirect?url=https%3A%2F%2Fwww.linkedin.com%2Fjobs%2Fview%2F123456789"));
        assertEquals("", JobShareParser.identityUrlFor(
            "https://www.linkedin.com/safety/go?url=https%3A%2F%2Flinkedin.com.evil.example%2Fjobs%2Fview%2F123456789"));
    }


    @Test public void rejectsEncodedSeparatorsAndAmbiguousRawPaths() {
        assertEquals("", JobShareParser.identityUrlFor(
            "https://www.linkedin.com/jobs%2Fview%2F123456789"));
        assertEquals("", JobShareParser.identityUrlFor(
            "https://www.linkedin.com/jobs/view%2F123456789"));
        assertEquals("", JobShareParser.identityUrlFor(
            "https://www.linkedin.com/jobs/view/123456789%2f..%2f999999999"));
        assertEquals("", JobShareParser.identityUrlFor(
            "https://www.naukri.com/job-listings-network-engineer%2fadmin-123"));
        assertEquals("", JobShareParser.identityUrlFor(
            "https://www.naukri.com/job-listings-network-engineer-123//apply"));
        assertEquals("", JobShareParser.identityUrlFor(
            "https://www.linkedin.com/safety/go?url=https%3A%2F%2Fwww.linkedin.com%2Fjobs%252Fview%252F123456789"));
    }

    @Test public void encodedQueryValuesRemainAllowedWhenRawJobPathIsValid() {
        assertEquals("https://www.linkedin.com/jobs/view/123456789?trackingId=abc%2Fdef",
            JobShareParser.identityUrlFor(
                "https://www.linkedin.com/jobs/view/123456789?trackingId=abc%2Fdef"));
    }

    @Test public void canonicalKeyTreatsSupportedMobileAndRegionalHostsAsSameListing() {
        String linkedin = "https://www.linkedin.com/jobs/view/123456789?trackingId=mail";
        assertEquals(JobShareParser.canonicalKey(linkedin),
            JobShareParser.canonicalKey("https://m.linkedin.com/jobs/view/123456789?trackingId=mail"));
        assertEquals(JobShareParser.canonicalKey(linkedin),
            JobShareParser.canonicalKey("https://in.linkedin.com/jobs/view/123456789?trackingId=mail"));

        String naukri = "https://www.naukri.com/job-listings-network-engineer-123";
        assertEquals(JobShareParser.canonicalKey(naukri),
            JobShareParser.canonicalKey("https://m.naukri.com/job-listings-network-engineer-123"));
    }

    @Test public void canonicalHostNormalizationDoesNotCollapseDifferentJobIds() {
        assertNotEquals(JobShareParser.canonicalKey("https://m.linkedin.com/jobs/view/123"),
            JobShareParser.canonicalKey("https://www.linkedin.com/jobs/view/456"));
    }

    @Test public void acceptsSupportedSchemeLessLinkedInShareAndAddsHttps() {
        String shared = "Senior Network Engineer\nwww.linkedin.com/jobs/view/123456789?trackingId=mail";
        JobShareParser.ParsedJob job = JobShareParser.parse(shared, "");
        assertNotNull(job);
        assertEquals("https://www.linkedin.com/jobs/view/123456789?trackingId=mail", job.url);
        assertEquals(JobShareParser.canonicalKey(job.url),
            JobShareParser.canonicalKey("https://m.linkedin.com/jobs/view/123456789?trackingId=mail"));
    }

    @Test public void acceptsSchemeLessMobileNaukriButRejectsLookalikeHost() {
        JobShareParser.ParsedJob naukri = JobShareParser.parse(
            "Java Developer\nm.naukri.com/job-listings-java-developer-123", "");
        assertNotNull(naukri);
        assertEquals("https://m.naukri.com/job-listings-java-developer-123", naukri.url);
        assertNull(JobShareParser.parse(
            "Engineer\nlinkedin.com.evil.example/jobs/view/123456789", ""));
    }
    @Test public void canonicalKeyDecodesTrackingParameterNamesBeforeFiltering() {
        String ordinary = "https://www.linkedin.com/jobs/view/123456789?trackingId=abc&utm_source=email&trk=share";
        String encoded = "https://m.linkedin.com/jobs/view/123456789?%74rackingId=other&utm%5Fsource=feed&TRK=mail";
        assertEquals(JobShareParser.canonicalKey(ordinary), JobShareParser.canonicalKey(encoded));
    }

    @Test public void canonicalKeyKeepsMeaningfulEncodedQueryKeys() {
        String first = "https://www.naukri.com/job/engineer?jobId=123&utm_source=alert";
        String second = "https://www.naukri.com/job/engineer?jobId=456&utm%5Fsource=share";
        assertNotEquals(JobShareParser.canonicalKey(first), JobShareParser.canonicalKey(second));
    }


    @Test public void parsesCrOnlyAndroidShareLineSeparators() {
        String shared = "Senior Network Engineer\rCisco · Bengaluru\r"
            + "Required: C, Linux and TCP/IP\r"
            + "https://www.linkedin.com/jobs/view/123456789";
        JobShareParser.ParsedJob job = JobShareParser.parse(shared, "");
        assertNotNull(job);
        assertEquals("Senior Network Engineer", job.title);
        assertEquals("Cisco", job.company);
        assertEquals("Bengaluru", job.location);
        assertTrue(job.description.contains("Required: C, Linux and TCP/IP"));
    }
}
