package com.roxiun.mellow.stats;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class StatTextColorsTest {
    @Test public void appliesChuStatsuThresholdsInclusively() {
        assertEquals("§7", StatTextColors.fkdr(.99));
        assertEquals("§a", StatTextColors.fkdr(1));
        assertEquals("§4", StatTextColors.fkdr(7.5));
        assertEquals("§d", StatTextColors.fkdr(10));
        assertEquals("§a", StatTextColors.wlr(.5));
        assertEquals("§6", StatTextColors.wlr(2));
        assertEquals("§6", StatTextColors.streak(10));
        assertEquals("§d", StatTextColors.streak(100));
        assertEquals("§7", StatTextColors.level(9));
        assertEquals("§f", StatTextColors.level(10));
        assertEquals("§4", StatTextColors.level(101));
    }

    @Test public void keepsTheReferenceNametagAndPingBands() {
        assertEquals("§6", StatTextColors.nametagFinals(1000));
        assertEquals("§c", StatTextColors.nametagWins(500));
        assertEquals("§d", StatTextColors.nametagBeds(10000));
        assertEquals("§a90", StatTextColors.ping(90));
        assertEquals("§e91", StatTextColors.ping(91));
        assertEquals("§4400", StatTextColors.ping(400));
    }
}
