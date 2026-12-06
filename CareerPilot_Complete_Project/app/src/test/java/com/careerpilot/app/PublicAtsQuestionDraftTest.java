package com.careerpilot.app;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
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
        assertEquals("Gobinda Karmakar", PublicAtsQuestionDraft.suggestedAnswer("full_name", "input_text", profile));
        assertEquals("gobinda@example.com", PublicAtsQuestionDraft.suggestedAnswer("email", "input_email", profile));
        assertEquals("+91 90000 00000", PublicAtsQuestionDraft.suggestedAnswer("phone_number", "input_phone", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("notice_period", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("experience", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("skills", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("full_name", "input_email", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("email", "input_phone", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("phone", "input_email", profile));
    }

    @Test public void mapsSplitNameFieldsOnlyFromSavedFullName() {
        Map<String,String> profile = profile();
        assertEquals("Gobinda", PublicAtsQuestionDraft.suggestedAnswer("first_name", "input_text", profile));
        assertEquals("Karmakar", PublicAtsQuestionDraft.suggestedAnswer("last_name", "input_text", profile));
        assertEquals("Gobinda", PublicAtsQuestionDraft.suggestedAnswer("given_name", "textarea", profile));
        assertEquals("Karmakar", PublicAtsQuestionDraft.suggestedAnswer("family_name", "input_textarea", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("first_name", "input_email", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("last_name", "multi_value_single_select", profile));

        profile.put("fullName", "SingleName");
        assertEquals("SingleName", PublicAtsQuestionDraft.suggestedAnswer("first_name", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("last_name", "input_text", profile));
        profile.put("fullName", "   ");
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("first_name", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("last_name", "input_text", profile));
    }

    @Test public void normalizesUnicodeWhitespaceAndControlCharactersWithoutBreakingEmail() {
        Map<String,String> profile = profile();
        profile.put("fullName", "  Gobinda\u00a0Karmakar\u2003 ");
        assertEquals("Gobinda Karmakar",
            PublicAtsQuestionDraft.suggestedAnswer("full_name", "input_text", profile));
        assertEquals("Gobinda", PublicAtsQuestionDraft.suggestedAnswer("forename", "input_text", profile));
        assertEquals("Karmakar", PublicAtsQuestionDraft.suggestedAnswer("surname", "input_text", profile));

        profile.put("fullName", "Gobinda\\r\\nKarmakar");
        assertEquals("Gobinda Karmakar",
            PublicAtsQuestionDraft.suggestedAnswer("full_name", "input_text", profile));
        assertEquals("Gobinda", PublicAtsQuestionDraft.suggestedAnswer("givenname", "input_text", profile));
        assertEquals("Karmakar", PublicAtsQuestionDraft.suggestedAnswer("familyname", "input_text", profile));

        profile.put("email", "gobinda\\r\\n@example.com");
        assertEquals("gobinda@example.com",
            PublicAtsQuestionDraft.suggestedAnswer("email", "input_email", profile));
        profile.put("email", "gobinda\u00a0@example.com");
        assertEquals("gobinda@example.com",
            PublicAtsQuestionDraft.suggestedAnswer("email", "input_email", profile));

        profile.put("phone", "+91\\r\\n90000\u00a000000");
        assertEquals("+91 90000 00000",
            PublicAtsQuestionDraft.suggestedAnswer("phone_number", "input_phone", profile));
    }

    @Test public void customEligibilityAndDemographicQuestionsRemainBlank() {
        Map<String,String> profile = profile();
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("work_authorization", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("visa_sponsorship", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("veteran_status", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("disability_status", "input_text", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("question_12345", "input_text", profile));
    }

    @Test public void profileSuggestionsNeverPopulateChoiceOrNumericFields() {
        Map<String,String> profile = profile();
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("email", "multi_value_single_select", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("experience", "input_number", profile));
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("skills", "multi_value_multi_select", profile));
    }

    @Test public void recognizesOnlyExplicitGreenhouseChoiceWidgets() {
        assertTrue(PublicAtsQuestionDraft.supportsSingleChoiceAnswer("multi_value_single_select"));
        assertTrue(PublicAtsQuestionDraft.supportsMultiChoiceAnswer("multi_value_multi_select"));
        assertTrue(PublicAtsQuestionDraft.supportsChoiceAnswer("multi_value_single_select"));
        assertFalse(PublicAtsQuestionDraft.supportsChoiceAnswer("select"));
        assertFalse(PublicAtsQuestionDraft.supportsChoiceAnswer("input_file"));
        assertFalse(PublicAtsQuestionDraft.supportsChoiceAnswer("input_hidden"));
        assertFalse(PublicAtsQuestionDraft.supportsChoiceAnswer("unknown_widget"));
    }

    @Test public void cleansOptionsByTrimmingRemovingDuplicatesAndBounding() {
        List<String> raw = Arrays.asList(" Yes ", "yes", "No", "", "  ", "Remote\nwork");
        assertEquals(Arrays.asList("Yes", "No", "Remote work"), PublicAtsQuestionDraft.cleanOptions(raw));
        List<String> many = new ArrayList<>();
        for (int i = 0; i < 70; i++) many.add("Option " + i);
        assertEquals(PublicAtsQuestionDraft.MAX_OPTIONS, PublicAtsQuestionDraft.cleanOptions(many).size());
        assertEquals(PublicAtsQuestionDraft.MAX_OPTION_CHARS,
            PublicAtsQuestionDraft.cleanOptions(Collections.singletonList("x".repeat(300))).get(0).length());
    }

    @Test public void singleChoiceEncodingAcceptsOnlyOneCurrentProviderOption() {
        List<String> options = Arrays.asList("Yes", "No");
        String encoded = PublicAtsQuestionDraft.encodeSelection(Arrays.asList("no", "Unknown", "YES"), options, false);
        assertEquals("3:Yes", encoded);
        assertEquals(Collections.singletonList("Yes"), PublicAtsQuestionDraft.decodeSelection(encoded, options, false));
    }

    @Test public void multiChoiceEncodingIsDeduplicatedAndUsesProviderOptionOrder() {
        List<String> options = Arrays.asList("Remote", "Hybrid", "On-site");
        String encoded = PublicAtsQuestionDraft.encodeSelection(
            Arrays.asList("On-site", "Remote", "Remote", "Unknown"), options, true);
        assertEquals("6:Remote7:On-site", encoded);
        assertEquals(Arrays.asList("Remote", "On-site"),
            PublicAtsQuestionDraft.decodeSelection(encoded, options, true));
    }

    @Test public void malformedOrStaleSelectionsAreRejected() {
        List<String> options = Arrays.asList("Yes", "No");
        assertTrue(PublicAtsQuestionDraft.decodeSelection("4:Yes", options, false).isEmpty());
        assertTrue(PublicAtsQuestionDraft.decodeSelection("6:Ignore", options, false).isEmpty());
        assertTrue(PublicAtsQuestionDraft.decodeSelection("x:Yes", options, false).isEmpty());
        assertTrue(PublicAtsQuestionDraft.decodeSelection("3:Yes", Collections.singletonList("No"), false).isEmpty());
        assertEquals(Collections.singletonList("Yes"),
            PublicAtsQuestionDraft.decodeSelection("3:Yes2:No", options, false));
    }

    @Test public void requiredSupportedQuestionAnswersAreReportedUntilUserSelectsOrEntersThem() {
        List<PublicAtsQuestionPreview.Field> fields = Arrays.asList(
            new PublicAtsQuestionPreview.Field("input_text", Collections.emptyList()),
            new PublicAtsQuestionPreview.Field("multi_value_single_select", Arrays.asList("Yes", "No")));
        List<PublicAtsQuestionPreview.Question> questions = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Work authorization", true, fields));
        Map<String,String> answers = new LinkedHashMap<>();
        answers.put(PublicAtsQuestionDraft.answerKey(0, 0), "Reviewed");
        assertEquals(Collections.singletonList("Employer question: Work authorization"),
            PublicAtsQuestionDraft.missingRequiredAnswers(questions, answers));
        answers.put(PublicAtsQuestionDraft.answerKey(0, 1),
            PublicAtsQuestionDraft.encodeSelection(Collections.singletonList("No"), Arrays.asList("Yes", "No"), false));
        assertTrue(PublicAtsQuestionDraft.missingRequiredAnswers(questions, answers).isEmpty());
    }

    @Test public void unsupportedRequiredFieldsRemainForEmployerSite() {
        List<PublicAtsQuestionPreview.Field> fields = Arrays.asList(
            new PublicAtsQuestionPreview.Field("input_file", Collections.emptyList()),
            new PublicAtsQuestionPreview.Field("input_hidden", Collections.emptyList()),
            new PublicAtsQuestionPreview.Field("unknown_widget", Collections.emptyList()));
        List<PublicAtsQuestionPreview.Question> questions = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Documents and declarations", true, fields));
        assertTrue(PublicAtsQuestionDraft.missingRequiredAnswers(questions, Collections.emptyMap()).isEmpty());
    }

    @Test public void emptyChoiceOptionsCannotCountAsAnAnswer() {
        assertFalse(PublicAtsQuestionDraft.hasAnswer("multi_value_single_select", "3:Yes", Collections.emptyList()));
        assertFalse(PublicAtsQuestionDraft.hasAnswer("multi_value_multi_select", "", Arrays.asList("A", "B")));
    }

    @Test public void requiredChoiceWithoutUsableOptionsRemainsForEmployerSite() {
        List<PublicAtsQuestionPreview.Field> fields = Collections.singletonList(
            new PublicAtsQuestionPreview.Field("multi_value_single_select", Collections.emptyList()));
        List<PublicAtsQuestionPreview.Question> questions = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Work authorization", true, fields));
        assertTrue(PublicAtsQuestionDraft.missingRequiredAnswers(questions, Collections.emptyMap()).isEmpty());
    }

    @Test public void editedChoiceAnswersChangeTheExactApplicationFingerprint() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Gobinda Karmakar");
        String before = ApplicationDraftBuilder.fingerprint("job-123", fields, "Cover letter");
        fields.put(PublicAtsQuestionDraft.answerKey(1, 0),
            PublicAtsQuestionDraft.encodeSelection(Collections.singletonList("Yes"), Arrays.asList("Yes", "No"), false));
        String after = ApplicationDraftBuilder.fingerprint("job-123", fields, "Cover letter");
        assertNotEquals(before, after);
    }

    @Test public void editedScreeningAnswersChangeTheExactApplicationFingerprint() {
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("fullName", "Gobinda Karmakar");
        String before = ApplicationDraftBuilder.fingerprint("job-123", fields, "Cover letter");
        fields.put(PublicAtsQuestionDraft.answerKey(1, 0), "Reviewed answer");
        String after = ApplicationDraftBuilder.fingerprint("job-123", fields, "Cover letter");
        assertNotEquals(before, after);
    }

    @Test public void missingAndOverlongProfileValuesAreHandledSafely() {
        assertEquals("", PublicAtsQuestionDraft.suggestedAnswer("email", "input_text", null));
        Map<String,String> profile = new LinkedHashMap<>();
        profile.put("email", "x".repeat(2500));
        assertEquals(2000, PublicAtsQuestionDraft.suggestedAnswer("email", "input_text", profile).length());
    }

    @Test public void schemaFingerprintIgnoresCosmeticWhitespaceAndProviderOptionOrder() {
        List<PublicAtsQuestionPreview.Question> first = Collections.singletonList(
            new PublicAtsQuestionPreview.Question(" Work authorization ", true, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("work_authorization", "multi_value_single_select",
                    Arrays.asList("Yes", "No")))));
        List<PublicAtsQuestionPreview.Question> equivalent = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("work   authorization", true, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("WORK_AUTHORIZATION", "MULTI_VALUE_SINGLE_SELECT",
                    Arrays.asList("No", "Yes", "yes")))));
        assertEquals(PublicAtsQuestionDraft.schemaFingerprint(first),
            PublicAtsQuestionDraft.schemaFingerprint(equivalent));
    }

    @Test public void schemaFingerprintChangesWhenQuestionSemanticsChange() {
        List<PublicAtsQuestionPreview.Question> baseline = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Work authorization", true, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("work_authorization", "multi_value_single_select",
                    Arrays.asList("Yes", "No")))));
        List<PublicAtsQuestionPreview.Question> optional = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Work authorization", false, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("work_authorization", "multi_value_single_select",
                    Arrays.asList("Yes", "No")))));
        List<PublicAtsQuestionPreview.Question> changedOptions = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Work authorization", true, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("work_authorization", "multi_value_single_select",
                    Arrays.asList("Yes", "No", "Need sponsorship")))));
        List<PublicAtsQuestionPreview.Question> changedType = Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Work authorization", true, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("work_authorization", "input_text",
                    Arrays.asList("Yes", "No")))));
        String fingerprint = PublicAtsQuestionDraft.schemaFingerprint(baseline);
        assertNotEquals(fingerprint, PublicAtsQuestionDraft.schemaFingerprint(optional));
        assertNotEquals(fingerprint, PublicAtsQuestionDraft.schemaFingerprint(changedOptions));
        assertNotEquals(fingerprint, PublicAtsQuestionDraft.schemaFingerprint(changedType));
    }

    @Test public void schemaFingerprintPreservesQuestionAndFieldOrder() {
        PublicAtsQuestionPreview.Question first = new PublicAtsQuestionPreview.Question(
            "First", true, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("first_name", "input_text", Collections.emptyList())));
        PublicAtsQuestionPreview.Question second = new PublicAtsQuestionPreview.Question(
            "Second", false, Collections.singletonList(
                new PublicAtsQuestionPreview.Field("email", "input_email", Collections.emptyList())));
        String ordered = PublicAtsQuestionDraft.schemaFingerprint(Arrays.asList(first, second));
        String reversed = PublicAtsQuestionDraft.schemaFingerprint(Arrays.asList(second, first));
        assertNotEquals(ordered, reversed);
    }


    @Test public void schemaFingerprintIsStableSha256ForEmptySchemas() {
        String empty = PublicAtsQuestionDraft.schemaFingerprint(Collections.emptyList());
        assertEquals(empty, PublicAtsQuestionDraft.schemaFingerprint(null));
        assertEquals(64, empty.length());
        assertTrue(empty.matches("[0-9a-f]{64}"));
    }

}
