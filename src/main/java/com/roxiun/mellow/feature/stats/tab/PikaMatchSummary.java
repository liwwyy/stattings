package com.roxiun.mellow.feature.stats.tab;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

public final class PikaMatchSummary {
    private static final Pattern BEDS = Pattern.compile("(?i)\\bbeds? destroyed\\s*[:：]\\s*(\\d+)");
    private static final Pattern KILLS = Pattern.compile("(?i)(?<!final )\\bkills?\\s*[:：]\\s*(\\d+)");
    private static final Pattern FINALS = Pattern.compile("(?i)\\bfinal kills?\\s*[:：]\\s*(\\d+)");
    private PikaMatchSummary() {}

    public static IChatComponent footer(IChatComponent header, IChatComponent footer) {
        String text = (header == null ? "" : header.getUnformattedText()) + "\n"
            + (footer == null ? "" : footer.getUnformattedText());
        Matcher beds = BEDS.matcher(text);
        Matcher kills = KILLS.matcher(text);
        Matcher finals = FINALS.matcher(text);
        if (!beds.find() || !kills.find() || !finals.find()) return footer;
        String line = "§7Beds: §f" + beds.group(1) + " §8| §7Kills: §f" + kills.group(1)
            + " §8| §7Finals: §f" + finals.group(1);
        if (footer == null) return new ChatComponentText(line);
        return footer.createCopy().appendText("\n" + line);
    }
}
