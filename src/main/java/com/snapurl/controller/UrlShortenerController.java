package com.snapurl.controller;

import com.snapurl.dto.ShortenUrlRequest;
import com.snapurl.dto.ShortenUrlResponse;
import com.snapurl.entity.UrlMapping;
import com.snapurl.service.UrlShortenerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class UrlShortenerController {

    private final UrlShortenerService service;

    @PostMapping("/api/shorten")
    public ResponseEntity<ShortenUrlResponse> shortenUrl(@Valid @RequestBody ShortenUrlRequest request) {
        log.info("Shorten URL request received: longUrl={}, customAlias={}", request.getLongUrl(), request.getCustomAlias());
        ShortenUrlResponse response = service.shortenUrl(request);
        log.info("URL shortened successfully: shortCode={}", response.getShortCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{shortCode}")
    public RedirectView redirect(@PathVariable String shortCode) {
        log.debug("Redirect request for shortCode={}", shortCode);
        String longUrl = service.getLongUrl(shortCode);
        log.debug("Redirecting shortCode={} to longUrl={}", shortCode, longUrl);
        RedirectView redirectView = new RedirectView();
        redirectView.setUrl(longUrl);
        return redirectView;
    }

    @GetMapping("/api/urls/alias/{alias}")
    public ResponseEntity<UrlMapping> getByAlias(@PathVariable String alias) {
        log.info("Lookup by alias: {}", alias);
        UrlMapping url = service.findByAlias(alias);
        return ResponseEntity.ok(url);
    }

    @GetMapping("/api/urls/tag/{tag}")
    public ResponseEntity<List<UrlMapping>> getByTag(@PathVariable String tag) {
        log.info("Lookup by tag: {}", tag);
        List<UrlMapping> urls = service.findByTag(tag);
        log.info("Found {} URLs with tag: {}", urls.size(), tag);
        return ResponseEntity.ok(urls);
    }
}
