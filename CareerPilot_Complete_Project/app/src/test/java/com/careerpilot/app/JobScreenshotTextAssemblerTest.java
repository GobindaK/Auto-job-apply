package com.careerpilot.app;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class JobScreenshotTextAssemblerTest {
    @Test public void joinsPagesInSelectionOrderAndRemovesOverlap() {
        String actual=JobScreenshotTextAssembler.assemble(Arrays.asList(
            "Company\nRole\nResponsibilities\nBuild APIs",
            "Role\nResponsibilities\nBuild APIs\nRequired skills\nC and Linux"));
        assertEquals("Company\nRole\nResponsibilities\nBuild APIs\nRequired skills\nC and Linux",actual);
    }

    @Test public void preservesRepeatedLinesWithinOnePage() {
        assertEquals("• Communicate\n• Communicate",
            JobScreenshotTextAssembler.assemble(Arrays.asList("• Communicate\n• Communicate")));
    }

    @Test public void handlesEmptyAndNullPages() {
        assertEquals("Job title",JobScreenshotTextAssembler.assemble(Arrays.asList(null," ","Job title")));
        assertEquals("",JobScreenshotTextAssembler.assemble(null));
    }

    @Test public void boundsOutput() {
        char[] chars=new char[JobScreenshotTextAssembler.MAX_CHARS+100];
        Arrays.fill(chars,'x');
        assertEquals(JobScreenshotTextAssembler.MAX_CHARS,
            JobScreenshotTextAssembler.assemble(Arrays.asList(new String(chars))).length());
    }
}
