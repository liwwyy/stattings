package com.roxiun.mellow.mixin.nametag;

//? if ornithe {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.roxiun.mellow.Mellow;
import com.roxiun.mellow.api.pika.PikaNetwork;
import com.roxiun.mellow.data.TabStats;
import com.roxiun.mellow.util.RgbaColor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumChatFormatting;
import org.spongepowered.asm.mixin.Unique;
//?} else {
/*import cc.polyfrost.oneconfig.config.core.OneColor;
*///?}
import com.roxiun.mellow.util.nametag.NametagRenderContext;
import net.minecraft.client.renderer.entity.Render;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Render.class)
public class RenderNametagColorMixin {

    //? if ornithe {
    @Unique private static final String[] mellow$PIKA_STATS =
        {"", "fkdr", "stars", "wlr", "winstreak", "nametag_finals", "nametag_wins", "nametag_beds"};

    @WrapMethod(method = "renderLivingLabel")
    private void mellow$renderPikaStat(Entity entity, String label, double x, double y, double z, int maxDistance,
                                      Operation<Void> original) {
        PikaNetwork pika = PikaNetwork.INSTANCE;
        if (!pika.active() || !(entity instanceof EntityPlayer) || label == null) {
            original.call(entity, label, x, y, z, maxDistance);
            return;
        }
        String plain = EnumChatFormatting.getTextWithoutFormattingCodes(label);
        int option = Mellow.config.pikaNametagStat;
        if (plain == null || !plain.contains(entity.getName()) || option <= 0 || option >= mellow$PIKA_STATS.length) {
            original.call(entity, label, x, y, z, maxDistance);
            return;
        }
        TabStats stats = pika.tab(entity.getName());
        String value = stats == null ? null : stats.value(mellow$PIKA_STATS[option]);
        if (value == null || value.isEmpty()) {
            original.call(entity, label, x, y, z, maxDistance);
        } else if (Mellow.config.pikaNametagStatPosition == 1) {
            original.call(entity, label, x, y, z, maxDistance);
            original.call(entity, "§7" + value, x, y + 0.28, z, maxDistance);
        } else {
            original.call(entity, label + " §8| §7" + value, x, y, z, maxDistance);
        }
    }
    //?}

    @ModifyArgs(
        method = "renderLivingLabel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/WorldRenderer;color(FFFF)Lnet/minecraft/client/renderer/WorldRenderer;"
        )
    )
    private void mellow$setBackgroundColor(Args args) {
        if (!NametagRenderContext.isActive()) {
            return;
        }

        //? if ornithe {
        RgbaColor color = NametagRenderContext.getColor();
        //?} else {
        /*OneColor color = NametagRenderContext.getColor();
        *///?}
        if (color == null) {
            return;
        }

        args.set(0, color.getRed() / 255f);
        args.set(1, color.getGreen() / 255f);
        args.set(2, color.getBlue() / 255f);
    }
}
