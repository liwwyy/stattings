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
    private boolean authenticated;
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
        if (world != mc.theWorld) {
            world = mc.theWorld;
            active = false;
            com.roxiun.mellow.feature.stats.tab.TabSocial.clearArrivals();
            stats.resetRequests();
        }
        String title = ScoreboardUtils.getSidebarTitle(true);
        List<String> lines = ScoreboardUtils.getSidebarLines(true);
        int phase = bedWarsPhase(title, lines);
        if (active && phase == 0) stats.resetRequests();
        active = phase != 0;
        waiting = phase == 1;
        if (!active && lobbyTitle(title) && (!authenticated || stats.rejected())
            && attempts < 3 && now - joined >= 3000 && now >= nextKeyRequest) {
            attempts++;
            nextKeyRequest = now + 60_000;
            keyRequestedUntil = now + 10_000;
            mc.thePlayer.sendChatMessage("/apikey");
        }
        List<NetworkPlayerInfo> players = rows(connection.getPlayerInfoMap());
        com.roxiun.mellow.feature.stats.tab.TabSocial.observeArrivals(players);
        if (!active || !authenticated || stats.rejected() || !Mellow.config.tabStats && Mellow.config.pikaNametagStat == 0) return;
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

    static int bedWarsPhase(String title, List<String> lines) {
        boolean bedWars = plain(title).replaceAll("\\s+", "").contains("bedwars");
        boolean map = false;
        boolean teams = false;
        for (String line : lines) {
            String text = plain(line);
            bedWars |= text.replaceAll("\\s+", "").contains("bedwars");
            map |= text.trim().startsWith("map:");
            teams |= text.matches("^\\s*(?:[rbygawp]\\s+)?(?:red|blue|green|yellow|aqua|white|pink|gray|grey)\\s*:.*");
        }
        return !bedWars ? 0 : teams ? 2 : map ? 1 : 0;
    }

    public boolean onChat(String message, byte type) {
        if (!Mellow.isEnabled() || !connected() || connection != Minecraft.getMinecraft().getNetHandler()
            || type != 0 && type != 1) return false;
        long now = System.currentTimeMillis();
        boolean captured = false;
        for (String line : message.split("\\r?\\n")) {
            String text = line.replaceAll("(?i)§[0-9a-fk-or]", "").trim();
            if (now <= keyRequestedUntil && text.equalsIgnoreCase("(!) Your stats API key:")) {
                captureUntil = now + 10_000;
            } else if (now <= captureUntil && KEY.matcher(text).matches()) {
                captureUntil = 0;
                keyRequestedUntil = 0;
                stats.setKey(text);
                authenticated = true;
                captured = true;
            }
        }
        return captured;
    }

    public void disconnect() {
        connection = null;
        world = null;
        active = false;
        waiting = false;
        authenticated = false;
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

    public String decorateTabName(String text, String name) {
        TabStats row = tab(name);
        if (row == null) {
            String status = !authenticated || stats.rejected() ? "API key"
                : stats.pendingStatus(name, Mellow.config.pikaMode, Mellow.config.pikaPeriod);
            return text + " §8[" + status + "]§r";
        }
        String status = row.value("pika_status");
        return status == null ? text : text + " §8[" + status + "]§r";
    }

    public String lookupMessage(String name) {
        if (!active()) return "§7Join a PikaNetwork BedWars waiting room or match to look up stats.";
        if (!validName(name)) return "§cEnter a valid Minecraft username.";
        if (!authenticated || stats.rejected()) return "§7Pika API key unavailable. Link your Discord with /linkaccount and return to the lobby.";
        TabStats result = tab(name);
        request(name);
        if (result == null) return "§7Fetching Pika BedWars stats for " + name + ". Run the command again shortly.";
        if (result.value("pika_status") != null) return "§7" + name + " §8| §7" + result.value("pika_status");
        return "§b" + name + " §7| Pika BedWars §7| FKDR: §f" + value(result, "fkdr")
            + " §7| WLR: §f" + value(result, "wlr") + " §7| Highest WS: §f" + value(result, "winstreak");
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
        return text == null ? "" : text.replaceAll("(?i)§[0-9a-fk-or]", "").toLowerCase(Locale.ROOT);
    }
}
