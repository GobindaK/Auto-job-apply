package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class SubmissionAuthorizationGateTest {
    private static final String JOB = "ats:greenhouse:job-123";
    private static final String HASH = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    private SubmissionAuthorizationTicket ticket() {
        return SubmissionAuthorizationTicket.issue(true, JOB, HASH, 1000L, 60_000L);
    }

    private SubmissionAuthorizationGate.Result authorize(boolean optedIn,
            boolean integration, boolean route, boolean complete, boolean recommended,
            int score, String approved, String current, SubmissionAuthorizationTicket ticket,
            String job, long now) {
        return SubmissionAuthorizationGate.authorize(optedIn, integration, route, complete,
            recommended, score, approved, current, ticket, job, now);
    }

    @Test public void requiresEveryPolicyConditionBeforeConsumingTicket() {
        SubmissionAuthorizationTicket ticket = ticket();
        assertEquals(SubmissionAuthorizationGate.Result.POLICY_DENIED,
            authorize(false, true, true, true, true, 90, HASH, HASH, ticket, JOB, 2000));
        assertFalse(ticket.isConsumed());
        assertEquals(SubmissionAuthorizationGate.Result.POLICY_DENIED,
            authorize(true, false, true, true, true, 90, HASH, HASH, ticket, JOB, 2000));
        assertFalse(ticket.isConsumed());
        assertEquals(SubmissionAuthorizationGate.Result.POLICY_DENIED,
            authorize(true, true, true, true, true, 69, HASH, HASH, ticket, JOB, 2000));
        assertFalse(ticket.isConsumed());
    }

    @Test public void consumesOnlyAfterPolicyAndExactJobDraftAuthorization() {
        SubmissionAuthorizationTicket ticket = ticket();
        assertEquals(SubmissionAuthorizationGate.Result.INVALID_OR_EXPIRED_AUTHORIZATION,
            authorize(true, true, true, true, true, 90, HASH, HASH, ticket,
                "different-job", 2000));
        assertFalse(ticket.isConsumed());
        assertEquals(SubmissionAuthorizationGate.Result.AUTHORIZED,
            authorize(true, true, true, true, true, 90, HASH, HASH, ticket, JOB, 2000));
        assertTrue(ticket.isConsumed());
        assertEquals(SubmissionAuthorizationGate.Result.INVALID_OR_EXPIRED_AUTHORIZATION,
            authorize(true, true, true, true, true, 90, HASH, HASH, ticket, JOB, 2001));
    }

    @Test public void nullTicketAndChangedDraftFailClosed() {
        assertEquals(SubmissionAuthorizationGate.Result.INVALID_OR_EXPIRED_AUTHORIZATION,
            authorize(true, true, true, true, true, 90, HASH, HASH, null, JOB, 2000));
        SubmissionAuthorizationTicket ticket = ticket();
        String changed = HASH.substring(0, 63) + "0";
        assertEquals(SubmissionAuthorizationGate.Result.POLICY_DENIED,
            authorize(true, true, true, true, true, 90, HASH, changed, ticket, JOB, 2000));
        assertFalse(ticket.isConsumed());
    }
}
