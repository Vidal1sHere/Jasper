package com.vidal1shere.jasper.client.effect.builtin.screen.shake;

import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenFade;
import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.effect.EffectNumber;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.util.Easing;
import com.vidal1shere.jasper.client.effect.EffectCodecs;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import com.vidal1shere.jasper.client.effect.ScreenEffect;
import com.vidal1shere.jasper.client.effect.spec.Fade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

// Intensity in degrees, frequency in oscillations per second, times in game ticks, radius in blocks
@OnlyIn(Dist.CLIENT)
public record CameraShakeEffect(EffectNumber intensity, EffectNumber frequency, EffectNumber duration, Fade fadeIn, Fade fadeOut, Optional<EffectNumber> radius) implements ScreenEffect {
    public static final MapCodec<CameraShakeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            EffectCodecs.number(0.0F, Float.MAX_VALUE).optionalFieldOf("intensity", EffectNumber.of(1.0F)).forGetter(CameraShakeEffect::intensity),
            EffectCodecs.number(0.0F, Float.MAX_VALUE).optionalFieldOf("frequency", EffectNumber.of(15.0F)).forGetter(CameraShakeEffect::frequency),
            EffectCodecs.number(0.0F, Float.MAX_VALUE).optionalFieldOf("duration", EffectNumber.of(0.0F)).forGetter(CameraShakeEffect::duration),
            Fade.CODEC.optionalFieldOf("fade_in", Fade.NONE).forGetter(CameraShakeEffect::fadeIn),
            Fade.CODEC.optionalFieldOf("fade_out", new Fade(EffectNumber.of(6.0F), Easing.EASE_OUT_QUAD, Optional.empty())).forGetter(CameraShakeEffect::fadeOut),
            EffectCodecs.number(0.0F, Float.MAX_VALUE).optionalFieldOf("radius").forGetter(CameraShakeEffect::radius)
    ).apply(instance, CameraShakeEffect::new));

    public CameraShakeEffect(float intensity, float frequency, float duration, Fade fadeIn, Fade fadeOut) {
        this(EffectNumber.of(intensity), EffectNumber.of(frequency), EffectNumber.of(duration), fadeIn, fadeOut, Optional.empty());
    }

    public CameraShakeEffect(float intensity, float frequency, float duration, Fade fadeIn, Fade fadeOut, float radius) {
        this(EffectNumber.of(intensity), EffectNumber.of(frequency), EffectNumber.of(duration), fadeIn, fadeOut, Optional.of(EffectNumber.of(radius)));
    }

    @Override
    public boolean enabled() {
        return JasperClientConfig.CAMERA_SHAKE.get();
    }

    @Override
    @Nullable
    public PlayingEffect start(EffectContext context) {
        if (radius.isEmpty()) {
            return ScreenEffect.super.start(context);
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !enabled()) {
            return null;
        }
        float reach = radius.get().get(context.molang());
        float distance = (float) player.position().distanceTo(context.position());
        return distance >= reach ? null : shake(context, 1.0F - distance / reach);
    }

    @Override
    public PlayingEffect play(EffectContext context) {
        return shake(context, 1.0F);
    }

    private PlayingEffect shake(EffectContext context, float strength) {
        MolangContext molang = context.molang();
        return CameraShakes.start(intensity.get(molang) * strength, frequency.get(molang), new ScreenFade(ScreenFade.GAME_TICKS, duration.get(molang), fadeIn.resolve(molang), fadeOut.resolve(molang), context.bound()));
    }
}
