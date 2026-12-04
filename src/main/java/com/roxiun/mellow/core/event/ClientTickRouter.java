package com.roxiun.mellow.core.event;

import com.roxiun.mellow.api.hypixel.HypixelFeatures;
import com.roxiun.mellow.feature.replay.ReplayManager;
//? if ornithe {
import org.polyfrost.oneconfig.api.event.v1.invoke.impl.Subscribe;
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent;
//?} else {
/*import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
*///?}

public class ClientTickRouter {

    private final HypixelFeatures hypixelFeatures;
    private int ticks;
    private boolean wasEnabled;

    public ClientTickRouter(HypixelFeatures hypixelFeatures) {
        this.hypixelFeatures = hypixelFeatures;
    }

    //? if ornithe {
    @Subscribe
    public void onClientTick(TickEvent.Start event) {

    //?} else {
    /*@SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
    *///?}
            //? if ornithe {
            if (++ticks % 20 == 0 || !com.roxiun.mellow.Mellow.isEnabled())
                com.roxiun.mellow.api.pika.PikaNetwork.INSTANCE.tick();
            //?} else {
            /*ticks++;
            *///?}
            boolean enabled = com.roxiun.mellow.Mellow.isEnabled();
            if (!enabled) {
                if (wasEnabled) {
                    ReplayManager.getInstance().onModDisabled();
                    com.roxiun.mellow.feature.stats.tab.TabSocial.reset();
                }
                wasEnabled = false;
                return;
            }
            if (!wasEnabled) com.roxiun.mellow.autoupdate.GitHubUpdater.init(com.roxiun.mellow.Mellow.config);
            wasEnabled = true;
            hypixelFeatures.onClientTick();
            if (ticks % 20 == 0) com.roxiun.mellow.util.ping.PingProviderUtils.warmTab(
                hypixelFeatures.getGameSnapshot(), com.roxiun.mellow.Mellow.config);
            if (com.roxiun.mellow.Mellow.partyBlacklistWarningService != null)
                com.roxiun.mellow.Mellow.partyBlacklistWarningService.onSnapshotUpdate(hypixelFeatures.getGameSnapshot());
            if (com.roxiun.mellow.Mellow.inGameTabStatsSyncService != null)
                com.roxiun.mellow.Mellow.inGameTabStatsSyncService.onSnapshotUpdate(hypixelFeatures.getGameSnapshot());
            ReplayManager
                .getInstance()
                .onClientTick(hypixelFeatures.getGameSnapshot());
        //? if forge {
        /*}
        *///?}
    }
}
