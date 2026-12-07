package com.roxiun.mellow.api.pika;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.roxiun.mellow.data.TabStats;
import com.roxiun.mellow.stats.StatTextColors;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

final class PikaStats {
    static final String NICKED = "Nicked";
    private static final String HOST = "https://stats.pika-network.net/api/profile/";
    private static final long FRESH = 300_000;
    private static final long RETRY = 10_000;
    private static final String[] MODES = {"ALL_MODES", "SOLO", "DOUBLES", "QUAD"};
    private static final String[] PERIODS = {"total", "weekly", "monthly", "yearly"};
    private final OkHttpClient http;
    private final ThreadPoolExecutor workers = new ThreadPoolExecutor(8, 8, 30, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(80), task -> {
            Thread worker = new Thread(task, "Stattings-Pika");
            worker.setDaemon(true);
            return worker;
        });
    private final Map<String, Entry> rows = new ConcurrentHashMap<>();
    private final Map<String, Profile> profiles = new ConcurrentHashMap<>();
    private final Object pacing = new Object();
    private long nextRequest;
    private volatile long blockedUntil;
    private volatile String rejectedKey;
    private volatile String key;
    private volatile long generation;
    private long nextPrune;

    PikaStats() {
        this(new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false).callTimeout(12, TimeUnit.SECONDS).build());
    }

    PikaStats(OkHttpClient http) {
        this.http = http;
        workers.allowCoreThreadTimeOut(true);
    }

    void resize(int requested) {
        int size = Math.max(1, Math.min(16, requested));
        if (size > workers.getMaximumPoolSize()) workers.setMaximumPoolSize(size);
        workers.setCorePoolSize(size);
        workers.setMaximumPoolSize(size);
    }

    void setKey(String replacement) {
        if (java.util.Objects.equals(key, replacement)) return;
        resetRequests();
        key = replacement;
        rejectedKey = null;
        rows.clear();
        profiles.clear();
    }

    void resetRequests() {
        generation++;
        workers.getQueue().clear();
        workers.purge();
        rows.entrySet().removeIf(item -> item.getValue().pending);
    }

    boolean rejected() {
        String active = key;
        return active != null && active.equals(rejectedKey);
    }

    Set<String> friends(String name) {
        Profile profile = profiles.get(normalize(name));
        return profile == null ? java.util.Collections.emptySet() : profile.friends;
    }

    TabStats get(String name, int mode, int period) {
        Entry row = rows.get(rowKey(name, mode, period));
        return row == null ? null : row.stats;
    }

    boolean hasKey() {
        return key != null && !key.isEmpty();
    }

    void request(String name, int mode, int period) {
        String credential = key;
        if (credential == null || credential.isEmpty() || rejected() || !PikaNetwork.validName(name)) return;
        long now = System.currentTimeMillis();
        if (now >= nextPrune) {
            nextPrune = now + 60_000;
            rows.entrySet().removeIf(item -> !item.getValue().pending && now - item.getValue().until > FRESH);
            profiles.entrySet().removeIf(item -> now - item.getValue().time > FRESH * 2);
        }
        String id = rowKey(name, mode, period);
        Entry current = rows.get(id);
        if (current != null && (current.pending || current.until > now)) return;
        Entry pending = new Entry(current == null ? null : current.stats, 0, true);
        boolean reserved = current == null ? rows.putIfAbsent(id, pending) == null : rows.replace(id, current, pending);
        if (!reserved) return;
        long requestGeneration = generation;
        try {
            workers.execute(() -> {
                try {
                    TabStats result = fetch(name, mode, period, credential, requestGeneration);
                    rows.replace(id, pending, new Entry(result, System.currentTimeMillis() + FRESH, false));
                } catch (IOException | RuntimeException | InterruptedException e) {
                    rows.replace(id, pending, new Entry(pending.stats, System.currentTimeMillis() + RETRY, false));
                }
            });
        } catch (RejectedExecutionException e) {
            rows.replace(id, pending, new Entry(pending.stats, now + 500, false));
        }
    }

    TabStats fetch(String name, int mode, int period, String credential, long requestGeneration)
        throws IOException, InterruptedException {
        String url = HOST + name;
        String id = normalize(name);
        Profile profile = profiles.get(id);
        if (profile == null || System.currentTimeMillis() - profile.time > FRESH) {
            try {
                profile = new Profile(read(url, credential, requestGeneration));
                if (requestGeneration == generation) profiles.put(id, profile);
            } catch (HttpStatus status) {
                // ChuStatsu treats an unrecognized profile as a nick. Match that only on this endpoint.
                if (status.code == 400 || status.code == 404) return status(NICKED);
                if (status.code != 204) throw status;
                profile = new Profile(new JsonObject());
            }
        }
        JsonObject data;
        try {
            data = read(url + "/leaderboard?type=bedwars&interval=" + select(PERIODS, period)
                + "&mode=" + select(MODES, mode), credential, requestGeneration);
        } catch (HttpStatus status) {
            if (status.code == 204) return status("Stats hidden");
            if (status.code == 400 || status.code == 404) return status("No stats");
            throw status;
        }
        Map<String, String> values = new LinkedHashMap<>();
        String guild = text(object(profile.data, "clan").get("name"));
        if (!guild.isEmpty()) values.put("pika_guild", guild);
        JsonElement ranks = profile.data.get("ranks");
        if (ranks != null && ranks.isJsonArray()) {
            for (JsonElement item : ranks.getAsJsonArray()) {
                if (!item.isJsonObject()) continue;
                JsonObject rank = item.getAsJsonObject();
                String scope = text(rank.get("server")).toLowerCase(Locale.ROOT);
                if (!scope.matches("games|minigames|bedwars|global|network|all")) continue;
                String rankText = text(rank.has("displayName") ? rank.get("displayName") : rank.get("name"));
                if (!rankText.isEmpty()) values.put("pika_rank", rankText);
                break;
            }
        }
        Integer level = number(object(profile.data, "rank").get("level"));
        Integer wins = stat(data, name, "Wins");
        Integer losses = stat(data, name, "Losses");
        Integer finals = stat(data, name, "Final kills");
        Integer finalDeaths = stat(data, name, "Final deaths");
        Integer highestStreak = stat(data, name, "Highest winstreak reached");
        Integer beds = stat(data, name, "Beds destroyed");
        if (beds == null) beds = stat(data, name, "Beds broken");
        com.roxiun.mellow.stats.bedwars.BedwarsPlayer numbers = new com.roxiun.mellow.stats.bedwars.BedwarsPlayer(
            name, null, finals == null || finalDeaths == null ? 0 : finals / (double) Math.max(1, finalDeaths),
            zero(highestStreak), zero(finals), zero(finalDeaths), zero(wins), zero(losses), zero(beds), 0, zero(finals));
        TabStats formatted = com.roxiun.mellow.stats.GameRegistry.BEDWARS.tabStats(numbers);
        if (level != null) values.put("stars", StatTextColors.level(level) + level);
        if (wins != null) {
            values.put("wins", formatted.value("wins"));
            values.put("nametag_wins", StatTextColors.nametagWins(wins) + wins);
        }
        if (finals != null) {
            values.put("finals", formatted.value("finals"));
            values.put("nametag_finals", StatTextColors.nametagFinals(finals) + finals);
        }
        if (highestStreak != null) values.put("winstreak", formatted.value("winstreak"));
        if (beds != null) {
            values.put("beds", formatted.value("beds"));
            values.put("nametag_beds", StatTextColors.nametagBeds(beds) + beds);
        }
        if (finals != null && finalDeaths != null) values.put("fkdr", formatted.value("fkdr"));
        if (wins != null && losses != null) values.put("wlr", formatted.value("wlr"));
        if (wins == null && finals == null && beds == null && highestStreak == null) values.put("pika_status", "No stats");
        return new TabStats(null, null, values);
    }

    private static TabStats status(String status) {
        return new TabStats(null, null, java.util.Collections.singletonMap("pika_status", status));
    }

    private JsonObject read(String url, String credential, long requestGeneration)
        throws IOException, InterruptedException {
        synchronized (pacing) {
            while (true) {
                if (requestGeneration != generation || credential.equals(rejectedKey)) throw new IOException("Inactive request");
                long now = System.currentTimeMillis();
                if (blockedUntil > now) throw new IOException("Pika cooldown");
                if (nextRequest <= now) {
                    nextRequest = now + 550;
                    break;
                }
                pacing.wait(nextRequest - now);
            }
        }
        Request request = new Request.Builder().url(url).header("X-Api-Key", credential)
            .header("Accept", "application/json").header("User-Agent", "Stattings").build();
        try (Response response = http.newCall(request).execute()) {
            int code = response.code();
            if (code == 429) {
                synchronized (pacing) {
                    long now = System.currentTimeMillis();
                    blockedUntil = Math.max(blockedUntil, now + retryAfter(response.header("Retry-After"), now));
                    pacing.notifyAll();
                }
            }
            if ((code == 401 || code == 403) && credential.equals(key)) rejectedKey = credential;
            if (code != 200 || response.body() == null) throw new HttpStatus(code);
            byte[] json;
            try (java.io.InputStream stream = response.body().byteStream()) {
                java.io.ByteArrayOutputStream body = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int count;
                while ((count = stream.read(chunk)) != -1) {
                    if (body.size() + count > 1_048_576) throw new IOException("Pika response too large");
                    body.write(chunk, 0, count);
                }
                json = body.toByteArray();
            }
            return new JsonParser().parse(new String(json, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    static long retryAfter(String value, long now) {
        if (value != null) {
            try {
                return Math.max(1000, Math.multiplyExact(Long.parseLong(value.trim()), 1000));
            } catch (RuntimeException ignored) {
                try {
                    return Math.max(1000, ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
                        .toInstant().toEpochMilli() - now);
                } catch (RuntimeException invalidDate) {
                    return RETRY;
                }
            }
        }
        return RETRY;
    }

    private static String normalize(String name) { return name.toLowerCase(Locale.ROOT); }
    private static String rowKey(String name, int mode, int period) { return normalize(name) + ':' + mode + ':' + period; }
    private static String select(String[] values, int index) { return values[Math.max(0, Math.min(values.length - 1, index))]; }
    private static JsonObject object(JsonObject data, String key) {
        JsonElement value = data.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : new JsonObject();
    }
    private static String text(JsonElement value) {
        if (value == null || !value.isJsonPrimitive()) return "";
        return value.getAsString().replaceAll("(?i)§[0-9a-fk-or]", "").replaceAll("[\\p{Cntrl}]", "").trim();
    }
    private static Integer number(JsonElement value) {
        if (value == null || !value.isJsonPrimitive()) return null;
        try { return Math.max(0, value.getAsInt()); }
        catch (NumberFormatException e) { return null; }
    }
    private static Integer stat(JsonObject data, String name, String label) {
        JsonElement entries = object(data, label).get("entries");
        if (entries == null || !entries.isJsonArray()) return null;
        for (JsonElement entry : entries.getAsJsonArray()) {
            if (!entry.isJsonObject()) continue;
            JsonObject row = entry.getAsJsonObject();
            JsonElement id = row.get("id");
            if (id != null && id.isJsonPrimitive() && name.equalsIgnoreCase(id.getAsString())) return number(row.get("value"));
        }
        return null;
    }
    private static int zero(Integer value) {
        return value == null ? 0 : value;
    }

    private static final class HttpStatus extends IOException {
        final int code;
        HttpStatus(int code) {
            super("Pika HTTP " + code);
            this.code = code;
        }
    }

    private static final class Entry {
        final TabStats stats;
        final long until;
        final boolean pending;
        Entry(TabStats stats, long until, boolean pending) {
            this.stats = stats;
            this.until = until;
            this.pending = pending;
        }
    }

    private static final class Profile {
        final JsonObject data;
        final long time = System.currentTimeMillis();
        final Set<String> friends = new HashSet<>();
        Profile(JsonObject data) {
            this.data = data;
            JsonElement entries = data.get("friends");
            if (entries == null || !entries.isJsonArray()) return;
            for (JsonElement entry : entries.getAsJsonArray()) {
                if (!entry.isJsonObject()) continue;
                JsonElement name = entry.getAsJsonObject().get("username");
                if (name != null && name.isJsonPrimitive() && PikaNetwork.validName(name.getAsString()))
                    friends.add(normalize(name.getAsString()));
            }
        }
    }
}
