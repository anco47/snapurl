package com.snapurl.repository;

import com.snapurl.entity.UrlMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    /**
     * Find URL mapping by short code
     * @param shortCode The short code to search for
     * @return Optional containing UrlMapping if found, empty otherwise
     */
    Optional<UrlMapping> findByShortCode(String shortCode);

    /**
     * Find URL mapping by custom alias
     * @param customAlias The custom alias to search for
     * @return Optional containing UrlMapping if found, empty otherwise
     */
    Optional<UrlMapping> findByCustomAlias(String customAlias);

    /**
     * Check if a short code already exists
     * @param shortCode The short code to check
     * @return true if exists, false otherwise
     */
    boolean existsByShortCode(String shortCode);

    /**
     * Find URLs by tag (comma-separated string search)
     * @param tag The tag to search for
     * @return List of URLs containing this tag
     */
    @Query(value = "SELECT * FROM url_mappings " +
        "WHERE ',' || tags || ',' LIKE '%,' || :tag || ',%'",
        nativeQuery = true)
    List<UrlMapping> findByTag(@Param("tag") String tag);

    /**
     * Find URLs by long URL (check for duplicates)
     * @param longUrl The long URL to search for
     * @return Optional containing UrlMapping if found, empty otherwise
     */
    Optional<UrlMapping> findByLongUrl(String longUrl);
}
