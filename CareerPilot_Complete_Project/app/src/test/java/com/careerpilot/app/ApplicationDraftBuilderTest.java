package com.careerpilot.app;

import org.junit.Test;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.*;

public class ApplicationDraftBuilderTest {
    @Test
    public void mapsOnlySavedProfileAndJobValues() {
        Map<String,String> profile = new LinkedHashMap<>();
        profile.put("fullName","Gobinda Karmakar");
        profile.put("email","gobinda@example.com");
        profile.put("phone","");
        profile.put("experience","3.5");
        profile.put("skills","C, Linux, 5G Core");
        Map<String,String> job = new LinkedHashMap<>();
        job.put("jobTitle","Network Software Engineer");
        job.put("company","Example Networks");
        job.put("originalListingUrl","https://www.linkedin.com/jobs/view/123");

        Map<String,String> fields = ApplicationDraftBuilder.build(profile,job);
        assertEquals("Gobinda Karmakar",fields.get("fullName"));
        assertEquals("Network Software Engineer",fields.get("jobTitle"));
        assertEquals("",fields.get("phone"));
        assertEquals("",fields.get("expectedCtc"));
        List<String> missing = ApplicationDraftBuilder.missingRequiredFields(fields,true);
        assertTrue(missing.contains("Mobile number"));
        assertFalse(missing.contains("Resume PDF"));
    }

    @Test
    public void coverLetterDoesNotInventExperienceOrSkills() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("jobTitle","Software Engineer");
        fields.put("company","Example");
        fields.put("fullName","Candidate");
        String letter = ApplicationDraftBuilder.coverLetter(fields,false);
        assertTrue(letter.contains("Software Engineer"));
        assertTrue(letter.contains("Example"));
        assertFalse(letter.contains("years of experience"));
        assertFalse(letter.contains("listed skills include"));
        assertFalse(letter.contains("resume available"));
    }

    @Test
    public void fingerprintChangesForDifferentJobOrAnyEditedField() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("email","candidate@example.com");
        fields.put("jobDescription","Original requirements: C, Linux, TCP/IP");
        String first = ApplicationDraftBuilder.fingerprint("url:linkedin/123",fields,"Hello");
        assertEquals(first,ApplicationDraftBuilder.fingerprint("url:linkedin/123",fields,"Hello"));
        fields.put("jobDescription","Updated requirements: C, Linux, TCP/IP, DPDK");
        assertNotEquals(first,ApplicationDraftBuilder.fingerprint("url:linkedin/123",fields,"Hello"));
        fields.put("jobDescription","Original requirements: C, Linux, TCP/IP");
        fields.put("email","other@example.com");
        assertNotEquals(first,ApplicationDraftBuilder.fingerprint("url:linkedin/123",fields,"Hello"));
        assertNotEquals(first,ApplicationDraftBuilder.fingerprint("url:linkedin/456",fields,"Hello"));
    }

    @Test
    public void automaticSubmissionRequiresOptInOfficialRouteAndExactAuthorization() {
        String fingerprint = "exact-draft-hash";
        assertFalse(ApplicationDraftBuilder.mayAutoSubmit(false,80,95,true,true,fingerprint,fingerprint));
        assertFalse(ApplicationDraftBuilder.mayAutoSubmit(true,80,95,true,false,fingerprint,fingerprint));
        assertFalse(ApplicationDraftBuilder.mayAutoSubmit(true,80,95,true,true,"stale",fingerprint));
        assertFalse(ApplicationDraftBuilder.mayAutoSubmit(true,90,85,true,true,fingerprint,fingerprint));
        assertFalse(ApplicationDraftBuilder.mayAutoSubmit(true,80,95,false,true,fingerprint,fingerprint));
        assertTrue(ApplicationDraftBuilder.mayAutoSubmit(true,80,95,true,true,fingerprint,fingerprint));
    }
    @Test
    public void resumeContentFingerprintIsPartOfTheExactDraftSnapshot() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("resumeFingerprint","resume-v1");
        String first = ApplicationDraftBuilder.fingerprint("job",fields,"Letter");
        fields.put("resumeFingerprint","resume-v2");
        assertNotEquals(first,ApplicationDraftBuilder.fingerprint("job",fields,"Letter"));
    }

}
