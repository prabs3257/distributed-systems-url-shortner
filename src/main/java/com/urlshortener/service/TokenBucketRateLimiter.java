package com.urlshortener.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Arrays;

/**
 * Token Bucket Rate Limiter
 * Distributed rate limiting using Redis for consistency across multiple app
 * instances
 * 
 * Algorithm:
 * - Each client has a bucket of tokens
 * - Tokens refill at a constant rate
 * - Each request consumes 1 token
 * - Request is rejected if no tokens available
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TokenBucketRateLimiter {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${app.rate-limit.capacity:10}")
    private int capacity;

    @Value("${app.rate-limit.refill-tokens:10}")
    private int refillTokens;

    @Value("${app.rate-limit.refill-period-seconds:60}")
    private long refillPeriodSeconds;

    private static final String RATE_LIMIT_PREFIX = "rate_limit:";
    private static final long BUCKET_EXPIRY_SECONDS = 3600; // 1 hour

    /**
     * Check if request is allowed for the given client IP
     * 
     * @param clientIp Client IP address
     * @return true if request is allowed, false if rate limit exceeded
     */
    public boolean allowRequest(String clientIp) {
        // Use hash tags {} to ensure both keys hash to the same slot in Redis Cluster
        String bucketKey = RATE_LIMIT_PREFIX + "{" + clientIp + "}";
        String tokensKey = bucketKey + ":tokens";
        String lastRefillKey = bucketKey + ":last_refill";

        long now = System.currentTimeMillis();

        try {
            // Get current state from Redis
            String tokensStr = redisTemplate.opsForValue().get(tokensKey);
            String lastRefillStr = redisTemplate.opsForValue().get(lastRefillKey);

            double tokens = tokensStr != null ? Double.parseDouble(tokensStr) : capacity;
            long lastRefill = lastRefillStr != null ? Long.parseLong(lastRefillStr) : now;

            // Calculate elapsed time and tokens to add
            long elapsedSeconds = (now - lastRefill) / 1000;
            double tokensToAdd = (elapsedSeconds * refillTokens) / (double) refillPeriodSeconds;

            // Refill bucket (capped at capacity)
            tokens = Math.min(capacity, tokens + tokensToAdd);

            // Check if request can be allowed
            if (tokens >= 1.0) {
                tokens -= 1.0;

                // Update Redis atomically using Lua script
                String luaScript = "redis.call('SET', KEYS[1], ARGV[1], 'EX', " + BUCKET_EXPIRY_SECONDS + ") " +
                        "redis.call('SET', KEYS[2], ARGV[2], 'EX', " + BUCKET_EXPIRY_SECONDS + ") " +
                        "return 1";

                redisTemplate.execute(
                        new DefaultRedisScript<>(luaScript, Long.class),
                        Arrays.asList(tokensKey, lastRefillKey),
                        String.valueOf(tokens),
                        String.valueOf(now));

                log.debug("Request allowed for IP: {} (tokens remaining: {})", clientIp, tokens);
                return true; // Allow request
            } else {
                log.warn("Rate limit exceeded for IP: {}", clientIp);
                return false; // Reject request
            }
        } catch (Exception e) {
            log.error("Error in rate limiting for IP: {}", clientIp, e);
            // Fail open - allow request if Redis is down
            return true;
        }
    }

    /**
     * Get number of seconds until next token is available
     */
    public long getRetryAfterSeconds(String clientIp) {
        // Use hash tags {} to ensure key hashes to the same slot
        String bucketKey = RATE_LIMIT_PREFIX + "{" + clientIp + "}";
        String lastRefillKey = bucketKey + ":last_refill";

        try {
            String lastRefillStr = redisTemplate.opsForValue().get(lastRefillKey);
            long lastRefill = lastRefillStr != null ? Long.parseLong(lastRefillStr) : System.currentTimeMillis();

            long elapsedSeconds = (System.currentTimeMillis() - lastRefill) / 1000;
            long secondsUntilNextToken = refillPeriodSeconds / refillTokens;

            return Math.max(0, secondsUntilNextToken - elapsedSeconds);
        } catch (Exception e) {
            log.error("Error calculating retry-after for IP: {}", clientIp, e);
            return 60; // Default to 1 minute
        }
    }
}
