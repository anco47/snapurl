package com.snapurl.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Base62EncoderTest {

    /**
     * Test basic encoding functionality
     */
    @Test
    void testEncode_BasicCases() {
        // Test small numbers (padded to 4 characters)
        assertEquals("0000", Base62Encoder.encode(0));
        assertEquals("0001", Base62Encoder.encode(1));
        assertEquals("0009", Base62Encoder.encode(9));
        assertEquals("000a", Base62Encoder.encode(10));   // lowercase 'a' = 10
        assertEquals("000z", Base62Encoder.encode(35));   // lowercase 'z' = 35
        assertEquals("000A", Base62Encoder.encode(36));   // uppercase 'A' = 36
        assertEquals("000Z", Base62Encoder.encode(61));   // uppercase 'Z' = 61

        // Test number at boundary (62 = "10" in Base62, padded to "0010")
        assertEquals("0010", Base62Encoder.encode(62));

        // Test larger numbers
        assertEquals("0021", Base62Encoder.encode(125));
        assertEquals("4c92", Base62Encoder.encode(1000000));  // No padding needed (4+ chars)
    }

    /**
     * Test basic decoding functionality
     */
    @Test
    void testDecode_BasicCases() {
        // Test small codes (with and without padding)
        assertEquals(0, Base62Encoder.decode("0"));
        assertEquals(0, Base62Encoder.decode("0000"));
        assertEquals(1, Base62Encoder.decode("1"));
        assertEquals(1, Base62Encoder.decode("0001"));
        assertEquals(9, Base62Encoder.decode("9"));
        assertEquals(10, Base62Encoder.decode("a"));   // lowercase 'a' = 10
        assertEquals(10, Base62Encoder.decode("000a"));
        assertEquals(35, Base62Encoder.decode("z"));   // lowercase 'z' = 35
        assertEquals(36, Base62Encoder.decode("A"));   // uppercase 'A' = 36
        assertEquals(61, Base62Encoder.decode("Z"));   // uppercase 'Z' = 61

        // Test larger codes
        assertEquals(62, Base62Encoder.decode("10"));
        assertEquals(62, Base62Encoder.decode("0010"));
        assertEquals(125, Base62Encoder.decode("21"));
        assertEquals(1000000, Base62Encoder.decode("4c92"));
    }

    /**
     * Test round-trip: encode then decode should return original value
     */
    @Test
    void testRoundTrip_EncodeThenDecode() {
        long[] testValues = {
            0L, 1L, 10L, 62L, 125L, 1000L, 10000L,
            1000000L, 1000000000L, Long.MAX_VALUE / 2
        };

        for (long value : testValues) {
            String encoded = Base62Encoder.encode(value);
            long decoded = Base62Encoder.decode(encoded);
            assertEquals(value, decoded,
                "Round-trip failed for value: " + value +
                " (encoded as: " + encoded + ")");
        }
    }

    /**
     * Test round-trip: decode then encode should return original string
     */
    @Test
    void testRoundTrip_DecodeThenEncode() {
        // Use padded versions for codes that need it
        String[] testCodes = {
            "0000", "0001", "0009", "000a", "000z", "000A", "000Z",
            "0010", "4c92", "15ftGg", "azL8n0y58m7"
        };

        for (String code : testCodes) {
            long decoded = Base62Encoder.decode(code);
            String encoded = Base62Encoder.encode(decoded);
            assertEquals(code, encoded,
                "Round-trip failed for code: " + code);
        }
    }

    /**
     * Test encoding negative numbers should throw exception
     */
    @Test
    void testEncode_NegativeNumber_ThrowsException() {
        Exception exception = assertThrows(
            IllegalArgumentException.class,
            () -> Base62Encoder.encode(-1)
        );

        assertTrue(exception.getMessage().contains("non-negative"));
    }

    /**
     * Test decoding null should throw exception
     */
    @Test
    void testDecode_Null_ThrowsException() {
        assertThrows(
            IllegalArgumentException.class,
            () -> Base62Encoder.decode(null)
        );
    }

    /**
     * Test decoding empty string should throw exception
     */
    @Test
    void testDecode_EmptyString_ThrowsException() {
        assertThrows(
            IllegalArgumentException.class,
            () -> Base62Encoder.decode("")
        );
    }

    /**
     * Test decoding invalid characters should throw exception
     */
    @Test
    void testDecode_InvalidCharacters_ThrowsException() {
        // Test special characters
        assertThrows(
            IllegalArgumentException.class,
            () -> Base62Encoder.decode("abc-123")  // Contains '-'
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> Base62Encoder.decode("test@123")  // Contains '@'
        );

        // Test space
        assertThrows(
            IllegalArgumentException.class,
            () -> Base62Encoder.decode("ab cd")
        );
    }

    /**
     * Test validation of Base62 strings
     */
    @Test
    void testIsValidBase62() {
        // Valid codes
        assertTrue(Base62Encoder.isValidBase62("0"));
        assertTrue(Base62Encoder.isValidBase62("abc123"));
        assertTrue(Base62Encoder.isValidBase62("4c92"));
        assertTrue(Base62Encoder.isValidBase62("azL8n0y58m7"));

        // Invalid codes
        assertFalse(Base62Encoder.isValidBase62(null));
        assertFalse(Base62Encoder.isValidBase62(""));
        assertFalse(Base62Encoder.isValidBase62("abc-123"));
        assertFalse(Base62Encoder.isValidBase62("test@"));
        assertFalse(Base62Encoder.isValidBase62("hello world"));
    }

    /**
     * Test capacity calculation for different code lengths
     */
    @Test
    void testGetMaxIdForLength() {
        // 1 character: 62 values (0-61)
        assertEquals(61L, Base62Encoder.getMaxIdForLength(1));

        // 2 characters: 62^2 - 1 = 3,843
        assertEquals(3843L, Base62Encoder.getMaxIdForLength(2));

        // 4 characters: 62^4 - 1 = 14,776,335
        assertEquals(14776335L, Base62Encoder.getMaxIdForLength(4));

        // 6 characters: 62^6 - 1 = 56,800,235,583
        assertEquals(56800235583L, Base62Encoder.getMaxIdForLength(6));
    }

    /**
     * Test getting encoded length for IDs
     */
    @Test
    void testGetEncodedLength() {
        assertEquals(1, Base62Encoder.getEncodedLength(0));
        assertEquals(1, Base62Encoder.getEncodedLength(1));
        assertEquals(1, Base62Encoder.getEncodedLength(61));
        assertEquals(2, Base62Encoder.getEncodedLength(62));
        assertEquals(2, Base62Encoder.getEncodedLength(3843));
        assertEquals(3, Base62Encoder.getEncodedLength(3844));
        assertEquals(4, Base62Encoder.getEncodedLength(1000000));
    }

    /**
     * Test realistic URL shortener scenarios
     */
    @Test
    void testRealisticScenarios() {
        // Scenario 1: First 100 URLs (padded to 4 characters)
        for (long id = 1; id <= 100; id++) {
            String code = Base62Encoder.encode(id);
            assertEquals(4, code.length(),
                "First 100 IDs should be padded to 4 characters");
        }

        // Scenario 2: After 1 million URLs
        String millionthCode = Base62Encoder.encode(1000000);
        assertEquals(4, millionthCode.length(),
            "1 millionth URL should be 4 characters");

        // Scenario 3: After 1 billion URLs
        String billionthCode = Base62Encoder.encode(1000000000);
        assertEquals(6, billionthCode.length(),
            "1 billionth URL should be 6 characters");
    }

    /**
     * Test case sensitivity
     */
    @Test
    void testCaseSensitivity() {
        // 'a' (lowercase) = 10
        // 'A' (uppercase) = 36
        // These should be different!

        long lowerA = Base62Encoder.decode("a");
        long upperA = Base62Encoder.decode("A");

        assertNotEquals(upperA, lowerA,
            "Uppercase and lowercase should decode to different values");

        assertEquals(10, lowerA);
        assertEquals(36, upperA);
    }
}
