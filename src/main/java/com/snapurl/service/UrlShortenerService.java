package com.snapurl.service;

import com.snapurl.dto.ShortenUrlRequest;
import com.snapurl.dto.ShortenUrlResponse;
import com.snapurl.entity.UrlMapping;
import com.snapurl.exception.UrlNotFoundException;
import com.snapurl.repository.UrlMappingRepository;
import com.snapurl.util.Base62Encoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class UrlShortenerService {

    private static final Logger log = LoggerFactory.getLogger(UrlShortenerService.class);

    private final UrlMappingRepository repository;
    private final StringRedisTemplate redisTemplate;

    @Value("${snapurl.base-url}")
    private String baseUrl;

    @Value("${snapurl.cache.ttl-days}")
    private int cacheTtlDays;

    public UrlShortenerService(UrlMappingRepository repository,
                               @org.springframework.beans.factory.annotation.Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public ShortenUrlResponse shortenUrl(ShortenUrlRequest request) {
        log.debug("Processing shorten request: longUrl={}, customAlias={}, tags={}",
                request.getLongUrl(), request.getCustomAlias(), request.getTags());

        // Check if this long URL already exists (deduplication)
        if (request.getCustomAlias() == null) {
            var existing = repository.findByLongUrl(request.getLongUrl());
            if (existing.isPresent()) {
                UrlMapping existingUrl = existing.get();
                log.info("Duplicate URL detected, returning existing shortCode={}", existingUrl.getShortCode());
                return new ShortenUrlResponse(
                    baseUrl + "/" + existingUrl.getShortCode(),
                    existingUrl.getShortCode(),
                    existingUrl.getLongUrl()
                );
            }
        }

        String shortCode;

        if (request.getCustomAlias() != null) {
            if (repository.existsByShortCode(request.getCustomAlias())) {
                log.warn("Custom alias already taken: {}", request.getCustomAlias());
                throw new IllegalArgumentException("Custom alias already taken");
            }
            shortCode = request.getCustomAlias();
            log.debug("Using custom alias as shortCode: {}", shortCode);
        } else {
            Long nextId = repository.count() + 1;
            shortCode = Base62Encoder.encode(nextId);

            while (repository.existsByShortCode(shortCode)) {
                log.debug("Collision detected for shortCode={}, trying next ID", shortCode);
                nextId++;
                shortCode = Base62Encoder.encode(nextId);
            }
            log.debug("Generated shortCode={} from ID={}", shortCode, nextId);
        }

        UrlMapping urlMapping = new UrlMapping();
        urlMapping.setShortCode(shortCode);
        urlMapping.setLongUrl(request.getLongUrl());

        if (request.getCustomAlias() != null) {
            urlMapping.setCustomAlias(request.getCustomAlias());
        }

        if (request.getExpiryDays() != null) {
            urlMapping.setExpiresAt(LocalDateTime.now().plusDays(request.getExpiryDays()));
            log.debug("URL will expire in {} days", request.getExpiryDays());
        }

        if (request.getTags() != null && !request.getTags().isEmpty()) {
            urlMapping.setTags(request.getTags());
        }

        UrlMapping saved = repository.save(urlMapping);
        log.info("URL saved: shortCode={}, longUrl={}", saved.getShortCode(), saved.getLongUrl());

        cacheUrl(saved.getShortCode(), saved.getLongUrl());

        return new ShortenUrlResponse(
            baseUrl + "/" + saved.getShortCode(),
            saved.getShortCode(),
            saved.getLongUrl()
        );
    }

    @Transactional(readOnly = true)
    public String getLongUrl(String shortCode) {
        // Try Redis first (if available)
        if (redisTemplate != null) {
            try {
                String cachedUrl = redisTemplate.opsForValue().get("url:" + shortCode);
                if (cachedUrl != null) {
                    log.debug("Cache HIT for shortCode={}", shortCode);
                    return cachedUrl;
                }
                log.debug("Cache MISS for shortCode={}", shortCode);
            } catch (Exception e) {
                log.warn("Redis unavailable during lookup for shortCode={}: {}", shortCode, e.getMessage());
            }
        }

        // Fallback to database
        UrlMapping urlMapping = repository.findByShortCode(shortCode)
            .orElseThrow(() -> {
                log.warn("Short URL not found in database: {}", shortCode);
                return new UrlNotFoundException("Short URL not found: " + shortCode);
            });

        if (!urlMapping.isAccessible()) {
            log.warn("URL is expired or inactive: shortCode={}", shortCode);
            throw new UrlNotFoundException("URL is expired or inactive");
        }

        cacheUrl(shortCode, urlMapping.getLongUrl());

        // Increment click count
        urlMapping.setClickCount(urlMapping.getClickCount() + 1);
        repository.save(urlMapping);
        log.debug("Click count incremented for shortCode={}, total={}", shortCode, urlMapping.getClickCount());

        return urlMapping.getLongUrl();
    }

    private void cacheUrl(String shortCode, String longUrl) {
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(
                    "url:" + shortCode,
                    longUrl,
                    cacheTtlDays,
                    TimeUnit.DAYS
                );
                log.debug("Cached URL: shortCode={}, ttl={}d", shortCode, cacheTtlDays);
            } catch (Exception e) {
                log.warn("Failed to cache URL shortCode={}: {}", shortCode, e.getMessage());
            }
        }
    }

    @Transactional(readOnly = true)
    public UrlMapping findByAlias(String alias) {
        log.debug("Looking up custom alias: {}", alias);
        return repository.findByCustomAlias(alias)
            .orElseThrow(() -> {
                log.warn("Custom alias not found: {}", alias);
                return new UrlNotFoundException("Custom alias not found: " + alias);
            });
    }

    @Transactional(readOnly = true)
    public List<UrlMapping> findByTag(String tag) {
        log.debug("Searching URLs by tag: {}", tag);
        List<UrlMapping> results = repository.findByTag(tag);
        log.debug("Found {} URLs with tag: {}", results.size(), tag);
        return results;
    }
}
