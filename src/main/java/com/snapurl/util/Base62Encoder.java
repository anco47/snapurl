package com.snapurl.util;

/**
 * Base62 Encoder/Decoder for URL Shortening
 * Performance:
 *   - Encoding: O(log62(n)) - about 6 operations for 1 billion
 *   - Decoding: O(length) - linear in string length
 *   - Memory: O(1) - constant space
 */
public class Base62Encoder {

    /**
     * Base62 alphabet: 0-9, a-z, A-Z (lowercase before uppercase)
     *
     * Index mapping:
     *   '0' = 0,  '1' = 1,  ..., '9' = 9
     *   'a' = 10, 'b' = 11, ..., 'z' = 35
     *   'A' = 36, 'B' = 37, ..., 'Z' = 61
     *
     * Note: We use lowercase before uppercase for better readability
     * in URLs (most URLs are lowercase-heavy)
     */
    private static final String ALPHABET =
        "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private static final int BASE = 62;

    private static final int MIN_LENGTH = 4;

    /**
     * Encode a positive long integer to Base62 string
     *
     * Algorithm:
     *   1. Handle special case: 0 → "0"
     *   2. While id > 0:
     *      a. Get remainder: id % 62
     *      b. Map remainder to character from ALPHABET
     *      c. Append character to result
     *      d. Divide id by 62 (integer division)
     *   3. Reverse the result string
     *
     * Example walkthrough for encode(125):
     *   Step 1: 125 % 62 = 1  → '1', id = 125 / 62 = 2
     *   Step 2: 2 % 62 = 2    → '2', id = 2 / 62 = 0
     *   Step 3: Reverse "12"  → "21"
     *
     * @param id Positive integer to encode (must be >= 0)
     * @return Base62 encoded string
     * @throws IllegalArgumentException if id is negative
     */
    public static String encode(long id) {
        // Validation
        if (id < 0) {
            throw new IllegalArgumentException(
                "ID must be non-negative. Got: " + id
            );
        }

        // Special case: 0 encodes to "0000" (padded)
        if (id == 0) {
            return "0000";
        }

        // Build the encoded string in reverse order
        StringBuilder encoded = new StringBuilder();

        while (id > 0) {
            // Get remainder (0-61)
            int remainder = (int) (id % BASE);

            // Map remainder to character and append
            encoded.append(ALPHABET.charAt(remainder));

            // Integer division by base
            id = id / BASE;
        }

        // Reverse to get correct order
        String result = encoded.reverse().toString();

        // Pad to minimum length (database constraint)
        while (result.length() < MIN_LENGTH) {
            result = "0" + result;
        }

        return result;
    }

    /**
     * Decode a Base62 string back to long integer
     *
     * Algorithm:
     *   1. Start with result = 0
     *   2. For each character (left to right):
     *      a. Multiply result by 62
     *      b. Add character's index in ALPHABET
     *   3. Return final result
     *
     * Example walkthrough for decode("21"):
     *   Step 1: result = 0
     *   Step 2: char '2' → index 2
     *           result = 0 * 62 + 2 = 2
     *   Step 3: char '1' → index 1
     *           result = 2 * 62 + 1 = 125
     *
     * Mathematical explanation:
     *   "21" in Base62 = 2 * 62^1 + 1 * 62^0
     *                  = 2 * 62 + 1 * 1
     *                  = 124 + 1
     *                  = 125
     *
     * @param code Base62 encoded string
     * @return Original long integer
     * @throws IllegalArgumentException if code is null, empty, or contains invalid characters
     */
    public static long decode(String code) {
        // Validation
        if (code == null || code.isEmpty()) {
            throw new IllegalArgumentException(
                "Code cannot be null or empty"
            );
        }

        long result = 0;

        // Process each character from left to right
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);

            // Find character's index in alphabet
            int index = ALPHABET.indexOf(c);

            // Check for invalid character
            if (index == -1) {
                throw new IllegalArgumentException(
                    "Invalid character in code: '" + c + "' at position " + i
                );
            }

            // Overflow check
            if (result > (Long.MAX_VALUE - index) / BASE) {
                throw new IllegalArgumentException("Base62 string too large to fit in long: " + code);
            }

            // Multiply by base and add character value
            // This is equivalent to: result * 62^(n-i) + index * 62^(n-i-1)
            result = result * BASE + index;
        }

        return result;
    }

    /**
     * Validate if a string is a valid Base62 encoded string
     *
     * @param code String to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidBase62(String code) {
        if (code == null || code.isEmpty()) {
            return false;
        }

        // Check each character
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (ALPHABET.indexOf(c) == -1) {
                return false;
            }
        }

        return true;
    }

    /**
     * Get the maximum ID that can be encoded in a given length
     *
     * Useful for capacity planning:
     *   4 chars: 62^4 = 14,776,336 URLs
     *   6 chars: 62^6 = 56,800,235,584 URLs
     *   8 chars: 62^8 = 218,340,105,584,896 URLs
     *
     * @param length Desired code length
     * @return Maximum ID encodable in that length
     */
    public static long getMaxIdForLength(int length) {
        return (long) Math.pow(BASE, length) - 1;
    }

    /**
     * Get the length of encoded string for a given ID
     *
     * @param id ID to check
     * @return Length of Base62 encoded string
     */
    public static int getEncodedLength(long id) {
        if (id == 0) return 1;
        return (int) Math.ceil(Math.log(id + 1) / Math.log(BASE));
    }
}
