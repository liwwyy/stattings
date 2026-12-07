package com.roxiun.mellow.api.pika;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import java.util.concurrent.ThreadPoolExecutor;
import org.junit.Test;
import static org.junit.Assert.*;

public class PikaStatsTest {
    @Test public void onlyMissingProfilesAreNicked() throws Exception {
        for (int code : new int[] {400, 404}) {
            List<Integer> responses = new ArrayList<>();
            PikaStats missingProfile = withResponses(code, 200, responses);
            assertTrue(PikaNetwork.isNicked(missingProfile.fetch("TestPlayer", 0, 0, "test-key", 0)));
            assertEquals(Arrays.asList(code), responses);

            responses.clear();
            PikaStats missingStats = withResponses(200, code, responses);
            var stats = missingStats.fetch("TestPlayer", 0, 0, "test-key", 0);
            assertFalse(PikaNetwork.isNicked(stats));
            assertEquals("No stats", stats.value("pika_status"));
            assertEquals(Arrays.asList(200, code), responses);
        }
    }

    @Test public void hiddenStatsAndApiErrorsDoNotIndicateNicks() throws Exception {
        var hidden = withResponses(200, 204, new ArrayList<>()).fetch("TestPlayer", 0, 0, "test-key", 0);
        assertFalse(PikaNetwork.isNicked(hidden));
        assertEquals("Stats hidden", hidden.value("pika_status"));
        for (int code : new int[] {401, 403, 429, 500}) {
            PikaStats client = withResponses(code, 200, new ArrayList<>());
            assertThrows(java.io.IOException.class, () -> client.fetch("TestPlayer", 0, 0, "test-key", 0));
        }
    }

    private static PikaStats withResponses(int profile, int leaderboard, List<Integer> responses) {
        return new PikaStats(new OkHttpClient.Builder().addInterceptor(chain -> {
            int code = chain.request().url().encodedPath().endsWith("/leaderboard") ? leaderboard : profile;
            responses.add(code);
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(code).message("Test response").body(ResponseBody.create(null, "{}")).build();
        }).build());
    }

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
