package org.example.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HashUtilTest {

    @Test
    void sha256Hex_isDeterministic_andMatchesKnownVector() {
        String input = "hello world";
        String expected = "b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9";
        String h1 = HashUtil.sha256Hex(input);
        String h2 = HashUtil.sha256Hex(input);
        assertEquals(expected, h1);
        assertEquals(h1, h2);
        assertEquals(64, h1.length());
        assertTrue(h1.matches("[0-9a-f]{64}"));
    }

    @Test
    void sha256Hex_handlesEmptyString() {
        String expectedEmpty = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
        assertEquals(expectedEmpty, HashUtil.sha256Hex(""));
    }
}
