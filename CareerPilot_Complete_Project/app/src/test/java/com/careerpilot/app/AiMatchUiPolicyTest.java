package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class AiMatchUiPolicyTest {
    @Test public void identifiesOnlyTheMatchingJob() {
        assertEquals("Matching…", AiMatchUiPolicy.actionLabel(true, true, false));
        assertTrue(AiMatchUiPolicy.showProgress(true, true));
        assertFalse(AiMatchUiPolicy.showProgress(true, false));
    }

    @Test public void otherCardsExplainWhyActionIsDisabled() {
        assertEquals("Wait for current match", AiMatchUiPolicy.actionLabel(true, false, true));
        assertTrue(AiMatchUiPolicy.actionDescription(true, false, false).contains("another job"));
    }

    @Test public void idleCardOffersRunOrRefresh() {
        assertEquals("Run AI match", AiMatchUiPolicy.actionLabel(false, false, false));
        assertEquals("Refresh AI match", AiMatchUiPolicy.actionLabel(false, false, true));
        assertFalse(AiMatchUiPolicy.showProgress(false, true));
    }

    @Test public void progressAnnouncementIdentifiesTheActiveJob() {
        assertEquals("Matching your resume to Senior C developer at Niral Networks. Please wait.",
            AiMatchUiPolicy.progressDescription("Senior C developer", "Niral Networks"));
        assertEquals("Matching your resume to this job at the listed company. Please wait.",
            AiMatchUiPolicy.progressDescription(" ", null));
    }

    @Test public void descriptionsRemainJobSpecific() {
        assertTrue(AiMatchUiPolicy.actionDescription(false, false, false).endsWith("this job"));
        assertTrue(AiMatchUiPolicy.actionDescription(true, true, false).contains("this job"));
    }

    @Test public void repeatedCardActionsIncludeJobContext() {
        assertEquals("Open the original job listing for Senior C developer at Niral Networks",
            AiMatchUiPolicy.openOriginalDescription("Senior C developer", "Niral Networks"));
        assertEquals("Save Senior C developer at Niral Networks to Applications",
            AiMatchUiPolicy.saveDescription("Senior C developer", "Niral Networks"));
        assertEquals("Update application status for Senior C developer at Niral Networks",
            AiMatchUiPolicy.statusDescription("Senior C developer", "Niral Networks"));
        assertEquals("More job actions for Senior C developer at Niral Networks",
            AiMatchUiPolicy.moreActionsDescription("Senior C developer", "Niral Networks"));
    }

    @Test public void draftLabelsAndMissingFieldsAreHelpful() {
        assertEquals("Prepare application draft for this job at the listed company",
            AiMatchUiPolicy.draftDescription(false, " ", null));
        assertEquals("Review application draft for Backend developer at Acme",
            AiMatchUiPolicy.draftDescription(true, "Backend developer", "Acme"));
        assertEquals("Already saved: Backend developer at Acme",
            AiMatchUiPolicy.alreadySavedDescription("Backend developer", "Acme"));
    }

    @Test public void actionContextIsWhitespaceNormalizedAndBounded() {
        assertEquals("C developer at Niral Networks",
            AiMatchUiPolicy.context("  C   developer ", " Niral  Networks "));
        String longTitle = new String(new char[120]).replace((char)0, 'x');
        assertTrue(AiMatchUiPolicy.context(longTitle, "Company").codePointCount(0,
            AiMatchUiPolicy.context(longTitle, "Company").length()) <= 80 + 4 + 7);
    }
}
