package com.vidal1shere.jasper.client.effect.builtin.screen.flash;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenFade;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class Flashes {
    private static final List<Flash> ACTIVE = new ArrayList<>();

    static ScreenFade start(int color, float opacity, ScreenFade fade) {
        ACTIVE.add(new Flash(fade, color, opacity));
        return fade;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        if (!JasperClientConfig.FLASH.get()) {
            ACTIVE.clear();
            return;
        }
        long now = Util.getMillis();
        GuiGraphics graphics = event.getGuiGraphics();
        ACTIVE.removeIf(flash -> flash.fade.over(now));
        for (Flash flash : ACTIVE) {
            int alpha = Math.round(flash.opacity * flash.fade.strength(now) * 255.0F);
            if (alpha > 0) {
                graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | flash.color & 0xFFFFFF);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }

    private record Flash(ScreenFade fade, int color, float opacity) {
    }
}
