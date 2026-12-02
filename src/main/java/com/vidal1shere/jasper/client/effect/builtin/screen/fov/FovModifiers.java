package com.vidal1shere.jasper.client.effect.builtin.screen.fov;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenFade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class FovModifiers {
    private static final List<Change> ACTIVE = new ArrayList<>();

    static ScreenFade start(float amount, ScreenFade fade) {
        ACTIVE.add(new Change(fade, amount));
        return fade;
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !JasperClientConfig.FOV.get()) {
            ACTIVE.clear();
            return;
        }
        long now = level.getGameTime();
        ACTIVE.removeIf(change -> change.fade.over(now));
        float modifier = event.getNewFovModifier();
        for (Change change : ACTIVE) {
            modifier *= 1.0F + change.amount * change.fade.strength(now);
        }
        event.setNewFovModifier(modifier);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }

    private record Change(ScreenFade fade, float amount) {
    }
}
