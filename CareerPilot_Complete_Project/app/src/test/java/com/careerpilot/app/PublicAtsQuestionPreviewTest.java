package com.careerpilot.app;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class PublicAtsQuestionPreviewTest {
    @Test public void showsRequiredQuestionFieldTypeAndPublicChoices() {
        List<PublicAtsQuestionPreview.Field> fields = Arrays.asList(
            new PublicAtsQuestionPreview.Field("multi_value_single_select", Arrays.asList("Yes", "No")));
        String preview = PublicAtsQuestionPreview.format(Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Work authorization", true, fields)));
        assertTrue(preview.contains("Work authorization"));
        assertTrue(preview.contains("(Required)"));
        assertTrue(preview.contains("multi_value_single_select"));
        assertTrue(preview.contains("Yes / No"));
    }

    @Test public void optionalQuestionIsNotMarkedRequired() {
        String preview = PublicAtsQuestionPreview.format(Collections.singletonList(
            new PublicAtsQuestionPreview.Question("Preferred name", false, Collections.emptyList())));
        assertTrue(preview.contains("Preferred name"));
        assertFalse(preview.contains("(Required)"));
    }

    @Test public void previewCapsDisplayedQuestionsAndReportsRemainder() {
        List<PublicAtsQuestionPreview.Question> questions = new ArrayList<>();
        for (int i = 0; i < PublicAtsQuestionPreview.MAX_QUESTIONS; i++) {
            questions.add(new PublicAtsQuestionPreview.Question("Question " + i, false, null));
        }
        String preview = PublicAtsQuestionPreview.format(questions);
        assertTrue(preview.contains("Question 11"));
        assertFalse(preview.contains("Question 12"));
        assertTrue(preview.contains("88 more employer questions not shown"));
    }

    @Test public void stripsMarkupAndBoundsQuestionText() {
        String longLabel = new String(new char[400]).replace('\0', 'x');
        String preview = PublicAtsQuestionPreview.format(Collections.singletonList(
            new PublicAtsQuestionPreview.Question("<b>Consent</b> " + longLabel, true, null)));
        assertFalse(preview.contains("<b>"));
        assertTrue(preview.length() < 400);
    }

    @Test public void emptyQuestionListProducesNoPreview() {
        assertEquals("", PublicAtsQuestionPreview.format(Collections.emptyList()));
        assertEquals("", PublicAtsQuestionPreview.format(null));
    }
}
