package com.roxiun.mellow.stats.skywars;

import com.roxiun.mellow.stats.StatTextColors;

import java.text.DecimalFormat;

public class SkywarsPlayer {

    private static final java.util.regex.Pattern LEVEL_NUMBER = java.util.regex.Pattern.compile("\\d+");

    private final String name;
    private final String formattedNameWithRank;
    private final String levelFormatted;
    private final String levelFormattedWithBrackets;
    private final double kdr;
    private final int wins;
    private final int losses;
    private final int kills;
    private final int deaths;

    public SkywarsPlayer(
        String name,
        String formattedNameWithRank,
        String levelFormatted,
        String levelFormattedWithBrackets,
        double kdr,
        int wins,
        int losses,
        int kills,
        int deaths
    ) {
        this.name = name;
        this.formattedNameWithRank = formattedNameWithRank;
        this.levelFormatted = recolorLevel(levelFormatted);
        this.levelFormattedWithBrackets = recolorLevel(levelFormattedWithBrackets);
        this.kdr = kdr;
        this.wins = wins;
        this.losses = losses;
        this.kills = kills;
        this.deaths = deaths;
    }

    public String getName() {
        return name;
    }

    public String getFormattedNameWithRank() {
        if (formattedNameWithRank == null || formattedNameWithRank.isEmpty()) {
            return name;
        }
        return formattedNameWithRank;
    }

    public String getLevelFormatted() {
        return levelFormatted == null ? "§70" : levelFormatted;
    }

    public String getLevelFormattedWithBrackets() {
        return levelFormattedWithBrackets == null
            ? "§7[§70✯§7]"
            : levelFormattedWithBrackets;
    }

    private static String recolorLevel(String formatted) {
        if (formatted == null) return null;
        String plain = formatted.replaceAll("§.", "");
        java.util.regex.Matcher digits = LEVEL_NUMBER.matcher(plain);
        if (!digits.find()) return formatted;
        try {
            return StatTextColors.level(Integer.parseInt(digits.group())) + plain;
        } catch (NumberFormatException ignored) {
            return formatted;
        }
    }

    public double getKdr() {
        return kdr;
    }

    public int getWins() {
        return wins;
    }

    public int getLosses() {
        return losses;
    }

    public int getKills() {
        return kills;
    }

    public int getDeaths() {
        return deaths;
    }

    public double getWlr() {
        return losses == 0 ? wins : (double) wins / losses;
    }

    public String getFormattedKdr() {
        DecimalFormat df = new DecimalFormat("#.##");
        return df.format(kdr);
    }

    public String getFormattedWlr() {
        DecimalFormat df = new DecimalFormat("#.##");
        return df.format(getWlr());
    }

    public String getKdrColor() {
        if (kdr >= 10) {
            return "§5";
        } else if (kdr >= 7) {
            return "§d";
        } else if (kdr >= 5) {
            return "§4";
        } else if (kdr >= 3) {
            return "§c";
        } else if (kdr >= 2) {
            return "§6";
        } else if (kdr >= 1.2) {
            return "§e";
        } else if (kdr >= 0.8) {
            return "§a";
        } else if (kdr >= 0.4) {
            return "§f";
        }
        return "§7";
    }

    public String getWlrColor() {
        return StatTextColors.wlr(getWlr());
    }

    public String getWinsColor() {
        return StatTextColors.COUNT;
    }

    public String getKillsColor() {
        if (kills >= 25000) {
            return "§5";
        } else if (kills >= 15000) {
            return "§d";
        } else if (kills >= 10000) {
            return "§4";
        } else if (kills >= 5000) {
            return "§c";
        } else if (kills >= 2500) {
            return "§6";
        } else if (kills >= 1000) {
            return "§e";
        } else if (kills >= 300) {
            return "§2";
        } else if (kills >= 100) {
            return "§a";
        } else if (kills >= 25) {
            return "§f";
        }
        return "§7";
    }

    public String getFormattedKdrWithColor() {
        return getKdrColor() + getFormattedKdr();
    }

    public String getFormattedWlrWithColor() {
        return getWlrColor() + getFormattedWlr();
    }

    public String getFormattedWinsWithColor() {
        return getWinsColor() + wins;
    }

    public String getFormattedKillsWithColor() {
        return getKillsColor() + kills;
    }
}
