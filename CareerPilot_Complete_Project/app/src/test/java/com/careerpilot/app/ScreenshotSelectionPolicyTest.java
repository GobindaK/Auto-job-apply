package com.careerpilot.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScreenshotSelectionPolicyTest {
    private static final int READ = 1;
    private static final int PERSISTABLE = 64;

    @Test public void requiresBothReadAndPersistableGrantFlags() {
        assertTrue(ScreenshotSelectionPolicy.hasPersistableReadGrant(READ | PERSISTABLE, READ, PERSISTABLE));
        assertFalse(ScreenshotSelectionPolicy.hasPersistableReadGrant(READ, READ, PERSISTABLE));
        assertFalse(ScreenshotSelectionPolicy.hasPersistableReadGrant(PERSISTABLE, READ, PERSISTABLE));
        assertFalse(ScreenshotSelectionPolicy.hasPersistableReadGrant(0, READ, PERSISTABLE));
    }

    @Test public void rejectsInvalidFlagDefinitions() {
        assertFalse(ScreenshotSelectionPolicy.hasPersistableReadGrant(READ | PERSISTABLE, 0, PERSISTABLE));
        assertFalse(ScreenshotSelectionPolicy.hasPersistableReadGrant(READ | PERSISTABLE, READ, 0));
    }
}
