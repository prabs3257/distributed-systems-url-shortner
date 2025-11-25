package com.urlshortener.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Base62ServiceTest {

    private final Base62Service base62Service = new Base62Service();

    @Test
    void testEncode() {
        assertEquals("0", base62Service.encode(0));
        assertEquals("1", base62Service.encode(1));
        assertEquals("a", base62Service.encode(10));
        assertEquals("A", base62Service.encode(36));
        assertEquals("10", base62Service.encode(62));
        assertEquals("SRaC5p", base62Service.encode(9223372036854775807L)); // Long.MAX_VALUE
    }

    @Test
    void testDecode() {
        assertEquals(0, base62Service.decode("0"));
        assertEquals(1, base62Service.decode("1"));
        assertEquals(10, base62Service.decode("a"));
        assertEquals(36, base62Service.decode("A"));
        assertEquals(62, base62Service.decode("10"));
    }

    @Test
    void testEncodeDecodeRoundTrip() {
        long[] testValues = { 0, 1, 100, 1000, 10000, 100000, 1000000, Long.MAX_VALUE };

        for (long value : testValues) {
            String encoded = base62Service.encode(value);
            long decoded = base62Service.decode(encoded);
            assertEquals(value, decoded, "Round trip failed for " + value);
        }
    }

    @Test
    void testDecodeInvalidCharacter() {
        assertThrows(IllegalArgumentException.class, () -> {
            base62Service.decode("invalid!");
        });
    }

    @Test
    void testDecodeEmptyString() {
        assertThrows(IllegalArgumentException.class, () -> {
            base62Service.decode("");
        });
    }

    @Test
    void testDecodeNull() {
        assertThrows(IllegalArgumentException.class, () -> {
            base62Service.decode(null);
        });
    }
}
