package com.careerpilot.app;

/** Fail-closed routing for screenshot picker results after Android activity recreation. */
final class ScreenshotPickerTargetPolicy {
    private ScreenshotPickerTargetPolicy() { }

    static boolean canProcess(boolean jobScoped, String targetJobId) {
        return !jobScoped || (targetJobId != null && !targetJobId.trim().isEmpty());
    }
}
