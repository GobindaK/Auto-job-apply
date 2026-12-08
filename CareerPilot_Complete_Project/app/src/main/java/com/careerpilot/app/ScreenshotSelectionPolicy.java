package com.careerpilot.app;

/** Guards job screenshot import against URI grants that disappear after the picker closes. */
final class ScreenshotSelectionPolicy {
    private ScreenshotSelectionPolicy() { }

    static boolean hasPersistableReadGrant(int resultFlags, int readFlag, int persistableFlag) {
        return readFlag != 0 && persistableFlag != 0
            && (resultFlags & readFlag) == readFlag
            && (resultFlags & persistableFlag) == persistableFlag;
    }
}
