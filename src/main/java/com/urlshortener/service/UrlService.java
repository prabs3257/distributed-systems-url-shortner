package com.urlshortener.service;

import com.urlshortener.exception.UrlNotFoundException;
import com.urlshortener.exception.UrlExpiredException;
import com.urlshortener.exception.ShortCodeAlreadyExistsException;
import com.urlshortener.model.UrlMapping;
import com.urlshortener.model.dto.ShortenUrlRequest;
import com.urlshortener.model.dto.ShortenUrlResponse;
import com.urlshortener.model.dto.UrlStatsResponse;
import com.urlshortener.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Main service for URL shortening operations
 * Implements distributed URL shortening with caching and analytics
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UrlService {

    private final UrlRepository urlRepository;
    private final SnowflakeIdGenerator idGenerator;
    private final Base62Service base62Service;
    private final CacheService cacheService;

    @Value("${app.base-url}")
    private String baseUrl;

    /**
     * Shorten a URL
     * 
     * @param request URL shortening request
     * @return Shortened URL response
     */
    @Transactional
    public ShortenUrlResponse shortenUrl(ShortenUrlRequest request) {
        String shortCode;

        // Use custom alias if provided
        if (request.getCustomAlias() != null && !request.getCustomAlias().isEmpty()) {
            shortCode = request.getCustomAlias();

            // Check if custom alias already exists
            if (urlRepository.existsByShortCode(shortCode)) {
                throw new ShortCodeAlreadyExistsException("Custom alias already exists: " + shortCode);
            }
        } else {
            // Generate unique ID and encode to Base62
            long id = idGenerator.nextId();
            shortCode = base62Service.encode(id);
        }

        // Create URL mapping
        UrlMapping urlMapping = UrlMapping.builder()
                .shortCode(shortCode)
                .originalUrl(request.getUrl())
                .expiresAt(request.getExpiresAt())
                .clickCount(0L)
                .isActive(true)
                .build();

        // Save to database
        urlMapping = urlRepository.save(urlMapping);

        // Cache the mapping
        cacheService.cacheUrlMapping(shortCode, request.getUrl());

        log.info("Created short URL: {} -> {}", shortCode, request.getUrl());

        // Build response
        return ShortenUrlResponse.builder()
                .shortUrl(baseUrl + "/" + shortCode)
                .shortCode(shortCode)
                .originalUrl(request.getUrl())
                .createdAt(urlMapping.getCreatedAt())
                .clickCount(0L)
                .build();
    }

    /**
     * Get original URL by short code (for redirection)
     * 
     * @param shortCode Short code
     * @return Original URL
     */
    @Transactional
    public String getOriginalUrl(String shortCode) {
        // Check cache first
        String cachedUrl = cacheService.getOriginalUrl(shortCode);
        if (cachedUrl != null) {
            // Increment click count asynchronously
            incrementClickCountAsync(shortCode);
            return cachedUrl;
        }

        // Cache miss - query database
        UrlMapping urlMapping = urlRepository.findActiveByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("Short code not found: " + shortCode));

        // Check if expired
        if (urlMapping.isExpired()) {
            throw new UrlExpiredException("Short URL has expired: " + shortCode);
        }

        // Cache the mapping
        cacheService.cacheUrlMapping(shortCode, urlMapping.getOriginalUrl());

        // Increment click count asynchronously
        incrementClickCountAsync(shortCode);

        return urlMapping.getOriginalUrl();
    }

    /**
     * Get URL statistics
     * 
     * @param shortCode Short code
     * @return URL statistics
     */
    @Transactional(readOnly = true)
    public UrlStatsResponse getUrlStats(String shortCode) {
        UrlMapping urlMapping = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("Short code not found: " + shortCode));

        return UrlStatsResponse.builder()
                .shortCode(urlMapping.getShortCode())
                .originalUrl(urlMapping.getOriginalUrl())
                .createdAt(urlMapping.getCreatedAt())
                .clickCount(urlMapping.getClickCount())
                .isActive(urlMapping.getIsActive())
                .expiresAt(urlMapping.getExpiresAt())
                .build();
    }

    /**
     * Delete (soft delete) a short URL
     * 
     * @param shortCode Short code to delete
     */
    @Transactional
    public void deleteUrl(String shortCode) {
        UrlMapping urlMapping = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("Short code not found: " + shortCode));

        // Soft delete
        urlMapping.setIsActive(false);
        urlRepository.save(urlMapping);

        // Invalidate cache
        cacheService.invalidateCache(shortCode);

        log.info("Deleted short URL: {}", shortCode);
    }

    /**
     * Increment click count asynchronously (non-blocking)
     */
    @Async
    public void incrementClickCountAsync(String shortCode) {
        try {
            urlRepository.incrementClickCount(shortCode);
            log.debug("Incremented click count for: {}", shortCode);
        } catch (Exception e) {
            log.error("Failed to increment click count for: {}", shortCode, e);
        }
    }
}
