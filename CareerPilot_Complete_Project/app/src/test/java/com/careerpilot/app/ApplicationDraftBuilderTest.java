package com.careerpilot.app;

import org.junit.Test;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.*;

public class ApplicationDraftBuilderTest {
    @Test public void mapsOnlySavedProfileAndVerifiedJobRoute() {
        Map<String,String> profile = new LinkedHashMap<>();
        profile.put("fullName", "Candidate");
        profile.put("email", "candidate@example.com");
        profile.put("phone", "");
        profile.put("experience", "3.5");
        profile.put("skills", "C, Linux, 5G Core");
        Map<String,String> job = new LinkedHashMap<>();
        job.put("jobTitle", "Network Software Engineer");
        job.put("company", "Example Networks");
        job.put("originalListingUrl", "https://www.linkedin.com/jobs/view/123");
        job.put("applicationUrl", "https://careers.example.com/jobs/123");
        job.put("applicationRouteVerified", "true");
        job.put("relevantSkills", "C++, Linux");
        Map<String,String> fields = ApplicationDraftBuilder.build(profile, job);
        assertEquals("Candidate", fields.get("fullName"));
        assertEquals("Network Software Engineer", fields.get("jobTitle"));
        assertEquals("https://careers.example.com/jobs/123", fields.get("applicationUrl"));
        assertEquals("true", fields.get("applicationRouteVerified"));
        assertEquals("", fields.get("phone"));
        assertEquals("", fields.get("expectedCtc"));
        assertEquals("C++, Linux", fields.get("relevantSkills"));
    }

    @Test public void keepsUnverifiedCandidateSeparateFromApplicationRoute() {
        Map<String,String> job = new LinkedHashMap<>();
        job.put("jobTitle", "Engineer");
        job.put("company", "Example");
        job.put("candidateApplicationStatus", "UNVERIFIED");
        job.put("candidateApplicationUrl", "https://jobs.lever.co/example/short-id");
        Map<String,String> fields = ApplicationDraftBuilder.build(null, job);
        assertEquals("", fields.get("applicationUrl"));
        assertEquals("https://jobs.lever.co/example/short-id", fields.get("candidateApplicationUrl"));
        assertEquals("UNVERIFIED", fields.get("candidateApplicationStatus"));
        assertEquals("false", fields.get("applicationRouteVerified"));
        job.put("candidateApplicationStatus", "AMBIGUOUS");
        assertEquals("", ApplicationDraftBuilder.build(null, job).get("applicationUrl"));
        job.put("candidateApplicationStatus", "UNVERIFIED");
        job.put("candidateApplicationUrl", "https://www.linkedin.com/jobs/view/123");
        assertEquals("", ApplicationDraftBuilder.build(null, job).get("candidateApplicationUrl"));
        job.put("applicationUrl", "https://careers.example.com/jobs/123");
        assertEquals("", ApplicationDraftBuilder.build(null, job).get("applicationUrl"));
    }

