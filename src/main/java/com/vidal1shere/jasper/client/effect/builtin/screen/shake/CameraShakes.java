package com.vidal1shere.jasper.client.effect.builtin.screen.shake;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenEffects;
import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenFade;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class CameraShakes {
    private static final ScreenEffects<Shake> ACTIVE = new ScreenEffects<>(JasperClientConfig.CAMERA_SHAKE::get);
    private static final RandomSource RANDOM = RandomSource.create();

    static ScreenFade start(float intensity, float frequency, ScreenFade fade) {
        return ACTIVE.start(new Shake(intensity, frequency, RANDOM.nextFloat() * Mth.TWO_PI), fade);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        double now = ClientView.now(minecraft.level, event.getPartialTick());
        float scale = minecraft.options.screenEffectScale().get().floatValue();
        float[] angles = new float[3];
        ACTIVE.forEach(now, (fade, shake) -> {
            float amplitude = shake.intensity * fade.strength(now) * scale;
            double phase = (now - fade.start) / 20.0 * shake.frequency * Mth.TWO_PI + shake.seed;
            angles[0] += amplitude * (float) Math.sin(phase);
            angles[1] += amplitude * 0.6F * (float) Math.sin(phase * 1.37 + 1.0);
            angles[2] += amplitude * 0.4F * (float) Math.sin(phase * 0.71 + 2.0);
        });
        event.setPitch(event.getPitch() + angles[0]);
        event.setYaw(event.getYaw() + angles[1]);
        event.setRoll(event.getRoll() + angles[2]);
    }

    private record Shake(float intensity, float frequency, float seed) {
    }
}
