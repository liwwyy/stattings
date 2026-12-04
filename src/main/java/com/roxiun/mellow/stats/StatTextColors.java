package com.roxiun.mellow.stats;

/** Stat bands used by ChuStatsu. Rank, team, and other Minecraft text retain their own colors. */
public final class StatTextColors {
    public static final String COUNT = "§7";
    private static final String[] GRADES = {"§7", "§a", "§e", "§6", "§c", "§4", "§d"};
    private static final String[] LEVELS = {"§7", "§f", "§a", "§b", "§9", "§5", "§d", "§e", "§6", "§c", "§4"};
    private static final double[] FKDR = {1, 2, 3, 5, 7.5, 10};
    private static final double[] WLR = {.5, 1, 2, 5, 7, 10};
    private static final double[] STREAK = {2, 5, 10, 25, 50, 100};
    private static final double[] NAMETAG_FINALS = {100, 500, 1000, 5000, 10000, 25000};
    private static final double[] NAMETAG_WINS = {10, 50, 100, 500, 1000, 5000};
    private static final double[] NAMETAG_BEDS = {50, 100, 500, 1000, 5000, 10000};

    private StatTextColors() {}

    public static String level(int value) {
        return LEVELS[Math.max(0, Math.min(LEVELS.length - 1, value / 10))];
    }

    public static String fkdr(double value) { return grade(value, FKDR); }
    public static String wlr(double value) { return grade(value, WLR); }
    public static String streak(int value) { return grade(value, STREAK); }
    public static String nametagFinals(int value) { return grade(value, NAMETAG_FINALS); }
    public static String nametagWins(int value) { return grade(value, NAMETAG_WINS); }
    public static String nametagBeds(int value) { return grade(value, NAMETAG_BEDS); }

    public static String ping(int value) {
        if (value == 0) return "§8?";
        if (value < 0) return "§8-";
        String color = value <= 90 ? "§a" : value <= 140 ? "§e"
            : value <= 200 ? "§6" : value < 400 ? "§c" : "§4";
        return color + value;
    }

    private static String grade(double value, double[] bands) {
        int band = 0;
        while (band < bands.length && value >= bands[band]) band++;
        return GRADES[band];
    }
}