    @Test public void originalListingUrlAloneNeverCompletesApplicationRoute() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Candidate");
        fields.put("email", "candidate@example.com");
        fields.put("phone", "9999999999");
        fields.put("jobTitle", "Engineer");
        fields.put("company", "Example");
        fields.put("originalListingUrl", "https://www.linkedin.com/jobs/view/123");
        assertTrue(ApplicationDraftBuilder.missingRequiredFields(fields, true)
            .contains("Verified employer application route"));
    }

    @Test public void unverifiedApplicationUrlNeverCompletesApplication() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Candidate");
        fields.put("email", "candidate@example.com");
        fields.put("phone", "9999999999");
        fields.put("jobTitle", "Engineer");
        fields.put("company", "Example");
        fields.put("applicationUrl", "https://careers.example.com/jobs/123");
        fields.put("applicationRouteVerified", "false");
        assertTrue(ApplicationDraftBuilder.missingRequiredFields(fields, true)
            .contains("Verified employer application route"));
    }

    @Test public void acceptsOnlyExplicitlyVerifiedEmployerRouteAsComplete() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Candidate");
        fields.put("email", "candidate@example.com");
        fields.put("phone", "9999999999");
        fields.put("jobTitle", "Engineer");
        fields.put("company", "Example");
        fields.put("applicationUrl", "https://careers.example.com/jobs/123");
        fields.put("applicationRouteVerified", "true");
        assertTrue(ApplicationDraftBuilder.missingRequiredFields(fields, true).isEmpty());
    }

    @Test public void reportsMissingContactResumeAndVerifiedRouteInformation() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Candidate");
        fields.put("jobTitle", "Engineer");
        fields.put("company", "Example");
        List<String> missing = ApplicationDraftBuilder.missingRequiredFields(fields, false);
        assertTrue(missing.contains("Email address"));
        assertTrue(missing.contains("Mobile number"));
        assertTrue(missing.contains("Verified employer application route"));
        assertTrue(missing.contains("Resume PDF"));
    }

    @Test public void coverLetterDoesNotInventExperienceOrSkills() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("jobTitle", "Software Engineer");
        fields.put("company", "Example");
        fields.put("fullName", "Candidate");
        String letter = ApplicationDraftBuilder.coverLetter(fields, false);
        assertTrue(letter.contains("Software Engineer"));
        assertTrue(letter.contains("Example"));
        assertFalse(letter.contains("years of experience"));
        assertFalse(letter.contains("listed skills include"));
        assertFalse(letter.contains("resume available"));
    }

    @Test public void coverLetterUsesOnlyProfileFactsSuppliedToTheBuilder() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Candidate");
        fields.put("jobTitle", "Network Engineer");
        fields.put("experience", "3.5");
        fields.put("skills", "C, Linux, TCP/IP");
        fields.put("relevantSkills", "Linux, TCP/IP");
        String letter = ApplicationDraftBuilder.coverLetter(fields, true);
        assertTrue(letter.contains("profile lists 3.5 years of experience"));
        assertTrue(letter.contains("My resume text includes references to Linux, TCP/IP"));
        assertFalse(letter.contains("my listed skills include"));
        assertTrue(letter.contains("current resume available"));
        assertFalse(letter.contains("expert"));
        assertFalse(letter.contains("led a team"));
    }

    @Test public void fingerprintChangesForJobProfileResumeRouteAndCoverLetterEdits() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("email", "candidate@example.com");
        fields.put("jobDescriptionFingerprint", "description-v1");
        fields.put("resumeFingerprint", "resume-v1");
        fields.put("applicationUrl", "https://careers.example.com/jobs/1");
        fields.put("applicationRouteVerified", "true");
        String first = ApplicationDraftBuilder.fingerprint("url:linkedin/123", fields, "Hello");
        assertEquals(first, ApplicationDraftBuilder.fingerprint("url:linkedin/123", fields, "Hello"));
        fields.put("jobDescriptionFingerprint", "description-v2");
        assertNotEquals(first, ApplicationDraftBuilder.fingerprint("url:linkedin/123", fields, "Hello"));
        fields.put("jobDescriptionFingerprint", "description-v1");
        fields.put("resumeFingerprint", "resume-v2");
        assertNotEquals(first, ApplicationDraftBuilder.fingerprint("url:linkedin/123", fields, "Hello"));
        fields.put("resumeFingerprint", "resume-v1");
        fields.put("applicationUrl", "https://careers.example.com/jobs/2");
        assertNotEquals(first, ApplicationDraftBuilder.fingerprint("url:linkedin/123", fields, "Hello"));
        fields.put("applicationUrl", "https://careers.example.com/jobs/1");
        fields.put("email", "other@example.com");
        assertNotEquals(first, ApplicationDraftBuilder.fingerprint("url:linkedin/123", fields, "Hello"));
        assertNotEquals(first, ApplicationDraftBuilder.fingerprint("url:linkedin/123", fields, "Updated letter"));
        assertNotEquals(first, ApplicationDraftBuilder.fingerprint("url:linkedin/456", fields, "Hello"));
    }
}