package com.roxiun.mellow.feature.stats.tab;

import com.roxiun.mellow.Mellow;
import com.roxiun.mellow.api.hypixel.HypixelFeatures;
import com.roxiun.mellow.api.pika.PikaNetwork;
import com.roxiun.mellow.gamestate.GameSnapshot;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;

public final class TabSocial {
    private static final Pattern PIKA_CHANGE = Pattern.compile(
        "^(?:Party\\s*)?▏\\s*[✚▬]?\\s*(?:\\[[^]]+]\\s*)?([A-Za-z0-9_]{3,16}) (joined|left|was kicked from) the party",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern PIKA_ROSTER = Pattern.compile("^(?:Party\\s*)?▏\\s*(Owner|Members):\\s*(.*)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern USER = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
    private static final Pattern HYPIXEL_FRIEND = Pattern.compile("^(?:\\[[^]]+]\\s*)?([A-Za-z0-9_]{3,16}) is (?:currently |in |playing |offline|online).*", Pattern.CASE_INSENSITIVE);
    private static final Set<String> party = new HashSet<>();
    private static final Set<String> previousRows = new HashSet<>();
    private static final Set<String> likelyGroup = new HashSet<>();
    private static boolean observedWaitingRoom;
    private static final Set<String> friends = new HashSet<>();
    private static Object connection;
    private static long partyListUntil;
    private static long friendListUntil;

    private TabSocial() {}

    public static void reset() {
        connection = null;
        party.clear();
        clearArrivals();
        friends.clear();
        partyListUntil = 0;
        friendListUntil = 0;
    }

    private static void refreshConnection() {
        Object active = Minecraft.getMinecraft().getNetHandler();
        if (connection == active) return;
        reset();
        connection = active;
    }

    public static void observe(String raw) {
        refreshConnection();
        String text = raw.replaceAll("(?i)§[0-9a-fk-or]", "").trim();
        long now = System.currentTimeMillis();
        if (PikaNetwork.INSTANCE.connected()) {
            String lower = text.toLowerCase(Locale.ROOT);
            if (lower.startsWith("party") && (lower.contains("disbanded") || lower.contains("you have left")
                || lower.contains("you have been kicked"))) {
                party.clear();
                partyListUntil = 0;
                return;
            }
            if (lower.contains("▏") && lower.contains("your party")) {
                party.clear();
                partyListUntil = now + 2500;
                return;
            }
            Matcher change = PIKA_CHANGE.matcher(text);
            if (change.find()) {
                String name = key(change.group(1));
                if ("joined".equalsIgnoreCase(change.group(2))) party.add(name);
                else party.remove(name);
            } else if (now <= partyListUntil) {
                Matcher roster = PIKA_ROSTER.matcher(text);
                if (!roster.matches()) return;
                for (String member : roster.group(2).split(",")) {
                    String name = member.replaceAll("\\[[^]]+]|\\(\\d+\\)", "").trim();
                    if (USER.matcher(name).matches()) party.add(key(name));
                }
            }
        } else if (HypixelFeatures.getInstance().getGameSnapshot().isOnHypixel()) {
            if (text.matches("(?i)^(?:Your )?Friends(?: list)?(?: \\(Page \\d+ of \\d+\\))?$")) {
                friendListUntil = now + 2500;
                return;
            }
            if (now <= friendListUntil) {
                Matcher friend = HYPIXEL_FRIEND.matcher(text);
                if (friend.matches()) friends.add(key(friend.group(1)));
            }
        }
    }

    public static int relation(NetworkPlayerInfo info) {
        if (info == null || !Mellow.isEnabled()) return 2;
        refreshConnection();
        GameSnapshot snapshot = HypixelFeatures.getInstance().getGameSnapshot();
        String name = info.getGameProfile().getName();
        if (name == null) return 2;
        if (PikaNetwork.INSTANCE.active()) {
            if (party.contains(key(name))) return 0;
            return PikaNetwork.INSTANCE.isFriend(name) ? 1 : 2;
        }
        if (snapshot.isOnHypixel()) {
            if (snapshot.getPartyState().getMembers().containsKey(info.getGameProfile().getId())) return 0;
            if (friends.contains(key(name))) return 1;
        }
        return 2;
    }

    public static String decorate(String text, NetworkPlayerInfo info) {
        if (!Mellow.isEnabled() || !Mellow.config.highlightSocialPlayers) return text;
        int relation = relation(info);
        if (relation == 0) return text + " §d[P]§r";
        if (relation == 1) return text + " §6[F]§r";
        String name = info.getGameProfile().getName();
        return name != null && Mellow.config.pikaArrivalGrouping && PikaNetwork.INSTANCE.waiting()
            && likelyGroup.contains(key(name)) ? text + " §7[?]§r" : text;
    }

    public static List<NetworkPlayerInfo> rows(List<NetworkPlayerInfo> original) {
        if (!Mellow.isEnabled() || !Mellow.config.tabStats) return original;
        boolean pika = PikaNetwork.INSTANCE.active();
        boolean waiting = pika ? PikaNetwork.INSTANCE.waiting() : HypixelFeatures.getInstance().getGameSnapshot().isPregame();
        boolean sort = waiting && Mellow.config.socialPregameSort;
        if (!pika && !sort) return original;
        List<NetworkPlayerInfo> rows = pika ? PikaNetwork.rows(original) : new ArrayList<>(original);
        if (sort) rows.sort(Comparator.comparingInt(TabSocial::relation)
            .thenComparing(Comparator.comparingDouble((NetworkPlayerInfo info) -> sortValue(info, pika)).reversed()));
        return rows;
    }

    private static double sortValue(NetworkPlayerInfo info, boolean pika) {
        int mode = Mellow.config.socialSortStat;
        if (mode < 1 || mode > 4 || info.getGameProfile() == null) return Double.NEGATIVE_INFINITY;
        String name = info.getGameProfile().getName();
        if (name == null) return Double.NEGATIVE_INFINITY;
        com.roxiun.mellow.data.TabStats stats = pika ? PikaNetwork.INSTANCE.tab(name) : Mellow.tabStats.get(name);
        if (stats == null) return Double.NEGATIVE_INFINITY;
        String id = mode == 1 ? "fkdr" : mode == 2 ? "wlr" : mode == 3 ? "stars" : "winstreak";
        String value = stats.value(id);
        if (value == null) return Double.NEGATIVE_INFINITY;
        String plain = value.replaceAll("(?i)§[0-9a-fk-or]", "").trim().replaceAll("[^0-9.,]", "").replace(",", "");
        try { return Double.parseDouble(plain); }
        catch (NumberFormatException ignored) { return Double.NEGATIVE_INFINITY; }
    }

    public static void observeArrivals(Collection<NetworkPlayerInfo> rows) {
        refreshConnection();
        if (!Mellow.config.pikaArrivalGrouping || !PikaNetwork.INSTANCE.waiting()) {
            clearArrivals();
            return;
        }
        Set<String> current = new HashSet<>();
        for (NetworkPlayerInfo player : rows) current.add(key(player.getGameProfile().getName()));
        if (observedWaitingRoom) {
            Set<String> newcomers = new HashSet<>(current);
            newcomers.removeAll(previousRows);
            likelyGroup.retainAll(current);
            if (newcomers.size() >= 2) likelyGroup.addAll(newcomers);
        }
        previousRows.clear();
        previousRows.addAll(current);
        observedWaitingRoom = true;
    }

    public static void clearArrivals() {
        observedWaitingRoom = false;
        previousRows.clear();
        likelyGroup.clear();
    }

    private static String key(String value) {
        return value.toLowerCase(Locale.ROOT);
    }
}
