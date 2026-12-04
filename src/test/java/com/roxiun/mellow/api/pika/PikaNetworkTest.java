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

    @Test public void preservesRealNamesAndFiltersDecorativeRows() {
        assertTrue(PikaNetwork.validName("Player_123"));
        assertFalse(PikaNetwork.validName("§7------"));
        assertFalse(PikaNetwork.validName(""));
    }
}
