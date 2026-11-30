package com.careerpilot.app;

import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.font.PDFont;
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Prepends a local evidence index while retaining every original resume page. */
public final class TailoredResumePdfBuilder {
    private static final float MARGIN = 42f;
    private static final float MAX_WIDTH = PDRectangle.A4.getWidth() - (2 * MARGIN);

    private TailoredResumePdfBuilder() { }

    public static void create(File originalPdf, File outputPdf, TailoredResumePlanner.Plan plan)
        throws IOException {
        if (originalPdf == null || !originalPdf.isFile() || outputPdf == null || plan == null) {
            throw new IOException("The source resume or job evidence is unavailable.");
        }
        try (PDDocument document = PDDocument.load(originalPdf)) {
            if (document.getNumberOfPages() == 0) {
                throw new IOException("The source resume does not contain any pages.");
            }
            PDPage cover = new PDPage(PDRectangle.A4);
            document.getPages().insertBefore(cover, document.getPage(0));
            try (PDPageContentStream stream = new PDPageContentStream(document, cover)) {
                float y = PDRectangle.A4.getHeight() - 48f;
                y = paragraph(stream, PDType1Font.HELVETICA_BOLD, 18f, 22f,
                    "Job-focused resume copy", MARGIN, y);
                y -= 5f;

                String role = plan.jobTitle.isEmpty() ? "Not provided" : plan.jobTitle;
                String company = plan.company.isEmpty() ? "Not provided" : plan.company;
                y = paragraph(stream, PDType1Font.HELVETICA_BOLD, 11f, 15f,
                    "Target role: " + role, MARGIN, y);
                y = paragraph(stream, PDType1Font.HELVETICA, 10f, 14f,
                    "Company: " + company, MARGIN, y);
                y -= 8f;

                y = paragraph(stream, PDType1Font.HELVETICA_BOLD, 10f, 14f,
                    "Evidence index - local keyword overlap only", MARGIN, y);
                y = paragraph(stream, PDType1Font.HELVETICA, 9f, 12f,
                    "Terms below appear in both the supplied job description and extracted resume text. "
                        + "This is not an assessment of proficiency, eligibility or hiring likelihood.",
                    MARGIN, y);
                y -= 5f;

                y = paragraph(stream, PDType1Font.HELVETICA_BOLD, 10f, 14f,
                    "Terms appearing in both documents", MARGIN, y);
                String terms = plan.sharedTerms.isEmpty()
                    ? "No recognized shared skill terms were detected."
                    : String.join("  |  ", plan.sharedTerms);
                y = paragraph(stream, PDType1Font.HELVETICA, 9f, 12f, terms, MARGIN + 8f, y);
                y -= 6f;

                y = paragraph(stream, PDType1Font.HELVETICA_BOLD, 10f, 14f,
                    "Relevant excerpts copied from your resume", MARGIN, y);
                if (plan.sourceExcerpts.isEmpty()) {
                    y = paragraph(stream, PDType1Font.HELVETICA, 9f, 12f,
                        "No short source lines matched the recognized terms. Your original resume follows unchanged.",
                        MARGIN + 8f, y);
                } else {
                    int index = 1;
                    for (String excerpt : plan.sourceExcerpts) {
                        if (y < 100f) break;
                        y = paragraph(stream, PDType1Font.HELVETICA_BOLD, 9f, 12f,
                            "Source excerpt " + index, MARGIN + 8f, y);
                        y = paragraph(stream, PDType1Font.HELVETICA, 9f, 12f,
                            excerpt, MARGIN + 18f, y);
                        y -= 3f;
                        index++;
                    }
                }

                paragraph(stream, PDType1Font.HELVETICA, 8f, 10f,
                    "Generated on this device. No resume text was uploaded. Original resume pages follow this index.",
                    MARGIN, 52f);
            }
            document.save(outputPdf);
        }
    }

    private static float paragraph(PDPageContentStream stream, PDFont font, float size, float leading,
                                   String value, float x, float y) throws IOException {
        List<String> lines = wrap(font, size, sanitize(value), MAX_WIDTH - (x - MARGIN));
        stream.beginText();
        stream.setFont(font, size);
        stream.setLeading(leading);
        stream.newLineAtOffset(x, y);
        for (String line : lines) {
            stream.showText(line);
            stream.newLine();
        }
        stream.endText();
        return y - (lines.size() * leading);
    }

    private static List<String> wrap(PDFont font, float size, String text, float width) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (word.isEmpty()) continue;
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (font.getStringWidth(candidate) / 1000f * size <= width) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (current.length() > 0) lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (current.length() > 0) lines.add(current.toString());
        if (lines.isEmpty()) lines.add("");
        return lines;
    }

    /** Helvetica is WinAnsi; preserve supported characters and normalize common punctuation. */
    private static String sanitize(String value) {
        String source = value == null ? "" : value
            .replace('\u2018', '\'').replace('\u2019', '\'')
            .replace('\u201c', '"').replace('\u201d', '"')
            .replace('\u2013', '-').replace('\u2014', '-')
            .replace('\u2022', '-').replace('\u2026', '.')
            .replace('\u00a0', ' ');
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < source.length(); i++) {
            char ch = source.charAt(i);
            if ((ch >= 32 && ch <= 126) || (ch >= 160 && ch <= 255)) result.append(ch);
            else if (Character.isWhitespace(ch)) result.append(' ');
        }
        return result.toString().replaceAll("\\s+", " ").trim();
    }
}
