package com.urlshortener.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Snowflake ID Generator - Truncated Version for 7-Character Short Codes
 * Generates distributed unique 42-bit IDs (instead of 64-bit)
 * Base62 encoding of 42-bit IDs = exactly 7 characters
 * 
 * ID Structure (42 bits total):
 * - 30 bits: Timestamp in seconds (supports ~34 years from epoch)
 * - 10 bits: Worker ID (supports 1024 workers)
 * - 2 bits: Sequence number (4 IDs per second per worker)
 * 
 * Capacity: 2^42 = 4.4 trillion unique IDs
 */
@Service
@Slf4j
public class SnowflakeIdGenerator {

    // Custom epoch (January 1, 2024 00:00:00 UTC)
    private static final long CUSTOM_EPOCH = 1704067200L; // Unix timestamp in seconds

    // Bit lengths for 42-bit ID
    private static final int WORKER_ID_BITS = 10;
    private static final int SEQUENCE_BITS = 2;

    // Maximum values
    private static final long MAX_WORKER_ID = (1L << WORKER_ID_BITS) - 1; // 1023
    private static final long MAX_SEQUENCE = (1L << SEQUENCE_BITS) - 1; // 3

    // Bit shifts
    private static final int WORKER_SHIFT = SEQUENCE_BITS;
    private static final int TIMESTAMP_SHIFT = WORKER_ID_BITS + SEQUENCE_BITS;

    private final long workerId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    public SnowflakeIdGenerator(@Value("${snowflake.worker-id:0}") long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                    String.format("Worker ID must be between 0 and %d", MAX_WORKER_ID));
        }

        this.workerId = workerId;
        log.info("Snowflake ID Generator initialized with worker ID: {} (42-bit mode for 7-char codes)", workerId);
    }

    /**
     * Generate next unique 42-bit ID
     * Thread-safe method using synchronization
     * 
     * @return 42-bit unique ID (encodes to exactly 7 Base62 characters)
     */
    public synchronized long nextId() {
        long currentTimestamp = getCurrentTimestamp();

        if (currentTimestamp < lastTimestamp) {
            throw new IllegalStateException("Clock moved backwards. Refusing to generate ID");
        }

        if (currentTimestamp == lastTimestamp) {
            // Same second - increment sequence
            sequence = (sequence + 1) & MAX_SEQUENCE;

            if (sequence == 0) {
                // Sequence exhausted - wait for next second
                currentTimestamp = waitNextSecond(currentTimestamp);
            }
        } else {
            // New second - reset sequence
            sequence = 0;
        }

        lastTimestamp = currentTimestamp;

        // Generate 42-bit ID
        long id = ((currentTimestamp - CUSTOM_EPOCH) << TIMESTAMP_SHIFT)
                | (workerId << WORKER_SHIFT)
                | sequence;

        log.debug("Generated 42-bit ID: {} (timestamp: {}, worker: {}, sequence: {})",
                id, currentTimestamp, workerId, sequence);

        return id;
    }

    /**
     * Get current timestamp in seconds
     */
    private long getCurrentTimestamp() {
        return System.currentTimeMillis() / 1000;
    }

    /**
     * Wait until next second
     */
    private long waitNextSecond(long currentTimestamp) {
        while (currentTimestamp == lastTimestamp) {
            currentTimestamp = getCurrentTimestamp();
        }
        return currentTimestamp;
    }

    /**
     * Extract timestamp from 42-bit Snowflake ID
     */
    public long getTimestamp(long id) {
        return (id >> TIMESTAMP_SHIFT) + CUSTOM_EPOCH;
    }

    /**
     * Extract worker ID from 42-bit Snowflake ID
     */
    public long getWorkerId(long id) {
        return (id >> WORKER_SHIFT) & MAX_WORKER_ID;
    }

    /**
     * Extract sequence from 42-bit Snowflake ID
     */
    public long getSequence(long id) {
        return id & MAX_SEQUENCE;
    }
}
