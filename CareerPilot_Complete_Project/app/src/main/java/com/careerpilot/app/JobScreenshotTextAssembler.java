package com.careerpilot.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Joins OCR from ordered screenshots while suppressing repeated page headers/overlap lines. */
final class JobScreenshotTextAssembler {
    static final int MAX_CHARS = 100000;

    private JobScreenshotTextAssembler() { }

    static String assemble(List<String> pageTexts) {
        if (pageTexts == null || pageTexts.isEmpty()) return "";
        StringBuilder output = new StringBuilder();
        Set<String> linesSeenAcrossPages = new LinkedHashSet<>();
        for (String page : pageTexts) {
            if (page == null || page.trim().isEmpty()) continue;
            Set<String> linesOnThisPage = new LinkedHashSet<>();
            String[] lines = page.replace("\r\n", "\n").replace('\r', '\n').split("\n");
            for (String raw : lines) {
                String line = raw.trim().replaceAll("[\\t ]{2,}", " ");
                if (line.isEmpty()) continue;
                // Keep duplicate bullets within a page, but suppress identical lines repeated
                // across consecutive screenshots (common with overlapping scroll captures).
                if (linesOnThisPage.add(line) && linesSeenAcrossPages.contains(line)) continue;
                linesSeenAcrossPages.add(line);
                if (output.length() + line.length() + 1 > MAX_CHARS) {
                    int remaining = MAX_CHARS - output.length();
                    if (remaining > 0) output.append(line, 0, Math.min(line.length(), remaining));
                    return output.toString().trim();
                }
                if (output.length() > 0) output.append('\n');
                output.append(line);
            }
            if (output.length() >= MAX_CHARS) break;
        }
        return output.toString().trim();
    }
}
