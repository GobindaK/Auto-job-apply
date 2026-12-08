package com.careerpilot.app;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class JobWorkspacePolicyTest {
    @Test public void tokenizerPreservesCAndCppSkillsInJobText() {
        TargetProfilePolicy.Profile profile = new TargetProfilePolicy.Profile(
            "c-network", "C Network", "Protocol Developer", "C C++ PFCP");
        TargetProfilePolicy.Decision match = TargetProfilePolicy.decide(
            Collections.singletonList(profile), "Protocol Developer",
            "Develop in C/C++ and implement PFCP", "");
        assertFalse(match.requiresChoice);
        assertEquals(100, match.score);
    }

    @Test public void tokenizerMatchesUnicodeProfileText() {
        TargetProfilePolicy.Profile profile = new TargetProfilePolicy.Profile(
            "bn", "বাংলা", "নেটওয়ার্ক ইঞ্জিনিয়ার", "প্রোটোকল DHCP");
        TargetProfilePolicy.Decision match = TargetProfilePolicy.decide(
            Collections.singletonList(profile), "নেটওয়ার্ক ইঞ্জিনিয়ার",
            "প্রোটোকল DHCP", "");
        assertFalse(match.requiresChoice);
        assertEquals(100, match.score);
    }

    @Test public void unicodeCombiningMarksStayInsideBengaliWords() {
        TargetProfilePolicy.Profile profile = new TargetProfilePolicy.Profile(
            "bn", "বাংলা", "নেটওয়ার্ক", "");
        assertEquals(100, TargetProfilePolicy.score(profile, "নেটওয়ার্ক", ""));
        // Prefix fragments must not create a misleading partial skill match.
        assertEquals(0, TargetProfilePolicy.score(profile, "নেটওয়ার্কিং", ""));
    }

    @Test public void unicodeNormalizationMatchesCanonicallyEquivalentText() {
        String decomposed = java.text.Normalizer.normalize("নেটওয়ার্ক", java.text.Normalizer.Form.NFD);
        TargetProfilePolicy.Profile profile = new TargetProfilePolicy.Profile(
            "bn-nfd", "বাংলা", decomposed, "");
        assertEquals(100, TargetProfilePolicy.score(profile, "নেটওয়ার্ক", ""));
    }

    @Test public void repeatedProfileEditActionsHaveDistinctAccessibleNames() {
        assertEquals("Edit target profile: Networking", TargetProfilePolicy.editActionLabel("  Networking  "));
        assertEquals("Edit target profile: Linux Systems", TargetProfilePolicy.editActionLabel("Linux\nSystems"));
        assertEquals("Edit target profile", TargetProfilePolicy.editActionLabel(" "));
        assertTrue(TargetProfilePolicy.editActionLabel("A very long profile name that needs a bounded accessibility label because imported text should not overwhelm TalkBack announcements")
            .length() <= "Edit target profile: ".length() + 80);
    }

    @Test public void jobAOcrAndProfileCannotOverwriteJobB() {
        JobWorkspacePolicy.JobRecord a = new JobWorkspacePolicy.JobRecord("A", "https://jobs.example/a", "", "network", Collections.emptyList());
        JobWorkspacePolicy.JobRecord b = new JobWorkspacePolicy.JobRecord("B", "https://jobs.example/b", "", "linux", Collections.emptyList());
        assertTrue(JobWorkspacePolicy.commitReviewedOcr(a, "Networking role responsibilities and required skills", Arrays.asList("content://a/1"), true));
        assertTrue(JobWorkspacePolicy.commitReviewedOcr(b, "Linux systems role responsibilities and required skills", Arrays.asList("content://b/1"), true));
        assertEquals("A", a.id); assertEquals("https://jobs.example/a", a.originalUrl);
        assertEquals("network", a.selectedProfileId);
        assertEquals("networking role responsibilities and required skills", a.ocrText.toLowerCase());
        assertEquals("B", b.id); assertEquals("linux", b.selectedProfileId);
        assertEquals("content://a/1", a.screenshotUris.get(0));
        assertEquals("content://b/1", b.screenshotUris.get(0));
    }

    @Test public void replaceScreenshotsIsScopedToProvidedRecordAndAddDeduplicates() {
        JobWorkspacePolicy.JobRecord a = new JobWorkspacePolicy.JobRecord("A", "", "", "", Arrays.asList("u1"));
        JobWorkspacePolicy.JobRecord b = new JobWorkspacePolicy.JobRecord("B", "", "", "", Arrays.asList("u2"));
        assertTrue(JobWorkspacePolicy.commitReviewedOcr(a, "Enough reviewed OCR text to safely commit this job description", Arrays.asList("u3"), true));
        assertEquals(Arrays.asList("u3"), a.screenshotUris);
        assertEquals(Arrays.asList("u2"), b.screenshotUris);
        assertEquals(Arrays.asList("u3","u4"), JobWorkspacePolicy.mergeScreenshotUris(a.screenshotUris, Arrays.asList("u3","u4"), false));
    }

    @Test public void addingScreenshotsAppendsReviewedTextButReplaceReplacesIt() {
        JobWorkspacePolicy.JobRecord job = new JobWorkspacePolicy.JobRecord("A", "https://jobs.example/a",
            "Existing description with responsibilities and required skills.", "network", Arrays.asList("old"));
        assertTrue(JobWorkspacePolicy.commitReviewedOcr(job,
            "Existing description with responsibilities and required skills.\n\n[Additional screenshot OCR]\nNew OCR section with more required job skills and details.",
            Arrays.asList("new"), false));
        assertTrue(job.ocrText.contains("Existing description"));
        assertTrue(job.ocrText.contains("New OCR section"));
        assertEquals(Arrays.asList("old","new"), job.screenshotUris);
        assertTrue(JobWorkspacePolicy.commitReviewedOcr(job,
            "Replacement job description contains enough reviewed responsibilities and required skills.",
            Arrays.asList("replacement"), true));
        assertFalse(job.ocrText.contains("Existing description"));
        assertEquals(Arrays.asList("replacement"), job.screenshotUris);
    }

    @Test public void manualReviewIsCanonicalAndDoesNotReappendStaleOcr() {
        JobWorkspacePolicy.JobRecord job = new JobWorkspacePolicy.JobRecord("A", "https://jobs.example/a",
            "Old OCR sentence that the user corrected.", "network", Arrays.asList("old"));
        String edited = "Corrected and reordered description with enough responsibilities and required skills for review.";
        assertTrue(JobWorkspacePolicy.commitReviewedOcr(job, edited, Arrays.asList("new"), false));
        assertEquals(edited, job.ocrText);
        assertFalse(job.ocrText.contains("Old OCR sentence"));
        assertEquals(Arrays.asList("old", "new"), job.screenshotUris);
    }

    @Test public void failedOrEmptyOcrNeverCommitsDescriptionOrScreenshots() {
        JobWorkspacePolicy.JobRecord job = new JobWorkspacePolicy.JobRecord("A", "https://jobs.example/a", "existing valid description", "profile-a", Arrays.asList("old"));
        assertFalse(JobWorkspacePolicy.commitReviewedOcr(job, "", Arrays.asList("new"), true));
        assertFalse(JobWorkspacePolicy.commitReviewedOcr(job, "too short", Arrays.asList("new"), true));
        assertFalse(JobWorkspacePolicy.commitReviewedOcr(job,
            "A sufficiently long reviewed description that must not commit without a selected screenshot URI",
            Arrays.asList(" ", "\t"), true));
        assertFalse(JobWorkspacePolicy.commitReviewedOcr(job,
            "A sufficiently long reviewed description that must not commit when screenshot selection is empty",
            Collections.emptyList(), true));
        assertEquals("existing valid description", job.ocrText);
        assertEquals(Arrays.asList("old"), job.screenshotUris);
        assertEquals("profile-a", job.selectedProfileId);
    }

    @Test public void ambiguousProfilesRequireExplicitChoiceAndChosenIdIsStable() {
        TargetProfilePolicy.Profile network = new TargetProfilePolicy.Profile("network", "Networking", "Network Engineer", "C Linux 5G protocol DHCP");
        TargetProfilePolicy.Profile linux = new TargetProfilePolicy.Profile("linux", "Linux Systems", "Linux Systems Engineer", "C Linux kernel networking");
        TargetProfilePolicy.Decision ambiguous = TargetProfilePolicy.decide(Arrays.asList(network, linux), "Network Engineer Linux Systems Engineer", "C Linux kernel networking protocol DHCP 5G", "");
        assertTrue(ambiguous.requiresChoice);
        TargetProfilePolicy.Decision selected = TargetProfilePolicy.decide(Arrays.asList(network, linux), "Network Engineer Linux Systems Engineer", "C Linux kernel networking protocol DHCP 5G", "linux");
        assertFalse(selected.requiresChoice);
        assertEquals("linux", selected.suggested.id);
    }

    @Test public void singleProfileWithWeakEvidenceStillRequiresConfirmation() {
        TargetProfilePolicy.Profile network = new TargetProfilePolicy.Profile("network", "Networking", "5G Protocol Engineer", "PFCP GTP DHCP UPF");
        TargetProfilePolicy.Decision weak = TargetProfilePolicy.decide(
            Collections.singletonList(network), "General Engineer", "team communication", "");
        assertTrue(weak.requiresChoice);
        assertEquals("network", weak.suggested.id);
        TargetProfilePolicy.Decision strong = TargetProfilePolicy.decide(
            Collections.singletonList(network), "5G Protocol Engineer", "PFCP GTP DHCP UPF", "");
        assertFalse(strong.requiresChoice);
    }

    @Test public void nullProfileEntryDoesNotBreakPersistedSelectionLookup() {
        TargetProfilePolicy.Profile network = new TargetProfilePolicy.Profile("network", "Networking", "Network Engineer", "C DHCP");
        TargetProfilePolicy.Decision selected = TargetProfilePolicy.decide(
            Arrays.asList((TargetProfilePolicy.Profile) null, network), "Network Engineer", "DHCP", "network");
        assertFalse(selected.requiresChoice);
        assertEquals("network", selected.suggested.id);
        TargetProfilePolicy.Decision fallback = TargetProfilePolicy.decide(
            Arrays.asList((TargetProfilePolicy.Profile) null, network), "General role", "unrelated", "missing-id");
        assertTrue(fallback.requiresChoice);
    }

    @Test public void uniquelyClearProfileCanBeSuggestedButLowConfidenceCannot() {
        TargetProfilePolicy.Profile network = new TargetProfilePolicy.Profile("network", "Networking", "5G Protocol Engineer", "PFCP GTP DHCP UPF SMF");
        TargetProfilePolicy.Profile linux = new TargetProfilePolicy.Profile("linux", "Linux", "Linux Systems Engineer", "kernel drivers systemd");
        TargetProfilePolicy.Decision clear = TargetProfilePolicy.decide(Arrays.asList(network, linux), "5G Core Protocol Developer", "PFCP GTP DHCP UPF SMF 5G networking", "");
        assertFalse(clear.requiresChoice);
        assertEquals("network", clear.suggested.id);
        assertTrue(TargetProfilePolicy.decide(Arrays.asList(network, linux), "General Engineer", "team communication", "").requiresChoice);
    }
}
