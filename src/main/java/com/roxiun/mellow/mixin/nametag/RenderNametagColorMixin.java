package com.roxiun.mellow.mixin.nametag;

//? if ornithe {
import com.roxiun.mellow.util.RgbaColor;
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
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "renderLivingLabel", at = @At("HEAD"),
        argsOnly = true, ordinal = 0)
    private String mellow$pikaStat(String label, net.minecraft.entity.Entity entity) {
        com.roxiun.mellow.api.pika.PikaNetwork pika = com.roxiun.mellow.api.pika.PikaNetwork.INSTANCE;
        if (!pika.active() || !(entity instanceof net.minecraft.entity.player.EntityPlayer)
            || label == null || !label.contains(entity.getName())) return label;
        int option = com.roxiun.mellow.Mellow.config.pikaNametagStat;
        String[] ids = {"", "fkdr", "stars", "wlr", "winstreak", "finals", "wins", "beds"};
        if (option <= 0 || option >= ids.length) return label;
        com.roxiun.mellow.data.TabStats stats = pika.tab(entity.getName());
        String value = stats == null ? null : stats.value(ids[option]);
        return value == null ? label : label + " §8| §7" + value;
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
