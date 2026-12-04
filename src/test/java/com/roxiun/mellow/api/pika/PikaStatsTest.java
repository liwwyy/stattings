package com.roxiun.mellow.api.pika;

import java.lang.reflect.Field;
import java.util.concurrent.ThreadPoolExecutor;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class PikaStatsTest {
    @Test public void honorsLongAndDateBasedRetryAfter() {
        assertEquals(240_000, PikaStats.retryAfter("240", 0));
        assertEquals(15_000, PikaStats.retryAfter("Thu, 1 Jan 1970 00:00:15 GMT", 0));
        assertEquals(10_000, PikaStats.retryAfter("invalid", 0));
    }

    @Test public void resizesTheSameBoundedWorkerPool() throws ReflectiveOperationException {
        PikaStats stats = new PikaStats();
        Field field = PikaStats.class.getDeclaredField("workers");
        field.setAccessible(true);
        ThreadPoolExecutor pool = (ThreadPoolExecutor) field.get(stats);
        try {
            assertEquals(8, pool.getCorePoolSize());
            stats.resize(123);
            assertEquals(16, pool.getCorePoolSize());
            assertEquals(16, pool.getMaximumPoolSize());
            stats.resize(0);
            assertEquals(1, pool.getCorePoolSize());
            assertEquals(1, pool.getMaximumPoolSize());
            assertEquals(80, pool.getQueue().remainingCapacity());
        } finally {
            pool.shutdownNow();
        }
    }
}
