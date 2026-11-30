package com.careerpilot.app;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class SharedPayloadAssemblerTest {
    private static final String SEND = "android.intent.action.SEND";
    private static final String SEND_MULTIPLE = "android.intent.action.SEND_MULTIPLE";
    private static final String VIEW = "android.intent.action.VIEW";
    private static final String PROCESS_TEXT = "android.intent.action.PROCESS_TEXT";

    @Test public void acceptsSendMultipleAndCombinesTextHtmlAndGrantedTextStreams() {
        String url = "https://www.linkedin.com/jobs/view/123456";
        String payload = SharedPayloadAssembler.assemble(SEND_MULTIPLE,
            "Senior Network Engineer", "<p>Acme · Bengaluru</p>",
            "Senior Network Engineer", "", "",
            Arrays.asList("Requirements: C, Linux, TCP/IP", url));
        JobShareParser.ParsedJob parsed = JobShareParser.parse(payload, "Senior Network Engineer");
        assertNotNull(parsed);
        assertEquals(url, parsed.url);
        assertEquals("Acme", parsed.company);
        assertTrue(parsed.description.contains("Requirements: C, Linux, TCP/IP"));
    }

    @Test public void viewIntentUsesOnlyItsExplicitDataUri() {
        String url = "https://www.naukri.com/job-listings-network-engineer-123";
        String payload = SharedPayloadAssembler.assemble(VIEW, "unrelated text", "<b>ignored</b>",
            "ignored subject", url, "ignored selection", Collections.emptyList());
        assertEquals(url, payload);
        assertNotNull(JobShareParser.parse(payload, ""));
    }

    @Test public void processTextImportsSelectedJobLink() {
        String url = "https://www.linkedin.com/jobs/view/987654";
        String payload = SharedPayloadAssembler.assemble(PROCESS_TEXT, "", "", "",
            "ignored", "Selected role: Network Engineer " + url, null);
        assertTrue(payload.contains("Selected role: Network Engineer"));
        assertNotNull(JobShareParser.parse(payload, ""));
    }

    @Test public void repeatedClipAndStreamTextIsAddedOnlyOnce() {
        String repeated = "https://www.linkedin.com/jobs/view/123";
        String payload = SharedPayloadAssembler.assemble(SEND_MULTIPLE, repeated, repeated,
            "", "", "", Arrays.asList(repeated, "Additional details"));
        assertEquals(1, occurrences(payload, repeated));
        assertTrue(payload.contains("Additional details"));
    }

    @Test public void unsupportedActionsAreRejected() {
        assertFalse(SharedPayloadAssembler.supportsAction("android.intent.action.DELETE"));
        assertEquals("", SharedPayloadAssembler.assemble("android.intent.action.DELETE",
            "https://www.linkedin.com/jobs/view/123", "", "", "", "", null));
    }

    @Test public void assembledPayloadIsBounded() {
        StringBuilder builder = new StringBuilder(SharedPayloadAssembler.MAX_CHARS + 5000);
        for (int i = 0; i < SharedPayloadAssembler.MAX_CHARS + 5000; i++) builder.append('x');
        String payload = SharedPayloadAssembler.assemble(SEND, builder.toString(), "", "", "", "", null);
        assertEquals(SharedPayloadAssembler.MAX_CHARS, payload.length());
    }

    @Test public void binaryAndUnknownMimeTypesAreRejected() {
        assertFalse(SharedPayloadAssembler.isSupportedTextMime("application/pdf"));
        assertFalse(SharedPayloadAssembler.isSupportedTextMime("image/png"));
        assertFalse(SharedPayloadAssembler.isSupportedTextMime(null));
        assertTrue(SharedPayloadAssembler.isSupportedTextMime("text/plain; charset=UTF-8"));
    }

    @Test public void viewIntentDoesNotImportUnrelatedSharedExtras() {
        String payload = SharedPayloadAssembler.assemble(VIEW, "", "", "share subject",
            "https://www.linkedin.com/jobs/view/321", "", null);
        assertFalse(payload.contains("share subject"));
        assertTrue(payload.startsWith("https://www.linkedin.com/jobs/view/321"));
    }

    private int occurrences(String text, String value) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(value, index)) >= 0) {
            count++;
            index += value.length();
        }
        return count;
    }
}
