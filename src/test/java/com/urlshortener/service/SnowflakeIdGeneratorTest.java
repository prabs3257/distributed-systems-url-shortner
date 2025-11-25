package com.urlshortener.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;

class SnowflakeIdGeneratorTest {

    @Test
    void testGenerateUniqueIds() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(0);
        Set<Long> ids = new HashSet<>();

        // Generate 10000 IDs and ensure they're all unique
        for (int i = 0; i < 10000; i++) {
            long id = generator.nextId();
            assertTrue(ids.add(id), "Duplicate ID generated: " + id);
        }

        assertEquals(10000, ids.size());
    }

    @Test
    void testGenerateIdsInOrder() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(0);
        long previousId = 0;

        // IDs should be generated in increasing order
        for (int i = 0; i < 1000; i++) {
            long id = generator.nextId();
            assertTrue(id > previousId, "IDs not in order");
            previousId = id;
        }
    }

    @Test
    void testWorkerIdValidation() {
        // Valid worker IDs
        assertDoesNotThrow(() -> new SnowflakeIdGenerator(0));
        assertDoesNotThrow(() -> new SnowflakeIdGenerator(1023));

        // Invalid worker IDs
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(-1));
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(1024));
    }

    @Test
    void testExtractTimestamp() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(0);
        long beforeTime = System.currentTimeMillis();
        long id = generator.nextId();
        long afterTime = System.currentTimeMillis();

        long timestamp = generator.getTimestamp(id);
        assertTrue(timestamp >= beforeTime && timestamp <= afterTime);
    }

    @Test
    void testExtractWorkerId() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(42);
        long id = generator.nextId();

        assertEquals(42, generator.getWorkerId(id));
    }

    @Test
    void testMultipleWorkersGenerateUniqueIds() {
        SnowflakeIdGenerator generator1 = new SnowflakeIdGenerator(0);
        SnowflakeIdGenerator generator2 = new SnowflakeIdGenerator(1);

        Set<Long> ids = new HashSet<>();

        for (int i = 0; i < 1000; i++) {
            ids.add(generator1.nextId());
            ids.add(generator2.nextId());
        }

        assertEquals(2000, ids.size(), "Duplicate IDs across workers");
    }
}
