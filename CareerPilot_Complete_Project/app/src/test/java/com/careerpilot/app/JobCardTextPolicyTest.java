package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class JobCardTextPolicyTest {
    @Test public void keepsShortDescriptionUnchanged() {
        assertEquals("Java and Linux", JobCardTextPolicy.preview(" Java  and\nLinux ", 40));
    }

    @Test public void truncatesAtWordBoundaryAndAddsEllipsis() {
        String preview = JobCardTextPolicy.preview("Senior network engineer with Linux and TCP/IP experience", 25);
        assertEquals("Senior network engineer…", preview);
        assertTrue(preview.length() <= 25);
    }

    @Test public void fallsBackToCharacterBoundaryForOneLongToken() {
        assertEquals("abcdefgh…", JobCardTextPolicy.preview("abcdefghijk", 9));
    }

    @Test public void handlesNullEmptyAndInvalidLimit() {
        assertEquals("", JobCardTextPolicy.preview(null, 20));
        assertEquals("", JobCardTextPolicy.preview("  ", 20));
        assertEquals("", JobCardTextPolicy.preview("description", 0));
    }

    @Test public void oneCharacterLimitReturnsEllipsisWhenTruncated() {
        assertEquals("…", JobCardTextPolicy.preview("long text", 1));
    }
}
