package com.careerpilot.ai.service;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

public class ScreenshotOcrServiceTest {
    @Test public void joinsOrderedPagesAndRemovesOverlap() {
        assertEquals("Header\nRole\nBuild systems\nRequired skills\nC Linux",
            ScreenshotOcrService.assemblePages(Arrays.asList(
                "Header\nRole\nBuild systems", "Role\nBuild systems\nRequired skills\nC Linux")));
    }
    @Test public void preservesRepeatedLinesOnSamePage() {
        assertEquals("Must communicate\nMust communicate",
            ScreenshotOcrService.assemblePages(Arrays.asList("Must communicate\nMust communicate")));
    }
    @Test public void capsText() {
        char[] chars = new char[ScreenshotOcrService.MAX_TEXT_CHARS + 50];
        Arrays.fill(chars, 'x');
        assertEquals(ScreenshotOcrService.MAX_TEXT_CHARS,
            ScreenshotOcrService.assemblePages(Arrays.asList(new String(chars))).length());
    }
}
