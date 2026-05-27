package com.snapurl.repository;

import com.snapurl.entity.UrlMapping;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for UrlMappingRepository
 */
@DataJpaTest
class UrlMappingRepositoryTest {

    @Autowired
    private UrlMappingRepository repository;

    @Test
    void testSaveAndFindById() {
        // Create entity
        UrlMapping url = new UrlMapping();
        url.setShortCode("test1");
        url.setLongUrl("https://example.com");

        // Save
        UrlMapping saved = repository.save(url);

        // Verify
        assertNotNull(saved.getId());
        assertEquals("test1", saved.getShortCode());
    }

    @Test
    void testFindByShortCode() {
        // Create and save
        UrlMapping url = new UrlMapping();
        url.setShortCode("abc123");
        url.setLongUrl("https://example.com/abc");
        repository.save(url);

        // Find
        Optional<UrlMapping> found = repository.findByShortCode("abc123");

        // Verify
        assertTrue(found.isPresent());
        assertEquals("https://example.com/abc", found.get().getLongUrl());
    }

    @Test
    void testExistsByShortCode() {
        // Create and save
        UrlMapping url = new UrlMapping();
        url.setShortCode("exists");
        url.setLongUrl("https://example.com");
        repository.save(url);

        // Check
        assertTrue(repository.existsByShortCode("exists"));
        assertFalse(repository.existsByShortCode("notexists"));
    }

    @Test
    void testCount() {
        long initialCount = repository.count();

        // Add 3 URLs
        for (int i = 0; i < 3; i++) {
            UrlMapping url = new UrlMapping();
            url.setShortCode("url" + i);
            url.setLongUrl("https://example.com/" + i);
            repository.save(url);
        }

        // Verify
        assertEquals(initialCount + 3, repository.count());
    }
}
