package com.careerpilot.ai.service;

import com.careerpilot.ai.api.JobResolveResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PublicAtsJobResolverTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void greenhouseUrlMapsToOfficialPublicJobBoardApi() {
        PublicAtsJobResolver.Target target = PublicAtsJobResolver.targetFor(
            "https://boards.greenhouse.io/acme/jobs/123456?gh_src=share");
        assertNotNull(target);
        assertEquals(PublicAtsJobResolver.Provider.GREENHOUSE, target.provider());
        assertEquals("boards-api.greenhouse.io", target.apiUri().getHost());
        assertEquals("/v1/boards/acme/jobs/123456", target.apiUri().getPath());
        assertEquals("questions=true", target.apiUri().getQuery());
    }

    @Test
    void leverGlobalAndEuUrlsMapToTheirMatchingPublicApiHosts() {
        PublicAtsJobResolver.Target global = PublicAtsJobResolver.targetFor(
            "https://jobs.lever.co/acme/12345678-1234-4234-9234-123456789abc");
        PublicAtsJobResolver.Target eu = PublicAtsJobResolver.targetFor(
            "https://jobs.eu.lever.co/acme/12345678-1234-4234-9234-123456789abc/apply");
        assertNotNull(global);
        assertNotNull(eu);
        assertEquals("api.lever.co", global.apiUri().getHost());
        assertEquals("api.eu.lever.co", eu.apiUri().getHost());
        assertEquals("mode=json", eu.apiUri().getQuery());
    }

    @Test
    void ashbyUrlMapsToOfficialPublicJobBoardApi() {
        PublicAtsJobResolver.Target target = PublicAtsJobResolver.targetFor(
            "https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc/");
        assertNotNull(target);
        assertEquals(PublicAtsJobResolver.Provider.ASHBY, target.provider());
        assertEquals("acme", target.boardOrSite());
        assertEquals("12345678-1234-4234-9234-123456789abc", target.jobId());
        assertEquals("api.ashbyhq.com", target.apiUri().getHost());
        assertEquals("/posting-api/job-board/acme", target.apiUri().getPath());
        assertNull(target.apiUri().getQuery());
    }

    @Test
    void smartRecruitersUrlsMapToTheFixedPublicPostingEndpoint() {
        PublicAtsJobResolver.Target jobs = PublicAtsJobResolver.targetFor(
            "https://jobs.smartrecruiters.com/acme/12345678-senior-network-engineer?source=share");
        PublicAtsJobResolver.Target careers = PublicAtsJobResolver.targetFor(
            "https://careers.smartrecruiters.com/acme/12345678-senior-network-engineer/");
        assertNotNull(jobs);
        assertNotNull(careers);
        assertEquals(PublicAtsJobResolver.Provider.SMARTRECRUITERS, jobs.provider());
        assertEquals("acme", jobs.boardOrSite());
        assertEquals("12345678", jobs.jobId());
        assertEquals("api.smartrecruiters.com", jobs.apiUri().getHost());
        assertEquals("/v1/companies/acme/postings/12345678", jobs.apiUri().getPath());
        assertEquals(PublicAtsJobResolver.Provider.SMARTRECRUITERS, careers.provider());
        PublicAtsJobResolver.Target uuid = PublicAtsJobResolver.targetFor(
            "https://jobs.smartrecruiters.com/acme/12345678-1234-4234-9234-123456789abc-network-engineer");
        assertNotNull(uuid);
        assertEquals("12345678-1234-4234-9234-123456789abc", uuid.jobId());
        assertEquals("/v1/companies/acme/postings/12345678-1234-4234-9234-123456789abc",
            uuid.apiUri().getPath());
    }

    @Test
    void mapsSmartRecruitersPublishedDetailsAndSamePostingApplyUrl() {
        String json = """
            {
              "id":"12345678",
              "name":"Senior Network Engineer",
              "company":{"identifier":"acme","name":"Acme Networks"},
              "location":{"city":"Bengaluru","region":"Karnataka","country":"IN","remote":false},
              "postingUrl":"https://jobs.smartrecruiters.com/acme/12345678-senior-network-engineer",
              "applyUrl":"https://jobs.smartrecruiters.com/acme/12345678-senior-network-engineer?oga=true",
              "active":true,
              "jobAd":{"sections":{
                "jobDescription":{"title":"Job Description","text":"Build and maintain C++ networking services for Linux systems. Work with TCP/IP, packet processing and production debugging."},
                "qualifications":{"title":"Qualifications","text":"Experience with Linux, C++ and network protocols is required."},
                "additionalInformation":{"title":"Additional Information","text":"The role works with a distributed engineering team."}
              }}
            }
            """;
        JobResolveResponse result = new PublicAtsJobResolver(mapper, respondingClient(200, json))
            .resolve("https://jobs.smartrecruiters.com/acme/12345678-senior-network-engineer");
        assertEquals("complete", result.status());
        assertEquals("SMARTRECRUITERS", result.provider());
        assertEquals("Senior Network Engineer", result.title());
        assertEquals("Acme Networks", result.company());
        assertEquals("Bengaluru, Karnataka, IN", result.location());
        assertTrue(result.description().contains("C++ networking services"));
        assertTrue(result.description().contains("Qualifications"));
        assertTrue(result.applyUrlCandidate().contains("oga=true"));
        assertTrue(result.questions().isEmpty());
    }

    @Test
    void acceptsUuidLookupWhenOfficialResponseAlsoSuppliesNumericPostingUrl() {
        String uuid = "12345678-1234-4234-9234-123456789abc";
        String json = """
            {
              "id":"12345678",
              "uuid":"12345678-1234-4234-9234-123456789abc",
              "name":"Senior Network Engineer",
              "company":{"identifier":"acme","name":"Acme Networks"},
              "postingUrl":"https://jobs.smartrecruiters.com/acme/12345678-network-engineer",
              "applyUrl":"https://jobs.smartrecruiters.com/acme/12345678-network-engineer?apply=true",
              "active":true,
              "jobAd":{"sections":{"jobDescription":{"text":"Build and maintain network services for Linux systems with TCP/IP and C++. Troubleshoot production packet-processing incidents across distributed systems."}}}
            }
            """;
        JobResolveResponse result = new PublicAtsJobResolver(mapper, respondingClient(200, json))
            .resolve("https://jobs.smartrecruiters.com/acme/" + uuid + "-network-engineer");
        assertEquals("complete", result.status());
        assertTrue(result.applyUrlCandidate().contains("apply=true"));
    }

    @Test
    void rejectsSmartRecruitersPostingOrCompanyMismatchAndInactiveJobs() {
        String wrongId = """
            {"id":"999","company":{"identifier":"acme"},"name":"Other role"}
            """;
        String wrongCompany = """
            {"id":"12345678","company":{"identifier":"other"},"name":"Other company role"}
            """;
        String inactive = """
            {"id":"12345678","company":{"identifier":"acme"},"name":"Closed role","active":false}
            """;
        String url = "https://jobs.smartrecruiters.com/acme/12345678-network-engineer";
        assertEquals("unavailable", new PublicAtsJobResolver(mapper, respondingClient(200, wrongId)).resolve(url).status());
        assertEquals("unavailable", new PublicAtsJobResolver(mapper, respondingClient(200, wrongCompany)).resolve(url).status());
        assertEquals("not_found", new PublicAtsJobResolver(mapper, respondingClient(200, inactive)).resolve(url).status());
    }

    @Test
    void rejectsUnsafeSmartRecruitersPathsAndUntrustedHosts() {
        assertNull(PublicAtsJobResolver.targetFor("http://jobs.smartrecruiters.com/acme/123-job"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.smartrecruiters.com/acme/not-a-posting"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.smartrecruiters.com/acme/123-job/admin"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.smartrecruiters.com/acme%2fother/123-job"));
        assertNull(PublicAtsJobResolver.targetFor("https://evil.example/acme/123-job"));
    }

    @Test
    void rejectsLinkedInNaukriAndUnknownDomainsWithoutFetching() {
        HttpClient client = mock(HttpClient.class);
        PublicAtsJobResolver resolver = new PublicAtsJobResolver(mapper, client);
        assertEquals("unsupported", resolver.resolve("https://www.linkedin.com/jobs/view/123").status());
        assertEquals("unsupported", resolver.resolve("https://www.naukri.com/job-listings-test-123").status());
        assertEquals("unsupported", resolver.resolve("https://example.com/jobs/123").status());
        assertEquals("unsupported", resolver.resolve("https://jobs.smartrecruiters.com/acme/not-a-posting").status());
        assertEquals("unsupported", resolver.resolve("https://jobs.ashbyhq.com/acme").status());
        verifyNoInteractions(client);
    }

    @Test
    void acceptsOneTrailingSlashButRejectsAmbiguousPathSegments() {
        assertNotNull(PublicAtsJobResolver.targetFor("https://boards.greenhouse.io/acme/jobs/123/"));
        assertNotNull(PublicAtsJobResolver.targetFor("https://jobs.lever.co/acme/shortid/"));
        assertNotNull(PublicAtsJobResolver.targetFor(
            "https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc/"));
        assertNull(PublicAtsJobResolver.targetFor("https://boards.greenhouse.io//acme/jobs/123"));
        assertNull(PublicAtsJobResolver.targetFor("https://boards.greenhouse.io/acme//jobs/123"));
        assertNull(PublicAtsJobResolver.targetFor("https://boards.greenhouse.io/acme/jobs/123//"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.lever.co/acme//shortid"));
    }

    @Test
    void rejectsProviderResponsesForDifferentPostingIds() {
        String greenhouse = """
            {"id":124,"title":"Wrong job","company_name":"Acme","content":"This description is long enough to pass the completeness threshold for this test."}
            """;
        String lever = """
            {"id":"different-id","text":"Wrong job","descriptionPlain":"This description is long enough to pass the completeness threshold for this test."}
            """;
        assertEquals("unavailable", new PublicAtsJobResolver(mapper, respondingClient(200, greenhouse))
            .resolve("https://boards.greenhouse.io/acme/jobs/123").status());
        assertEquals("unavailable", new PublicAtsJobResolver(mapper, respondingClient(200, lever))
            .resolve("https://jobs.lever.co/acme/expected-id").status());
    }

    @Test
    void boundsGreenhouseQuestionMetadata() {
        StringBuilder json = new StringBuilder("{\"id\":123,\"title\":\"Engineer\",\"company_name\":\"Acme\","
            + "\"content\":\"A sufficiently long public job description for the completeness threshold.\",\"questions\":[");
        for (int q = 0; q < PublicAtsJobResolver.MAX_QUESTIONS + 2; q++) {
            if (q > 0) json.append(',');
            json.append("{\"label\":\"Question ").append(q).append("\",\"required\":true,\"fields\":[");
            int fields = q == 0 ? PublicAtsJobResolver.MAX_FIELDS_PER_QUESTION + 2 : 1;
            for (int f = 0; f < fields; f++) {
                if (f > 0) json.append(',');
                json.append("{\"name\":\"field").append(f).append("\",\"type\":\"input_text\",\"values\":[");
                int options = q == 0 && f == 0 ? PublicAtsJobResolver.MAX_OPTIONS_PER_FIELD + 2 : 1;
                for (int o = 0; o < options; o++) {
                    if (o > 0) json.append(',');
                    json.append("{\"label\":\"Option ").append(o).append("\"}");
                }
                json.append("]}");
            }
            json.append("]}");
        }
        json.append("]}");
        JobResolveResponse result = new PublicAtsJobResolver(mapper,
            respondingClient(200, json.toString())).resolve("https://boards.greenhouse.io/acme/jobs/123");
        assertEquals(PublicAtsJobResolver.MAX_QUESTIONS, result.questions().size());
        assertEquals(PublicAtsJobResolver.MAX_FIELDS_PER_QUESTION, result.questions().get(0).fields().size());
        assertEquals(PublicAtsJobResolver.MAX_OPTIONS_PER_FIELD,
            result.questions().get(0).fields().get(0).options().size());
    }

    @Test
    void capsTotalGreenhouseQuestionMetadataCharacterBudget() {
        String repeated = "x".repeat(160);
        StringBuilder json = new StringBuilder("{\"id\":123,\"title\":\"Engineer\",\"company_name\":\"Acme\","
            + "\"content\":\"A sufficiently long public job description for the completeness threshold.\",\"questions\":[");
        for (int q = 0; q < 80; q++) {
            if (q > 0) json.append(',');
            json.append("{\"label\":\"").append(repeated).append("\",\"required\":true,\"fields\":[")
                .append("{\"name\":\"field\",\"type\":\"input_text\",\"values\":[");
            for (int option = 0; option < 20; option++) {
                if (option > 0) json.append(',');
                json.append("{\"label\":\"").append(repeated).append("\"}");
            }
            json.append("]}]}");
        }
        json.append("]}");
        JobResolveResponse result = new PublicAtsJobResolver(mapper,
            respondingClient(200, json.toString())).resolve("https://boards.greenhouse.io/acme/jobs/123");
        int totalChars = 0;
        for (JobResolveResponse.JobQuestion question : result.questions()) {
            totalChars += question.label().length();
            for (JobResolveResponse.JobQuestionField field : question.fields()) {
                totalChars += field.name().length() + field.type().length();
                for (String option : field.options()) totalChars += option.length();
            }
        }
        assertTrue(totalChars <= PublicAtsJobResolver.MAX_QUESTION_METADATA_CHARS);
    }

    @Test
    void rejectsInsecureCredentialedNonstandardAndMalformedAtsUrls() {
        assertNull(PublicAtsJobResolver.targetFor("http://boards.greenhouse.io/acme/jobs/123"));
        assertNull(PublicAtsJobResolver.targetFor("https://user:pass@boards.greenhouse.io/acme/jobs/123"));
        assertNull(PublicAtsJobResolver.targetFor("https://boards.greenhouse.io:8443/acme/jobs/123"));
        assertNull(PublicAtsJobResolver.targetFor("https://boards.greenhouse.io/acme/jobs/123#fragment"));
        assertNull(PublicAtsJobResolver.targetFor("https://boards.greenhouse.io/acme%2Fother/jobs/123"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.lever.co/acme/../12345678"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.lever.co/acme/not-valid!"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.ashbyhq.com/acme/not-a-uuid"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.ashbyhq.com/acme/12345678-1234-0234-9234-123456789abc"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.ashbyhq.com/acme/12345678-1234-4234-1234-123456789abc"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc/admin"));
        assertNull(PublicAtsJobResolver.targetFor("https://jobs.ashbyhq.com/acme%2Fother/12345678-1234-4234-9234-123456789abc"));
    }

    @Test
    void mapsGreenhousePublicDetailsAndQuestionSchema() throws Exception {
        String json = """
            {
              "id":123456,
              "title":"Senior Network Engineer",
              "company_name":"Acme Networks",
              "location":{"name":"Bengaluru, India"},
              "content":"<p>Build reliable network services for large-scale distributed systems and production environments.</p><ul><li>C programming</li><li>Linux</li></ul>",
              "absolute_url":"https://boards.greenhouse.io/acme/jobs/123456",
              "questions":[
                {"label":"First name","required":true,"fields":[{"name":"first_name","type":"input_text","values":[]}]},
                {"label":"Work authorization","required":true,"fields":[{"name":"authorization","type":"multi_value_single_select","values":[{"label":"Yes"},{"label":"No"}]}]}
              ],
              "location_questions":[{"label":"Current city","required":false,"fields":[{"name":"location","type":"input_text"}]}]
            }
            """;
        HttpClient client = respondingClient(200, json);
        PublicAtsJobResolver resolver = new PublicAtsJobResolver(mapper, client);
        JobResolveResponse result = resolver.resolve("https://boards.greenhouse.io/acme/jobs/123456");

        assertEquals("complete", result.status());
        assertEquals("GREENHOUSE", result.provider());
        assertEquals("Senior Network Engineer", result.title());
        assertEquals("Acme Networks", result.company());
        assertEquals("Bengaluru, India", result.location());
        assertTrue(result.description().contains("C programming"));
        assertEquals(3, result.questions().size());
        assertTrue(result.questions().get(0).required());
        assertEquals("input_text", result.questions().get(0).fields().get(0).type());
        assertEquals("Yes", result.questions().get(1).fields().get(0).options().get(0));
    }

    @Test
    void mapsLeverPublishedDetailsAndKeepsApplyUrlAsCandidate() throws Exception {
        String id = "12345678-1234-4234-9234-123456789abc";
        String json = """
            {
              "id":"12345678-1234-4234-9234-123456789abc",
              "text":"C++ Network Developer",
              "categories":{"location":"Bengaluru","team":"Engineering"},
              "descriptionPlain":"Develop C++ networking services for Linux systems. Work with TCP/IP, packet processing and debugging.",
              "hostedUrl":"https://jobs.lever.co/acme/12345678-1234-4234-9234-123456789abc",
              "applyUrl":"https://jobs.lever.co/acme/12345678-1234-4234-9234-123456789abc/apply"
            }
            """;
        PublicAtsJobResolver resolver = new PublicAtsJobResolver(mapper, respondingClient(200, json));
        JobResolveResponse result = resolver.resolve("https://jobs.lever.co/acme/" + id);

        assertEquals("complete", result.status());
        assertEquals("LEVER", result.provider());
        assertEquals("C++ Network Developer", result.title());
        assertEquals("Bengaluru", result.location());
        assertTrue(result.description().contains("TCP/IP"));
        assertTrue(result.applyUrlCandidate().endsWith("/apply"));
        assertTrue(result.questions().isEmpty());
    }

    @Test
    void mapsAshbyPublicDetailsAndOnlyKeepsSamePostingApplyUrl() throws Exception {
        String id = "12345678-1234-4234-9234-123456789abc";
        String json = """
            {
              "apiVersion":"1",
              "jobs":[
                {
                  "title":"Senior Platform Engineer",
                  "location":"Remote - India",
                  "descriptionPlain":"Build and operate reliable platform services for distributed systems. Work with Linux, networking, automation and production reliability.",
                  "jobUrl":"https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc/",
                  "applyUrl":"https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc/application"
                },
                {
                  "title":"Different role",
                  "location":"London",
                  "descriptionPlain":"A different public role with a sufficiently long description for the resolver test.",
                  "jobUrl":"https://jobs.ashbyhq.com/acme/aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"
                }
              ]
            }
            """;
        PublicAtsJobResolver resolver = new PublicAtsJobResolver(mapper, respondingClient(200, json));
        JobResolveResponse result = resolver.resolve("https://jobs.ashbyhq.com/acme/" + id);

        assertEquals("complete", result.status());
        assertEquals("ASHBY", result.provider());
        assertEquals("Senior Platform Engineer", result.title());
        assertEquals("", result.company());
        assertEquals("Remote - India", result.location());
        assertTrue(result.description().contains("distributed systems"));
        assertTrue(result.hostedUrl().endsWith(id + "/"));
        assertTrue(result.applyUrlCandidate().endsWith(id + "/application"));
        assertTrue(result.questions().isEmpty());
    }

    @Test
    void returnsNotFoundWhenAshbyBoardDoesNotContainTheRequestedPosting() {
        String json = """
            {"jobs":[
              {"title":"Other role","jobUrl":"https://jobs.ashbyhq.com/acme/aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"}
            ]}
            """;
        JobResolveResponse result = new PublicAtsJobResolver(mapper, respondingClient(200, json))
            .resolve("https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc");
        assertEquals("not_found", result.status());
        assertEquals("ASHBY", result.provider());
    }

    @Test
    void returnsUnavailableWhenAshbyFeedContainsAmbiguousDuplicatePostingRecords() {
        String id = "12345678-1234-4234-9234-123456789abc";
        String json = """
            {"jobs":[
              {"title":"Role A","jobUrl":"https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc"},
              {"title":"Role B","jobUrl":"https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc"}
            ]}
            """;
        JobResolveResponse result = new PublicAtsJobResolver(mapper, respondingClient(200, json))
            .resolve("https://jobs.ashbyhq.com/acme/" + id);
        assertEquals("unavailable", result.status());
        assertTrue(result.message().contains("More than one"));
    }

    @Test
    void marksShortDescriptionsPartial() throws Exception {
        String json = """
            {"id":123,"title":"Engineer","company_name":"Acme","content":"Short preview"}
            """;
        PublicAtsJobResolver resolver = new PublicAtsJobResolver(mapper, respondingClient(200, json));
        JobResolveResponse result = resolver.resolve("https://boards.greenhouse.io/acme/jobs/123");
        assertEquals("partial", result.status());
        assertEquals("Short preview", result.description());
    }

    @Test
    void mapsNotFoundAndRateLimitWithoutLeakingProviderResponse() {
        PublicAtsJobResolver notFound = new PublicAtsJobResolver(mapper, respondingClient(404, ""));
        PublicAtsJobResolver rateLimited = new PublicAtsJobResolver(mapper, respondingClient(429, ""));
        assertEquals("not_found", notFound.resolve("https://boards.greenhouse.io/acme/jobs/123").status());
        assertEquals("rate_limited", rateLimited.resolve("https://boards.greenhouse.io/acme/jobs/123").status());
    }

    @Test
    void rejectsOversizedAndMalformedProviderResponses() {
        StringBuilder large = new StringBuilder(PublicAtsJobResolver.MAX_RESPONSE_BYTES + 20);
        for (int i = 0; i < PublicAtsJobResolver.MAX_RESPONSE_BYTES + 20; i++) large.append('x');
        PublicAtsJobResolver oversized = new PublicAtsJobResolver(mapper, respondingClient(200, large.toString()));
        PublicAtsJobResolver malformed = new PublicAtsJobResolver(mapper, respondingClient(200, "{broken"));
        assertEquals("unavailable", oversized.resolve("https://boards.greenhouse.io/acme/jobs/123").status());
        assertEquals("unavailable", malformed.resolve("https://boards.greenhouse.io/acme/jobs/123").status());
    }

    @Test
    void rejectsAshbyBoardFeedsLargerThanTheDedicatedEightMiBCap() {
        String oversized = "x".repeat(PublicAtsJobResolver.MAX_ASHBY_RESPONSE_BYTES + 1);
        JobResolveResponse result = new PublicAtsJobResolver(mapper, respondingClient(200, oversized))
            .resolve("https://jobs.ashbyhq.com/acme/12345678-1234-4234-9234-123456789abc");
        assertEquals("unavailable", result.status());
        assertTrue(result.message().contains("size limit"));
    }

    @Test
    void htmlCleanupRemovesTagsAndDecodesEntities() {
        String cleaned = PublicAtsJobResolver.cleanHtml("<p>Build &amp; maintain</p><script>alert(1)</script><ul><li>Linux</li></ul>");
        assertTrue(cleaned.contains("Build & maintain"));
        assertTrue(cleaned.contains("Linux"));
        assertFalse(cleaned.contains("alert"));
        assertTrue(cleaned.contains("\n"));
        assertTrue(PublicAtsJobResolver.cleanHtml("&amp;lt;p&amp;gt;Double encoded description&amp;lt;/p&amp;gt;")
            .contains("Double encoded description"));
    }

    private static HttpClient respondingClient(int status, String body) {
        HttpClient client = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<java.io.InputStream> response = mock(HttpResponse.class);
        try {
            when(response.statusCode()).thenReturn(status);
            when(response.body()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
            when(client.send(any(HttpRequest.class),
                org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<java.io.InputStream>>any()))
                .thenReturn(response);
        } catch (Exception error) {
            throw new AssertionError(error);
        }
        return client;
    }

    @Test
    void rejectsSmartRecruitersResponsesWithoutAnExplicitBooleanActiveFlag() {
        String missingActive = """
            {"id":"12345678","name":"Network Engineer",
             "company":{"identifier":"acme","name":"Acme Networks"}}
            """;
        String stringActive = """
            {"id":"12345678","name":"Network Engineer",
             "company":{"identifier":"acme","name":"Acme Networks"},"active":"true"}
            """;
        String url = "https://jobs.smartrecruiters.com/acme/12345678-network-engineer";
        assertEquals("unavailable",
            new PublicAtsJobResolver(mapper, respondingClient(200, missingActive)).resolve(url).status());
        assertEquals("unavailable",
            new PublicAtsJobResolver(mapper, respondingClient(200, stringActive)).resolve(url).status());
    }

}
