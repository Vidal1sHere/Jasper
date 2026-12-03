package com.vidal1shere.jasper.client.effect.builtin.screen.flash;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenEffects;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenFade;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class Flashes {
    private static final ScreenEffects<Flash> ACTIVE = new ScreenEffects<>(JasperClientConfig.FLASH::get);

    static ScreenFade start(int color, float opacity, ScreenFade fade) {
        return ACTIVE.start(new Flash(color, opacity), fade);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        GuiGraphics graphics = event.getGuiGraphics();
        long now = Util.getMillis();
        ACTIVE.forEach(now, (fade, flash) -> {
            int alpha = Math.round(flash.opacity * fade.strength(now) * 255.0F);
            if (alpha > 0) {
                graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | flash.color & 0xFFFFFF);
            }
        });
    }

    private record Flash(int color, float opacity) {
    }
}
