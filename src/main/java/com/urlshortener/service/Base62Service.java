package com.urlshortener.service;

import org.springframework.stereotype.Service;

/**
 * Base62 Encoding Service
 * Converts numeric IDs to Base62 strings for URL shortening
 * Character set: 0-9a-zA-Z (62 characters)
 */
@Service
public class Base62Service {

    private static final String BASE62_CHARS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = 62;

    /**
     * Encode a long ID to Base62 string
     * 
     * @param id The numeric ID to encode
     * @return Base62 encoded string
     */
    public String encode(long id) {
        if (id == 0) {
            return String.valueOf(BASE62_CHARS.charAt(0));
        }

        StringBuilder encoded = new StringBuilder();

        while (id > 0) {
            int remainder = (int) (id % BASE);
            encoded.append(BASE62_CHARS.charAt(remainder));
            id = id / BASE;
        }

        // Reverse the string since we built it backwards
        return encoded.reverse().toString();
    }

    /**
     * Decode a Base62 string back to a long ID
     * 
     * @param encoded The Base62 encoded string
     * @return The decoded numeric ID
     */
    public long decode(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            throw new IllegalArgumentException("Encoded string cannot be null or empty");
        }

        long decoded = 0;

        for (int i = 0; i < encoded.length(); i++) {
            char c = encoded.charAt(i);
            int value = BASE62_CHARS.indexOf(c);

            if (value == -1) {
                throw new IllegalArgumentException("Invalid character in Base62 string: " + c);
            }

            decoded = decoded * BASE + value;
        }

        return decoded;
    }
}
