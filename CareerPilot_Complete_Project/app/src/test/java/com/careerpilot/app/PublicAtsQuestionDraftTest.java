package com.careerpilot.app;

import org.junit.Test;
import java.util.LinkedHashMap;
import java.util.Map;
import static org.junit.Assert.*;

public class PublicAtsQuestionDraftTest {
    private Map<String,String> profile() {
        Map<String,String> values = new LinkedHashMap<>();
        values.put("fullName", "Gobinda Karmakar");
        values.put("email", "gobinda@example.com");
        values.put("phone", "+91 90000 00000");
        values.put("experience", "3.5 years");
        values.put("noticePeriod", "60 days");
        values.put("skills", "C, Linux, 5G Core");
        return values;
    }

    @Test public void answerKeysAreStableAndRejectNegativeIndexes() {
        assertEquals("atsAnswer_2_4", PublicAtsQuestionDraft.answerKey(2, 4));
        try {
            PublicAtsQuestionDraft.answerKey(-1, 0);
            fail("negative question index must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test public void mapsOnlyExactStandardProfileFields() {
        Map<String,String> profile = profile();
        assertEquals("Gobinda Karmakar",
            PublicAtsQuestionDraft.suggestedAnswer("full_name", "input_text", profile));
        assertEquals("gobinda@example.com",
            PublicAtsQuestionDraft.suggestedAnswer("email", "input_email", profile));
        assertEquals("+91 90000 00000",
            PublicAtsQuestionDraft.suggestedAnswer("phone_number", "input_phone", profile));
        assertEquals("60 days",
            PublicAtsQuestionDraft.suggestedAnswer("notice_period", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("experience", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("skills", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("full_name", "input_email", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("email", "input_phone", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("phone", "input_email", profile));
    }

    @Test public void customEligibilityAndDemographicQuestionsRemainBlank() {
        Map<String,String> profile = profile();
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("work_authorization", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("visa_sponsorship", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("veteran_status", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("disability_status", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("question_12345", "input_text", profile));
    }

    @Test public void doesNotPrefillChoiceOrNumericFields() {
        Map<String,String> profile = profile();
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("email", "multi_value_single_select", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("experience", "input_number", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("skills", "multi_value_multi_select", profile));
    }

    @Test public void supportsOnlyTextualDraftFieldsAndLeavesChoicesForEmployerSite() {
        assertTrue(PublicAtsQuestionDraft.supportsEditableAnswer("input_text"));
        assertTrue(PublicAtsQuestionDraft.supportsEditableAnswer("input_email"));
        assertTrue(PublicAtsQuestionDraft.supportsEditableAnswer("input_phone"));
        assertTrue(PublicAtsQuestionDraft.supportsEditableAnswer("textarea"));
        assertFalse(PublicAtsQuestionDraft.supportsEditableAnswer("multi_value_single_select"));
        assertFalse(PublicAtsQuestionDraft.supportsEditableAnswer("multi_value_multi_select"));
        assertFalse(PublicAtsQuestionDraft.supportsEditableAnswer("select"));
        assertFalse(PublicAtsQuestionDraft.supportsEditableAnswer("input_file"));
        assertFalse(PublicAtsQuestionDraft.supportsEditableAnswer("input_hidden"));
        assertFalse(PublicAtsQuestionDraft.supportsEditableAnswer("unknown_widget"));
    }

    @Test public void editedScreeningAnswersChangeTheExactApplicationFingerprint() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Gobinda Karmakar");
        String before = ApplicationDraftBuilder.fingerprint("job-123", fields, "Cover letter");
        fields.put(PublicAtsQuestionDraft.answerKey(1, 0), "Yes");
        String after = ApplicationDraftBuilder.fingerprint("job-123", fields, "Cover letter");
        assertNotEquals(before, after);
    }

    @Test public void missingAndOverlongProfileValuesAreHandledSafely() {
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("email", "input_text", null));
        Map<String,String> profile = new LinkedHashMap<>();
        profile.put("email", "x".repeat(2500));
        assertEquals(2000, PublicAtsQuestionDraft.suggestedAnswer("email", "input_text", profile).length());
    }
}
