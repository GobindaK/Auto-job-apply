package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class JobCardTextPolicyTest {
    @Test public void keepsShortDescriptionAndNormalizesWhitespace() {
        assertEquals("Java and Linux", JobCardTextPolicy.preview(" Java  and\nLinux ", 40));
    }
    @Test public void truncatesAtWordBoundary() {
        String value = JobCardTextPolicy.preview("Senior network engineer with Linux and TCP/IP experience", 25);
        assertEquals("Senior network engineer…", value);
        assertTrue(value.length() <= 25);
    }
    @Test public void fallsBackForLongUnbrokenToken() {
        assertEquals("abcdefgh…", JobCardTextPolicy.preview("abcdefghijk", 9));
    }
    @Test public void handlesNullEmptyAndNonpositiveLimit() {
        assertEquals("", JobCardTextPolicy.preview(null, 20));
        assertEquals("", JobCardTextPolicy.preview("  ", 20));
        assertEquals("", JobCardTextPolicy.preview("text", 0));
    }
    @Test public void doesNotSplitSurrogatePairAtPreviewBoundary() {
        String preview = JobCardTextPolicy.preview("ABC😀XYZ", 5);
        assertEquals("ABC…", preview);
        assertTrue(preview.length() <= 5);
        assertFalse(Character.isHighSurrogate(preview.charAt(preview.length() - 2)));
    }
    @Test public void keepsCombiningAccentWithItsBase() {
        String preview = JobCardTextPolicy.preview("ABCDEe\u0301XYZ", 7);
        assertEquals("ABCDE…", preview);
        assertTrue(preview.length() <= 7);
    }
    @Test public void keepsEmojiJoinerSequenceTogether() {
        String preview = JobCardTextPolicy.preview("ABCDE👩‍💻XYZ", 9);
        assertEquals("ABCDE…", preview);
        assertTrue(preview.length() <= 9);
    }
    @Test public void keepsSkinToneModifierWithEmojiBase() {
        String preview = JobCardTextPolicy.preview("ABCDE👍🏽XYZ", 8);
        assertEquals("ABCDE…", preview);
        assertTrue(preview.length() <= 8);
    }
    @Test public void keepsRegionalIndicatorsAsFlagPairs() {
        String preview = JobCardTextPolicy.preview("ABCDE🇮🇳XYZ", 8);
        assertEquals("ABCDE…", preview);
        assertTrue(preview.length() <= 8);
    }
    @Test public void keepsVariationSelectorWithItsBase() {
        String preview = JobCardTextPolicy.preview("ABCDE✈️XYZ", 7);
        assertEquals("ABCDE…", preview);
        assertTrue(preview.length() <= 7);
    }
    @Test public void keepsEmojiTagSequenceWithItsBase() {
        String preview = JobCardTextPolicy.preview("ABCDE🏴\uDB40\uDC67\uDB40\uDC62\uDB40\uDC7FXYZ", 10);
        assertEquals("ABCDE…", preview);
        assertTrue(preview.length() <= 10);
    }
    @Test public void screenReaderPreviewNormalizesShortDescriptions() {
        assertEquals("Job description: C++ and Linux",
            JobCardTextPolicy.accessibilityPreview(" C++  and\\nLinux "));
    }
    @Test public void screenReaderPreviewUsesHelpfulFallbackForMissingText() {
        assertEquals("Job description not provided.", JobCardTextPolicy.accessibilityPreview("  "));
        assertEquals("Job description not provided.", JobCardTextPolicy.accessibilityPreview(null));
    }
    @Test public void screenReaderPreviewBoundsVeryLongTextAndExplainsEditPath() {
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < 1200; i++) source.append("networking ");
        String preview = JobCardTextPolicy.accessibilityPreview(source.toString());
        assertTrue(preview.codePointCount(0, preview.length()) < 650);
        assertTrue(preview.contains("Further text is available in Edit details."));
        assertTrue(preview.startsWith("Job description preview: "));
    }
    @Test public void screenReaderPreviewNeverCutsInsideSupplementaryCharacter() {
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < 519; i++) source.append('a');
        source.append("😀tail");
        String preview = JobCardTextPolicy.accessibilityPreview(source.toString());
        assertTrue(preview.contains("… Further text"));
        assertFalse(preview.contains("�"));
    }
    @Test public void oneCharacterLimitReturnsEllipsis() {
        assertEquals("…", JobCardTextPolicy.preview("long text", 1));
    }
}
