package com.roxiun.mellow.api.pika;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class PikaNetworkTest {
    @Test public void recognizesOnlyPikaHosts() {
        assertTrue(PikaNetwork.isHost("Play.Pika-Network.Net.:25565"));
        assertTrue(PikaNetwork.isHost("pika.host"));
        assertFalse(PikaNetwork.isHost("pika-network.net.example.com"));
        assertFalse(PikaNetwork.isHost("notpika.host"));
    }

    @Test public void distinguishesLobbyWaitingAndLive() {
        assertEquals(0, PikaNetwork.bedWarsPhase("Bed Wars", Collections.singletonList("Your Level: 2")));
        assertEquals(1, PikaNetwork.bedWarsPhase("Bed Wars", Arrays.asList("Map: Glacier", "Players: 4/16")));
        assertEquals(2, PikaNetwork.bedWarsPhase("Bed Wars", Collections.singletonList("R Red: ✓")));
        assertEquals(0, PikaNetwork.bedWarsPhase("Sky Wars", Collections.singletonList("Map: Other")));
    }

    @Test public void detectsStandaloneRedRegardlessOfSidebarFormatting() {
        assertEquals(2, PikaNetwork.bedWarsPhase("BedWars", Arrays.asList("Map: Glacier", "§7✓ §cR§le§rd §f❤")));
        assertEquals(2, PikaNetwork.bedWarsPhase("BED WARS", Collections.singletonList("✦ [RED] ✗")));
        assertEquals(2, PikaNetwork.bedWarsPhase("Bed Wars", Collections.singletonList("§x§F§F§0§0§0§0Red")));
        assertEquals(1, PikaNetwork.bedWarsPhase("BedWars", Arrays.asList("Map: Glacier", "Sponsored by Pika")));
        assertEquals(0, PikaNetwork.bedWarsPhase("BedWars", Arrays.asList("Green ✓", "Diamond II: 2:13")));
        assertEquals(0, PikaNetwork.bedWarsPhase("Sky Wars", Collections.singletonList("Red ✗")));
    }

    @Test public void keepsTheTabAcrossTheMatchStartFromTheClientLog() {
        assertTrue(PikaNetwork.isMatchStart("BedWars ► You are now in team Green."));
        assertTrue(PikaNetwork.isMatchStart("                  Goodluck with your BedWars Game"));
        assertFalse(PikaNetwork.isMatchStart("Player: BedWars ► You are now in team Green."));
        assertEquals(2, PikaNetwork.resolvePhase(1, 0, "", Collections.emptyList(), true, true, false));
        assertEquals(2, PikaNetwork.resolvePhase(2, 0, "BED WARS", Collections.singletonList("Kills: 1"), false, true, false));
        assertEquals(0, PikaNetwork.resolvePhase(2, 0, "BED WARS", Collections.singletonList("Your Level: 20"), false, true, false));
        assertEquals(0, PikaNetwork.resolvePhase(2, 0, "Sky Wars", Collections.emptyList(), false, true, false));
        assertEquals(1, PikaNetwork.resolvePhase(2, 1, "BED WARS", Collections.singletonList("Map: Aquarium"), false, true, false));
        assertEquals(1, PikaNetwork.resolvePhase(0, 1, "BedWars Lobby", Collections.singletonList("Map: Aquarium"), false, false, false));
    }

    @Test public void keepsPikaBedWarsStatsInSpectatorMode() {
        assertTrue(PikaNetwork.spectatorSidebar("§cSpectator", Collections.emptyList()));
        assertTrue(PikaNetwork.spectatorSidebar("BED WARS Spectator", Collections.emptyList()));
        assertEquals(2, PikaNetwork.resolvePhase(0, 0, "BED WARS Spectator", Collections.emptyList(), false, false, true));
        assertTrue(PikaNetwork.spectatorSidebar("Bed Wars", Collections.singletonList("Spectating: Player")));
        assertEquals(2, PikaNetwork.resolvePhase(2, 0, "", Collections.emptyList(), false, false, true));
        assertEquals(2, PikaNetwork.resolvePhase(2, 0, "Spectator", Collections.emptyList(), false, true, true));
        assertEquals(2, PikaNetwork.resolvePhase(0, 0, "BED WARS", Collections.singletonList("Spectating: Player"), false, false, true));
        assertEquals(0, PikaNetwork.resolvePhase(0, 0, "Spectator", Collections.emptyList(), false, false, true));
        assertEquals(0, PikaNetwork.resolvePhase(2, 0, "Sky Wars", Collections.singletonList("Spectating: Player"), false, true, true));
        assertEquals(0, PikaNetwork.resolvePhase(2, 0, "PikaNetwork", Collections.emptyList(), false, true, true));
        assertEquals(0, PikaNetwork.resolvePhase(2, 0, "Bed Wars", Collections.singletonList("Your Level: 20"), false, true, true));
    }

    @Test public void preservesRealNamesAndFiltersDecorativeRows() {
        assertTrue(PikaNetwork.validName("Player_123"));
        assertFalse(PikaNetwork.validName("§7------"));
        assertFalse(PikaNetwork.validName(""));
    }
}
