package com.careerpilot.ai.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Semaphore;

@Service
public class ScreenshotOcrService {
    public static final int MAX_IMAGES = 12;
    public static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    public static final long MAX_TOTAL_BYTES = 24L * 1024 * 1024;
    public static final int MAX_TEXT_CHARS = 100_000;
    private static final long MAX_PIXELS = 12_000_000L;
    private final Semaphore ocrPermit = new Semaphore(1);

    public record Result(String text, int imageCount) {}

    public Result recognize(List<MultipartFile> uploads) {
        if (uploads == null || uploads.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one screenshot.");
        if (uploads.size() > MAX_IMAGES)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload no more than 12 screenshots.");

        long total = 0;
        for (MultipartFile upload : uploads) {
            if (upload == null || upload.isEmpty())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A screenshot is empty.");
            if (upload.getSize() > MAX_IMAGE_BYTES)
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Each screenshot must be 5 MB or smaller.");
            total += upload.getSize();
            if (total > MAX_TOTAL_BYTES)
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Screenshots must total 24 MB or less.");
            String type = upload.getContentType();
            if (type == null || !(type.equalsIgnoreCase("image/png") || type.equalsIgnoreCase("image/jpeg")))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use PNG or JPEG screenshots.");
        }

        if (!ocrPermit.tryAcquire())
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Another screenshot OCR request is being processed. Try again shortly.");
        Path directory = null;
        try {
            directory = Files.createTempDirectory("careerpilot-ocr-");
            List<String> pages = new ArrayList<>();
            int index = 0;
            long ocrStarted = System.nanoTime();
            long maxOcrNanos = TimeUnit.SECONDS.toNanos(80);
            for (MultipartFile upload : uploads) {
                Path original = directory.resolve("input-" + index + ".img");
                Path normalized = directory.resolve("normalized-" + index + ".png");
                Path outputBase = directory.resolve("ocr-" + index);
                Path processLog = directory.resolve("tesseract-" + index + ".log");
                upload.transferTo(original);

                try (ImageInputStream imageInput = ImageIO.createImageInputStream(original.toFile())) {
                    Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
                    if (!readers.hasNext())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A screenshot is not a supported PNG/JPEG image.");
                    ImageReader reader = readers.next();
                    try {
                        reader.setInput(imageInput, true, true);
                        int width = reader.getWidth(0), height = reader.getHeight(0);
                        if (width < 1 || height < 1 || (long) width * height > MAX_PIXELS)
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A screenshot is too large to process.");
                        BufferedImage image = reader.read(0);
                        try {
                            if (!ImageIO.write(image, "png", normalized.toFile()))
                                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not normalize screenshot.");
                        } finally {
                            image.flush();
                        }
                    } finally {
                        reader.dispose();
                    }
                }

                Process process;
                try {
                    process = new ProcessBuilder("tesseract", normalized.toString(), outputBase.toString(),
                            "-l", "eng", "--psm", "6")
                            .redirectErrorStream(true).redirectOutput(processLog.toFile()).start();
                } catch (IOException unavailable) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "Server OCR is temporarily unavailable.", unavailable);
                }
                long remainingNanos = maxOcrNanos - (System.nanoTime() - ocrStarted);
                if (remainingNanos <= 0) {
                    process.destroyForcibly();
                    throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                            "OCR exceeded the server processing time limit. Try fewer screenshots.");
                }
                boolean completed;
                try {
                    completed = process.waitFor(Math.min(TimeUnit.SECONDS.toNanos(15), remainingNanos),
                            TimeUnit.NANOSECONDS);
                } catch (InterruptedException interrupted) {
                    process.destroyForcibly();
                    throw interrupted;
                }
                if (!completed) {
                    process.destroyForcibly();
                    process.waitFor(2, TimeUnit.SECONDS);
                    throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                            "OCR took too long. Try fewer or clearer screenshots.");
                }
                if (process.exitValue() != 0)
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OCR could not read a screenshot.");
                Path textFile = Path.of(outputBase + ".txt");
                if (Files.exists(textFile) && Files.size(textFile) > 300_000)
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "OCR text exceeded the processing limit.");
                pages.add(Files.exists(textFile) ? Files.readString(textFile, StandardCharsets.UTF_8) : "");
                index++;
            }
            String text = assemblePages(pages);
            if (text.trim().length() < 30)
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Very little readable text was found. Try clearer screenshots.");
            return new Result(text, uploads.size());
        } catch (ResponseStatusException expected) {
            throw expected;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "OCR was interrupted.");
        } catch (IOException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not process screenshots.");
        } finally {
            if (directory != null) {
                try (var files = Files.walk(directory)) {
                    files.sorted((a, b) -> b.compareTo(a)).forEach(path -> {
                        try { Files.deleteIfExists(path); } catch (IOException ignored) { }
                    });
                } catch (IOException ignored) { }
            }
            ocrPermit.release();
        }
    }

    static String assemblePages(List<String> pageTexts) {
        StringBuilder output = new StringBuilder();
        Set<String> seen = new LinkedHashSet<>();
        for (String page : pageTexts) {
            if (page == null || page.isBlank()) continue;
            Set<String> withinPage = new LinkedHashSet<>();
            for (String raw : page.replace("\r\n", "\n").replace('\r', '\n').split("\n")) {
                String line = raw.trim().replaceAll("[\\t ]{2,}", " ");
                if (line.isEmpty()) continue;
                if (withinPage.add(line) && seen.contains(line)) continue;
                seen.add(line);
                if (output.length() + line.length() + 1 > MAX_TEXT_CHARS) {
                    int remaining = MAX_TEXT_CHARS - output.length();
                    if (remaining > 0) output.append(line, 0, Math.min(line.length(), remaining));
                    return output.toString().trim();
                }
                if (output.length() > 0) output.append('\n');
                output.append(line);
            }
        }
        return output.toString().trim();
    }
}
