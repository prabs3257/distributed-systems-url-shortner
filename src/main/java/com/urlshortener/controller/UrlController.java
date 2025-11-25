package com.urlshortener.controller;

import com.urlshortener.model.dto.ShortenUrlRequest;
import com.urlshortener.model.dto.ShortenUrlResponse;
import com.urlshortener.model.dto.UrlStatsResponse;
import com.urlshortener.service.UrlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

/**
 * REST API Controller for URL shortening operations
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class UrlController {

    private final UrlService urlService;

    /**
     * Serve the frontend UI
     * GET /
     */
    @GetMapping("/")
    public RedirectView home() {
        return new RedirectView("/index.html");
    }

    /**
     * Shorten a URL
     * POST /api/shorten
     */
    @PostMapping("/api/shorten")
    public ResponseEntity<ShortenUrlResponse> shortenUrl(@Valid @RequestBody ShortenUrlRequest request) {
        log.info("Received request to shorten URL: {}", request.getUrl());

        ShortenUrlResponse response = urlService.shortenUrl(request);

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Redirect to original URL
     * GET /{shortCode}
     * Pattern: Only matches alphanumeric strings (no dots/extensions)
     * This prevents catching static resources like index.html, app.js, etc.
     */
    @GetMapping("/{shortCode:[a-zA-Z0-9]+}")
    public RedirectView redirectToOriginalUrl(@PathVariable String shortCode) {
        log.info("Redirecting short code: {}", shortCode);

        String originalUrl = urlService.getOriginalUrl(shortCode);

        // HTTP 302 redirect
        return new RedirectView(originalUrl);
    }

    /**
     * Get URL statistics
     * GET /api/stats/{shortCode}
     */
    @GetMapping("/api/stats/{shortCode}")
    public ResponseEntity<UrlStatsResponse> getUrlStats(@PathVariable String shortCode) {
        log.info("Fetching stats for short code: {}", shortCode);

        UrlStatsResponse stats = urlService.getUrlStats(shortCode);

        return ResponseEntity.ok(stats);
    }

    /**
     * Delete a short URL
     * DELETE /api/{shortCode}
     */
    @DeleteMapping("/api/{shortCode}")
    public ResponseEntity<Void> deleteUrl(@PathVariable String shortCode) {
        log.info("Deleting short code: {}", shortCode);

        urlService.deleteUrl(shortCode);

        return ResponseEntity.noContent().build();
    }
}
