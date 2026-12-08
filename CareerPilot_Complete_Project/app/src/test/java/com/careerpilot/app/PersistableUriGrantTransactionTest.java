package com.careerpilot.app;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class PersistableUriGrantTransactionTest {
    @Test public void releasesPreviouslyAcquiredUrisWhenLaterGrantFails() {
        List<String> acquired = new ArrayList<>();
        List<String> released = new ArrayList<>();
        try {
            PersistableUriGrantTransaction.acquireAll(Arrays.asList("a", "b", "c"),
                new PersistableUriGrantTransaction.GrantOps<String>() {
                    @Override public void take(String uri) throws Exception {
                        if ("c".equals(uri)) throw new SecurityException("denied");
                        acquired.add(uri);
                    }
                    @Override public void release(String uri) { released.add(uri); }
                });
            fail("expected acquisition failure");
        } catch (Exception expected) {
            assertTrue(expected instanceof SecurityException);
            assertEquals(Arrays.asList("a", "b"), acquired);
            assertEquals(Arrays.asList("b", "a"), released);
        }
    }

    @Test public void completesWithoutReleasingWhenAllGrantsSucceed() throws Exception {
        List<String> acquired = new ArrayList<>();
        List<String> released = new ArrayList<>();
        PersistableUriGrantTransaction.acquireAll(Arrays.asList("a", "b"),
            new PersistableUriGrantTransaction.GrantOps<String>() {
                @Override public void take(String uri) { acquired.add(uri); }
                @Override public void release(String uri) { released.add(uri); }
            });
        assertEquals(Arrays.asList("a", "b"), acquired);
        assertTrue(released.isEmpty());
    }

    @Test public void cleanupFailureDoesNotHideOriginalGrantFailure() {
        try {
            PersistableUriGrantTransaction.acquireAll(Arrays.asList("a", "b"),
                new PersistableUriGrantTransaction.GrantOps<String>() {
                    @Override public void take(String uri) throws Exception {
                        if ("b".equals(uri)) throw new IllegalStateException("take failed");
                    }
                    @Override public void release(String uri) throws Exception {
                        throw new IllegalArgumentException("release failed");
                    }
                });
            fail("expected acquisition failure");
        } catch (Exception expected) {
            assertEquals("take failed", expected.getMessage());
        }
    }
}
