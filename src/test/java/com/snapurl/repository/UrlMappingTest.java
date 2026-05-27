package com.snapurl.repository;

import com.snapurl.entity.UrlMapping;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for UrlMapping entity helper methods
 */
class UrlMappingTest {

    @Test
    void isAccessible_ReturnsTrueForActiveNonExpiredUrl() {
        UrlMapping mapping = new UrlMapping();
        mapping.setShortCode("abc123");
        mapping.setLongUrl("https://example.com");
        mapping.setIsActive(true);
        mapping.setExpiresAt(LocalDateTime.now().plusHours(1));

        assertFalse(mapping.isExpired());
        assertTrue(mapping.isAccessible());
    }

    @Test
    void isAccessible_ReturnsTrueWhenNoExpiration() {
        UrlMapping mapping = new UrlMapping();
        mapping.setShortCode("noexp1");
        mapping.setLongUrl("https://example.com/never-expires");
        mapping.setIsActive(true);
        mapping.setExpiresAt(null);

        assertFalse(mapping.isExpired());
        assertTrue(mapping.isAccessible());
    }

    @Test
    void isAccessible_ReturnsFalseForExpiredUrl() {
        UrlMapping mapping = new UrlMapping();
        mapping.setShortCode("expired1");
        mapping.setLongUrl("https://example.com/expired");
        mapping.setIsActive(true);
        mapping.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        assertTrue(mapping.isExpired());
        assertFalse(mapping.isAccessible());
    }

    @Test
    void isAccessible_ReturnsFalseWhenInactiveEvenIfNotExpired() {
        UrlMapping mapping = new UrlMapping();
        mapping.setShortCode("inactive1");
        mapping.setLongUrl("https://example.com/inactive");
        mapping.setIsActive(false);
        mapping.setExpiresAt(LocalDateTime.now().plusHours(1));

        assertFalse(mapping.isExpired());
        assertFalse(mapping.isAccessible());
    }

    @Test
    void defaultValues_AreSetCorrectly() {
        UrlMapping mapping = new UrlMapping();

        assertTrue(mapping.getIsActive());
        assertEquals(0L, mapping.getClickCount());
        assertNotNull(mapping.getCreatedAt());
        assertNotNull(mapping.getUpdatedAt());
    }
}

