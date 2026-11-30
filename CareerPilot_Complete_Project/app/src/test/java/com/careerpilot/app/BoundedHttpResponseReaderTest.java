package com.careerpilot.app;

import org.junit.Test;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

public class BoundedHttpResponseReaderTest {
    @Test public void readsUtf8WithinLimit() throws Exception {
        String value = "CareerPilot · नेटवर्क";
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        assertEquals(value, BoundedHttpResponseReader.readUtf8(new ByteArrayInputStream(bytes), bytes.length));
    }

    @Test public void rejectsBodyLargerThanLimit() {
        byte[] bytes = "12345".getBytes(StandardCharsets.UTF_8);
        assertThrows(IOException.class,
            () -> BoundedHttpResponseReader.readUtf8(new ByteArrayInputStream(bytes), 4));
    }

    @Test public void acceptsEmptyBodyAtZeroLimit() throws Exception {
        assertEquals("", BoundedHttpResponseReader.readUtf8(new ByteArrayInputStream(new byte[0]), 0));
    }

    @Test public void rejectsNegativeLimit() {
        assertThrows(IllegalArgumentException.class,
            () -> BoundedHttpResponseReader.readUtf8(new ByteArrayInputStream(new byte[0]), -1));
    }
}
