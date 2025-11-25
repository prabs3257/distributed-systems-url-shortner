package com.urlshortener.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Cache Service using Redis for URL lookups
 * Implements cache-aside pattern for high-performance URL redirection
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CacheService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String URL_CACHE_PREFIX = "url:short:";
    private static final long CACHE_TTL_HOURS = 24;

    /**
     * Get original URL from cache
     */
    public String getOriginalUrl(String shortCode) {
        try {
            String key = getCacheKey(shortCode);
            String url = redisTemplate.opsForValue().get(key);

            if (url != null) {
                log.debug("Cache hit for short code: {}", shortCode);
            } else {
                log.debug("Cache miss for short code: {}", shortCode);
            }

            return url;
        } catch (Exception e) {
            log.error("Error getting URL from cache for short code: {}", shortCode, e);
            return null;
        }
    }

    /**
     * Store URL mapping in cache
     */
    public void cacheUrlMapping(String shortCode, String originalUrl) {
        try {
            String key = getCacheKey(shortCode);
            redisTemplate.opsForValue().set(key, originalUrl, CACHE_TTL_HOURS, TimeUnit.HOURS);
            log.debug("Cached URL mapping: {} -> {}", shortCode, originalUrl);
        } catch (Exception e) {
            log.error("Error caching URL mapping for short code: {}", shortCode, e);
        }
    }

    /**
     * Invalidate cache entry
     */
    public void invalidateCache(String shortCode) {
        try {
            String key = getCacheKey(shortCode);
            redisTemplate.delete(key);
            log.debug("Invalidated cache for short code: {}", shortCode);
        } catch (Exception e) {
            log.error("Error invalidating cache for short code: {}", shortCode, e);
        }
    }

    /**
     * Check if short code exists in cache
     */
    public boolean existsInCache(String shortCode) {
        try {
            String key = getCacheKey(shortCode);
            Boolean exists = redisTemplate.hasKey(key);
            return exists != null && exists;
        } catch (Exception e) {
            log.error("Error checking cache existence for short code: {}", shortCode, e);
            return false;
        }
    }

    /**
     * Generate cache key for short code
     */
    private String getCacheKey(String shortCode) {
        return URL_CACHE_PREFIX + shortCode;
    }
}
