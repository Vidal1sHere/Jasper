package com.vidal1shere.jasper.client.effect.builtin.screen.fov;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenEffects;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenFade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class FovModifiers {
    private static final ScreenEffects<Float> ACTIVE = new ScreenEffects<>(JasperClientConfig.FOV::get);

    static ScreenFade start(float amount, ScreenFade fade) {
        return ACTIVE.start(amount, fade);
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        float[] modifier = {event.getNewFovModifier()};
        ACTIVE.forEach(now, (fade, amount) -> modifier[0] *= 1.0F + amount * fade.strength(now));
        event.setNewFovModifier(modifier[0]);
    }
}
