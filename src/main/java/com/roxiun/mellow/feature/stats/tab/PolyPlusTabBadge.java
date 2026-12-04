package com.roxiun.mellow.feature.stats.tab;

import java.lang.reflect.Method;
import net.minecraft.client.network.NetworkPlayerInfo;

//? if ornithe {
import net.fabricmc.loader.api.FabricLoader;
//?}

final class PolyPlusTabBadge {
    private static final PolyPlusTabBadge BRIDGE = resolve();
    private final Method visible;
    private final Method draw;
    private final int advance;

    private PolyPlusTabBadge(Method visible, Method draw, int advance) {
        this.visible = visible;
        this.draw = draw;
        this.advance = advance;
    }

    static int width(NetworkPlayerInfo info) {
        if (BRIDGE == null) return 0;
        try {
            return Boolean.TRUE.equals(BRIDGE.visible.invoke(null, info)) ? BRIDGE.advance : 0;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return 0;
        }
    }

    static void draw(int x, int y) {
        if (BRIDGE == null) return;
        try {
            BRIDGE.draw.invoke(null, x, y);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // PolyPlus is optional and its render API may vary across versions.
        }
    }

    private static PolyPlusTabBadge resolve() {
        //? if ornithe {
        if (!FabricLoader.getInstance().isModLoaded("polyplus")) return null;
        try {
            Class<?> badge = Class.forName("org.polyfrost.polyplus.client.PolyPlusBadge");
            Method predicate = badge.getMethod("shouldBadgeTab", NetworkPlayerInfo.class);
            Method draw;
            int advance;
            try {
                draw = badge.getMethod("blitTab", int.class, int.class);
                advance = badge.getField("BADGE_ADVANCE").getInt(null);
            } catch (NoSuchFieldException | NoSuchMethodException e) {
                draw = badge.getMethod("drawBadge", int.class, int.class);
                advance = 12;
            }
            return new PolyPlusTabBadge(predicate, draw, advance);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
        //?} else {
        /*return null;
        *///?}
    }
}
