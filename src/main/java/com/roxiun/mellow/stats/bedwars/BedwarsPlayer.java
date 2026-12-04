package com.roxiun.mellow.stats.bedwars;

import com.roxiun.mellow.stats.StatTextColors;

import java.text.DecimalFormat;

public class BedwarsPlayer {

    private final String name;
    private final String formattedNameWithRank;
    private final String stars;
    private final double fkdr;
    private final int winstreak;
    private final boolean hasWinstreakData;
    private final int finalKills;
    private final int finalDeaths;
    private final int wins;
    private final int losses;
    private final int bedsBroken;
    private final int bedsLost;
    private final int finals;

    public BedwarsPlayer(
        String name,
        String stars,
        double fkdr,
        int winstreak,
        int finalKills,
        int finalDeaths,
        int wins,
        int losses,
        int bedsBroken,
        int bedsLost,
        int finals
    ) {
        this(
            name,
            name,
            stars,
            fkdr,
            winstreak,
            true,
            finalKills,
            finalDeaths,
            wins,
            losses,
            bedsBroken,
            bedsLost,
            finals
        );
    }

    public BedwarsPlayer(
        String name,
        String stars,
        double fkdr,
        int winstreak,
        boolean hasWinstreakData,
        int finalKills,
        int finalDeaths,
        int wins,
        int losses,
        int bedsBroken,
        int bedsLost,
        int finals
    ) {
        this(
            name,
            name,
            stars,
            fkdr,
            winstreak,
            hasWinstreakData,
            finalKills,
            finalDeaths,
            wins,
            losses,
            bedsBroken,
            bedsLost,
            finals
        );
    }

    public BedwarsPlayer(
        String name,
        String formattedNameWithRank,
        String stars,
        double fkdr,
        int winstreak,
        int finalKills,
        int finalDeaths,
        int wins,
        int losses,
        int bedsBroken,
        int bedsLost,
        int finals
    ) {
        this(
            name,
            formattedNameWithRank,
            stars,
            fkdr,
            winstreak,
            true,
            finalKills,
            finalDeaths,
            wins,
            losses,
            bedsBroken,
            bedsLost,
            finals
        );
    }

    public BedwarsPlayer(
        String name,
        String formattedNameWithRank,
        String stars,
        double fkdr,
        int winstreak,
        boolean hasWinstreakData,
        int finalKills,
        int finalDeaths,
        int wins,
        int losses,
        int bedsBroken,
        int bedsLost,
        int finals
    ) {
        this.name = name;
        this.formattedNameWithRank = formattedNameWithRank;
        this.stars = stars;
        this.fkdr = fkdr;
        this.winstreak = winstreak;
        this.hasWinstreakData = hasWinstreakData;
        this.finalKills = finalKills;
        this.finalDeaths = finalDeaths;
        this.wins = wins;
        this.losses = losses;
        this.bedsBroken = bedsBroken;
        this.bedsLost = bedsLost;
        this.finals = finals;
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

    public String getStars() {
        return stars;
    }

    public double getFkdr() {
        return fkdr;
    }

    public int getWinstreak() {
        return winstreak;
    }

    public boolean hasWinstreakData() {
        return hasWinstreakData;
    }

    public int getFinalKills() {
        return finalKills;
    }

    public int getFinalDeaths() {
        return finalDeaths;
    }

    public String getFormattedFkdr() {
        DecimalFormat df = new DecimalFormat("#.##");
        return df.format(fkdr);
    }

    public String getFkdrColor() {
        return StatTextColors.fkdr(fkdr);
    }

    public int getWins() {
        return wins;
    }

    public int getLosses() {
        return losses;
    }

    public int getBedsBroken() {
        return bedsBroken;
    }

    public int getBedsLost() {
        return bedsLost;
    }

    public int getFinals() {
        return finals;
    }

    public double getWLR() {
        return (losses == 0) ? wins : (double) wins / losses;
    }

    public double getBBLR() {
        return (losses == 0) ? bedsBroken : (double) bedsBroken / losses;
    }

    public String getFormattedWLR() {
        DecimalFormat df = new DecimalFormat("#.##");
        return df.format(getWLR());
    }

    public String getBBLRColor() {
        double bblr = getBBLR();
        if (bblr < 0.3) {
            return "§7"; // Gray
        } else if (bblr < 0.9) {
            return "§f"; // White
        } else if (bblr < 1.5) {
            return "§a"; // Green
        } else if (bblr < 2.1) {
            return "§2"; // Dark Green
        } else if (bblr < 3.0) {
            return "§e"; // Yellow
        } else if (bblr < 6.0) {
            return "§6"; // Gold
        } else if (bblr < 9.0) {
            return "§c"; // Red
        } else if (bblr < 15.0) {
            return "§4"; // Dark Red
        } else if (bblr < 30.0) {
            return "§d"; // Light Purple
        } else {
            return "§5"; // Dark Purple
        }
    }

    public String getFormattedBBLR() {
        DecimalFormat df = new DecimalFormat("#.##");
        return df.format(getBBLR());
    }

    public String getFormattedBBLRWithColor() {
        return getBBLRColor() + getFormattedBBLR();
    }

    public String getWLRColor() {
        return StatTextColors.wlr(getWLR());
    }

    public String getWinsColor() {
        return StatTextColors.COUNT;
    }

    public String getBedsColor() {
        return StatTextColors.COUNT;
    }

    public String getFinalsColor() {
        return StatTextColors.COUNT;
    }

    public String getWinstreakColor() {
        return hasWinstreakData ? StatTextColors.streak(winstreak) : StatTextColors.COUNT;
    }

    public String getFormattedWLRWithColor() {
        return getWLRColor() + getFormattedWLR();
    }

    public String getFormattedWinsWithColor() {
        return getWinsColor() + getWins();
    }

    public String getFormattedBedsWithColor() {
        return getBedsColor() + getBedsBroken();
    }

    public String getFormattedFinalsWithColor() {
        return getFinalsColor() + getFinals();
    }

    public String getFormattedWinstreakWithColor() {
        if (!hasWinstreakData) {
            return "§7?";
        }
        return getWinstreakColor() + getWinstreak();
    }
}
