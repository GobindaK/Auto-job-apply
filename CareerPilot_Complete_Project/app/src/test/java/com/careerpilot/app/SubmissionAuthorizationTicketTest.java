package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class SubmissionAuthorizationTicketTest {
    private static final String JOB = "ats:greenhouse:job-123";
    private static final String HASH = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test public void explicitApprovalIssuesBoundShortLivedTicket() {
        SubmissionAuthorizationTicket ticket =
            SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L, 60_000L);
        assertNotNull(ticket);
        assertEquals(61_000L, ticket.expiresAtMillis());
        assertTrue(ticket.consume(JOB, HASH, 1001L));
        assertFalse(ticket.consume(JOB, HASH, 1002L));
        assertTrue(ticket.isConsumed());
    }

    @Test public void noApprovalOrInvalidDataCannotIssueTicket() {
        assertNull(SubmissionAuthorizationTicket.issue(false, JOB, HASH, 1000L, 1000L));
        assertNull(SubmissionAuthorizationTicket.issue(true, "", HASH, 1000L, 1000L));
        assertNull(SubmissionAuthorizationTicket.issue(true, JOB, "not-a-digest", 1000L, 1000L));
        assertNull(SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L, 0L));
        assertNull(SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L,
            SubmissionAuthorizationTicket.MAX_VALIDITY_MILLIS + 1));
    }

    @Test public void wrongJobOrChangedDraftDoesNotConsumeApproval() {
        SubmissionAuthorizationTicket ticket =
            SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L, 10_000L);
        assertFalse(ticket.consume("ats:greenhouse:other-job", HASH, 1001L));
        assertFalse(ticket.consume(JOB, HASH.replace('a', 'b'), 1001L));
        assertFalse(ticket.isConsumed());
        assertFalse(ticket.isInvalidated());
        assertTrue(ticket.consume(JOB, HASH, 1001L));
    }

    @Test public void expiryPermanentlyInvalidatesTicket() {
        SubmissionAuthorizationTicket ticket =
            SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L, 5000L);
        assertFalse(ticket.consume(JOB, HASH, 6000L));
        assertTrue(ticket.isInvalidated());
        // A later wall-clock rollback or caller timestamp correction cannot revive approval.
        assertFalse(ticket.consume(JOB, HASH, 2000L));
        assertFalse(ticket.isConsumed());
    }

    @Test public void clockRollbackPermanentlyInvalidatesTicket() {
        SubmissionAuthorizationTicket ticket =
            SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L, 5000L);
        assertFalse(ticket.consume(JOB, HASH, 999L));
        assertTrue(ticket.isInvalidated());
        assertFalse(ticket.consume(JOB, HASH, 1001L));
    }

    @Test public void concurrentAttemptsCanConsumeOnlyOnce() throws Exception {
        final SubmissionAuthorizationTicket ticket =
            SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L, 10_000L);
        final boolean[] results = new boolean[2];
        Thread first = new Thread(() -> results[0] = ticket.consume(JOB, HASH, 1001L));
        Thread second = new Thread(() -> results[1] = ticket.consume(JOB, HASH, 1001L));
        first.start(); second.start(); first.join(); second.join();
        assertNotEquals(results[0], results[1]);
    }
}
