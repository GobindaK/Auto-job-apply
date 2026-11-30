package com.careerpilot.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Reads an HTTP response without allowing an unbounded body to exhaust app memory. */
final class BoundedHttpResponseReader {
    private BoundedHttpResponseReader() { }

    static String readUtf8(InputStream input, int maxBytes) throws IOException {
        if (input == null) return "";
        if (maxBytes < 0) throw new IllegalArgumentException("maxBytes must not be negative");
        ByteArrayOutputStream output = new ByteArrayOutputStream(Math.min(maxBytes, 8192));
        byte[] buffer = new byte[4096];
        int total = 0;
        while (true) {
            int requestSize = Math.min(buffer.length, maxBytes - total + 1);
            int count = input.read(buffer, 0, requestSize);
            if (count < 0) break;
            if (count == 0) continue;
            if (count > maxBytes - total) {
                throw new IOException("HTTP response exceeded the configured size limit.");
            }
            output.write(buffer, 0, count);
            total += count;
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }
}
