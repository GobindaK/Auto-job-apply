package com.careerpilot.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/** Per-job workspace state. Candidate resume/contact data deliberately is not part of this object. */
final class JobWorkspacePolicy {
    static final int MIN_REVIEWED_OCR_CHARS = 30;
    private JobWorkspacePolicy() {}

    static final class JobRecord {
        final String id;
        String originalUrl;
        String ocrText;
        String selectedProfileId;
        final List<String> screenshotUris = new ArrayList<>();

        JobRecord(String id, String originalUrl, String ocrText, String selectedProfileId,
                  List<String> screenshots) {
            this.id = id == null || id.trim().isEmpty() ? UUID.randomUUID().toString() : id.trim();
            this.originalUrl = safe(originalUrl);
            this.ocrText = safe(ocrText);
            this.selectedProfileId = safe(selectedProfileId);
            if (screenshots != null) for (String uri : screenshots) {
                if (uri != null && !uri.trim().isEmpty()) this.screenshotUris.add(uri.trim());
            }
        }
    }

    static boolean canCommitOcr(String text) {
        return text != null && text.trim().length() >= MIN_REVIEWED_OCR_CHARS;
    }

    /** Reject a failed picker result before changing any job-scoped state. */
    static boolean hasUsableScreenshotUri(List<String> selectedUris) {
        if (selectedUris == null) return false;
        for (String uri : selectedUris) {
            if (uri != null && !uri.trim().isEmpty()) return true;
        }
        return false;
    }

    /** Commits only reviewed text and valid screenshot references to the supplied job record. */
    static boolean commitReviewedOcr(JobRecord job, String reviewedText,
                                    List<String> selectedUris, boolean replace) {
        if (job == null || !canCommitOcr(reviewedText) || !hasUsableScreenshotUri(selectedUris)) return false;
        List<String> merged = mergeScreenshotUris(job.screenshotUris, selectedUris, replace);
        // The review editor is the canonical job description. Its initial value already
        // contains existing text plus any newly extracted OCR; append here would duplicate
        // old text whenever a user manually reordered or corrected the description.
        job.ocrText = reviewedText.trim();
        job.screenshotUris.clear();
        job.screenshotUris.addAll(merged);
        return true;
    }

    static List<String> mergeScreenshotUris(List<String> current, List<String> selected, boolean replace) {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        if (!replace && current != null) for (String item : current)
            if (item != null && !item.trim().isEmpty()) values.add(item.trim());
        if (selected != null) for (String item : selected)
            if (item != null && !item.trim().isEmpty()) values.add(item.trim());
        return new ArrayList<>(values);
    }

    private static String safe(String value) { return value == null ? "" : value.trim(); }
}
