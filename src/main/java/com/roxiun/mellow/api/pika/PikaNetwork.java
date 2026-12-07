package com.roxiun.mellow.api.pika;

import com.roxiun.mellow.Mellow;
import com.roxiun.mellow.data.TabStats;
import com.roxiun.mellow.util.scoreboard.ScoreboardUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;

public final class PikaNetwork {
    public static final PikaNetwork INSTANCE = new PikaNetwork();
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final Pattern KEY = Pattern.compile("pika_[A-Za-z0-9_-]{16,128}");
    private final PikaStats stats = new PikaStats();
    private NetHandlerPlayClient connection;
    private Object world;
    private boolean active;
    private boolean waiting;
    private static final int OUTSIDE = 0;
    private static final int WAITING = 1;
    private static final int LIVE = 2;
    private static final long SIDEBAR_TRANSITION_MS = 8000;
    private int phase;
    private long lastMatchSignal;
    private long lastBedWarsSidebar;
    private String automaticKey;
    private long joined;
    private long nextKeyRequest;
    private long captureUntil;
    private long keyRequestedUntil;
    private int attempts;

    private PikaNetwork() {}

    public boolean connected() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc != null && mc.thePlayer != null && !mc.isSingleplayer() && mc.getNetHandler() != null
            && mc.getCurrentServerData() != null && isHost(mc.getCurrentServerData().serverIP);
    }

    static boolean isHost(String address) {
        if (address == null) return false;
        String host = address.trim().toLowerCase(Locale.ROOT).split(":", 2)[0];
        while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        return host.equals("pika-network.net") || host.endsWith(".pika-network.net")
            || host.equals("pika.host") || host.endsWith(".pika.host");
    }

    public boolean active() {
        return active && Mellow.isEnabled()
            && Minecraft.getMinecraft().theWorld == world && Minecraft.getMinecraft().getNetHandler() == connection;
    }

    public boolean waiting() {
        return active() && waiting;
    }

    public void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (!Mellow.isEnabled() || !connected()) {
            if (connection != null) disconnect();
            return;
        }
        long now = System.currentTimeMillis();
        if (connection != mc.getNetHandler()) {
            disconnect();
            connection = mc.getNetHandler();
            joined = now;
        }
        String title = ScoreboardUtils.getSidebarTitle(true);
        List<String> lines = ScoreboardUtils.getSidebarLines(true, false);
        boolean spectator = mc.thePlayer.isSpectator() || spectatorSidebar(title, lines);
        boolean recentStart = lastMatchSignal > 0 && now - lastMatchSignal <= SIDEBAR_TRANSITION_MS;
        boolean recentBedWars = lastBedWarsSidebar > 0 && now - lastBedWarsSidebar <= SIDEBAR_TRANSITION_MS;
        if (world != mc.theWorld) {
            world = mc.theWorld;
            if (!recentStart && !(phase == LIVE && spectator && recentBedWars)) {
                phase = OUTSIDE;
                lastBedWarsSidebar = 0;
                recentBedWars = false;
            }
            com.roxiun.mellow.feature.stats.tab.TabSocial.clearArrivals();
            stats.resetRequests();
        }
        int nextPhase = bedWarsPhase(title, lines);
        nextPhase = resolvePhase(phase, nextPhase, title, lines, recentStart, recentBedWars, spectator);
        if (nextPhase != OUTSIDE) lastBedWarsSidebar = now;
        if (phase != OUTSIDE && nextPhase == OUTSIDE) {
            stats.resetRequests();
            lastMatchSignal = 0;
        }
        phase = nextPhase;
        active = phase != OUTSIDE;
        waiting = phase == WAITING;
        String manual = manualKey();
        stats.setKey(manual.isEmpty() ? automaticKey : manual);
        if (!active && lobbyTitle(title) && manual.isEmpty() && (automaticKey == null || stats.rejected())
            && attempts < 3 && now - joined >= 3000 && now >= nextKeyRequest) {
            attempts++;
            nextKeyRequest = now + 60_000;
            keyRequestedUntil = now + 10_000;
            mc.thePlayer.sendChatMessage("/apikey");
        }
        List<NetworkPlayerInfo> players = rows(connection.getPlayerInfoMap());
        com.roxiun.mellow.feature.stats.tab.TabSocial.observeArrivals(players);
        if (!active || !stats.hasKey() || stats.rejected()
            || !Mellow.config.tabStats && Mellow.config.pikaNametagStat == 0) return;
        stats.resize(Mellow.config.pikaApiWorkers);
        request(mc.thePlayer.getName());
        int count = 0;
        for (NetworkPlayerInfo player : players) {
            if (count++ >= 80) break;
            request(player.getGameProfile().getName());
        }
    }

    private static boolean lobbyTitle(String title) {
        String clean = plain(title).replaceAll("\\s+", "");
        return clean.contains("pikanetwork") || clean.contains("lobby") || clean.contains("bedwars");
    }

    private static final Pattern RED_TEAM = Pattern.compile(
        "(?i)(?<![\\p{L}\\p{N}_])red(?![\\p{L}\\p{N}_])");
    private static final Pattern SCOREBOARD_FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]|[\\p{Cf}]");
    private static final Pattern MATCH_START = Pattern.compile(
        "^(?:bedwars\\s*►\\s*you are now in team (?:red|blue|green|yellow|aqua|white|pink|gr[ae]y)[.!]?|"
            + "good\\s*luck with your bed\\s*wars game[.!]?)$");

    static int bedWarsPhase(String title, List<String> lines) {
        boolean bedWars = isBedWarsText(title);
        boolean map = false;
        boolean ready = false;
        boolean live = false;
        for (String line : lines) {
            String text = plain(line).trim();
            bedWars |= isBedWarsText(text);
            map |= text.startsWith("map:");
            ready |= text.startsWith("starting in") || text.contains("waiting for players");
            live |= RED_TEAM.matcher(text).find();
        }
        return !bedWars ? OUTSIDE : live ? LIVE : map || ready ? WAITING : OUTSIDE;
    }

    static int resolvePhase(int previous, int observed, String title, List<String> lines,
                            boolean recentStart, boolean recentBedWarsSidebar, boolean spectator) {
        if (observed == LIVE) return LIVE;
        if (observed == WAITING && !recentStart && !spectator) return WAITING;
        if (lobbySidebar(title, lines)) return OUTSIDE;
        if (recentStart) return LIVE;

        boolean bedWars = isBedWarsText(title) || lines.stream().anyMatch(PikaNetwork::isBedWarsText);
        if (spectator && (bedWars || previous == LIVE && (title.isEmpty() || spectatorTitle(title)))) return LIVE;
        if (observed == WAITING) return WAITING;
        if (previous == LIVE && (bedWars || title.isEmpty() && recentBedWarsSidebar)) return LIVE;
        return OUTSIDE;
    }

    private static boolean lobbySidebar(String title, List<String> lines) {
        String heading = plain(title).trim();
        if (heading.contains("lobby") || heading.equals("pika network") || heading.equals("pikanetwork")) return true;
        for (String line : lines) {
            String text = plain(line).trim();
            if (text.startsWith("your level") || text.startsWith("level progress") || text.startsWith("select a mode")
                || text.startsWith("lobby:") || text.startsWith("coins:")) return true;
        }
        return false;
    }

    static boolean spectatorSidebar(String title, List<String> lines) {
        if (spectatorTitle(title)) return true;
        for (String line : lines) {
            String text = plain(line).trim();
            if (spectatorTitle(text) || text.startsWith("spectating:") || text.startsWith("you are spectating")) return true;
        }
        return false;
    }

    private static boolean spectatorTitle(String title) {
        String heading = plain(title).trim();
        return heading.equals("spectating") || heading.startsWith("spectating:")
            || heading.equals("spectator") || heading.equals("spectator mode")
            || heading.matches("bed\\s*wars\\s+(?:spectator(?: mode)?|spectating)");
    }

    private static boolean isBedWarsText(String value) {
        return plain(value).replaceAll("\\s+", "").contains("bedwars");
    }

    static boolean isMatchStart(String message) {
        return MATCH_START.matcher(plain(message).trim()).matches();
    }

    private static String manualKey() {
        String configured = Mellow.config.pikaApiKey;
        return configured == null ? "" : configured.trim();
    }

    public String editableKey() {
        String value = manualKey();
        return value.isEmpty() && automaticKey != null ? automaticKey : value;
    }

    public boolean onChat(String message, byte type) {
        if (!Mellow.isEnabled() || !connected() || connection != Minecraft.getMinecraft().getNetHandler()
            || type != 0 && type != 1) return false;
        long now = System.currentTimeMillis();
        if (isMatchStart(message)) {
            lastMatchSignal = now;
            lastBedWarsSidebar = now;
            phase = LIVE;
            world = Minecraft.getMinecraft().theWorld;
            active = true;
            waiting = false;
        }
        boolean captured = false;
        for (String line : message.split("\\r?\\n")) {
            String text = line.replaceAll("(?i)§[0-9a-fk-or]", "").trim();
            if (now <= keyRequestedUntil && text.equalsIgnoreCase("(!) Your stats API key:")) {
                captureUntil = now + 10_000;
            } else if (now <= captureUntil && KEY.matcher(text).matches()) {
                captureUntil = 0;
                keyRequestedUntil = 0;
                automaticKey = text;
                if (manualKey().isEmpty()) stats.setKey(text);
                captured = true;
            }
        }
        if (captured)
            com.roxiun.mellow.util.ChatUtils.sendMessage("§bPikaNetwork §aAPI key received.");
        return captured;
    }

    public void disconnect() {
        connection = null;
        world = null;
        active = false;
        waiting = false;
        automaticKey = null;
        phase = OUTSIDE;
        lastMatchSignal = 0;
        lastBedWarsSidebar = 0;
        attempts = 0;
        captureUntil = 0;
        keyRequestedUntil = 0;
        nextKeyRequest = 0;
        stats.setKey(null);
    }

    public void request(String name) {
        if (active()) stats.request(name, Mellow.config.pikaMode, Mellow.config.pikaPeriod);
    }

    public TabStats tab(String name) {
        return stats.get(name, Mellow.config.pikaMode, Mellow.config.pikaPeriod);
    }

    public static boolean isNicked(TabStats stats) {
        return stats != null && PikaStats.NICKED.equals(stats.value("pika_status"));
    }

    public String lookupMessage(String name) {
        if (!connected()) return "§7Join PikaNetwork to look up BedWars stats.";
        String manual = manualKey();
        stats.setKey(manual.isEmpty() && connection == Minecraft.getMinecraft().getNetHandler() ? automaticKey : manual);
        if (!validName(name)) return "§cEnter a valid Minecraft username.";
        if (!stats.hasKey() || stats.rejected()) return "§7Pika API key unavailable. Edit it in OneConfig or use /apikey in the Pika lobby.";
        TabStats result = tab(name);
        stats.request(name, Mellow.config.pikaMode, Mellow.config.pikaPeriod);
        if (result == null) return "§7Fetching Pika BedWars stats for " + name + ". Run the command again shortly.";
        if (isNicked(result)) return "§7" + name + " §8| "
            + com.roxiun.mellow.feature.stats.tab.TabNameFormatter.nickLabel(Mellow.config.showNickWithBrackets);
        if (result.value("pika_status") != null) return "§7" + name + " §8| §7" + result.value("pika_status");
        return "§b" + name + " §7| Pika BedWars §7| LVL: §f" + value(result, "stars") + " §7| FKDR: §f" + value(result, "fkdr")
            + " §7| WLR: §f" + value(result, "wlr") + " §7| HWS: §f" + value(result, "winstreak");
    }

    private static String value(TabStats result, String id) {
        String value = result.value(id);
        return value == null ? "—" : value;
    }

    public boolean isFriend(String name) {
        Minecraft mc = Minecraft.getMinecraft();
        return active() && validName(name) && stats.friends(mc.thePlayer.getName()).contains(plain(name));
    }

    public static boolean validName(String name) {
        return name != null && USERNAME.matcher(name).matches();
    }

    public static List<NetworkPlayerInfo> rows(Collection<NetworkPlayerInfo> players) {
        List<NetworkPlayerInfo> result = new ArrayList<>();
        for (NetworkPlayerInfo player : players) {
            if (player != null && player.getGameProfile() != null && validName(player.getGameProfile().getName())) result.add(player);
        }
        return result;
    }

    static String plain(String text) {
        return text == null ? "" : SCOREBOARD_FORMATTING.matcher(text).replaceAll("").toLowerCase(Locale.ROOT);
    }
}
