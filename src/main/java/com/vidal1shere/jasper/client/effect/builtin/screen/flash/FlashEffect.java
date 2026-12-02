package com.vidal1shere.jasper.client.effect.builtin.screen.flash;

import com.vidal1shere.jasper.client.effect.builtin.screen.ScreenFade;
import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.effect.EffectNumber;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import com.vidal1shere.jasper.client.effect.EffectCodecs;
import com.vidal1shere.jasper.client.effect.ScreenEffect;
import com.vidal1shere.jasper.client.effect.spec.Fade;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// Milliseconds on the real clock, so it keeps fading while a hit stop freezes the game
@OnlyIn(Dist.CLIENT)
public record FlashEffect(TextColor color, EffectNumber opacity, EffectNumber duration, Fade fadeIn, Fade fadeOut) implements ScreenEffect {
    public static final MapCodec<FlashEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            TextColor.CODEC.optionalFieldOf("color", TextColor.fromLegacyFormat(ChatFormatting.WHITE)).forGetter(FlashEffect::color),
            EffectCodecs.number(0.0F, 1.0F).optionalFieldOf("opacity", EffectNumber.of(0.5F)).forGetter(FlashEffect::opacity),
            EffectCodecs.number(0.0F, Float.MAX_VALUE).optionalFieldOf("duration", EffectNumber.of(50.0F)).forGetter(FlashEffect::duration),
            Fade.CODEC.optionalFieldOf("fade_in", Fade.NONE).forGetter(FlashEffect::fadeIn),
            Fade.CODEC.optionalFieldOf("fade_out", Fade.of(150.0F)).forGetter(FlashEffect::fadeOut)
    ).apply(instance, FlashEffect::new));

    public FlashEffect(TextColor color, float opacity, float duration, Fade fadeIn, Fade fadeOut) {
        this(color, EffectNumber.of(opacity), EffectNumber.of(duration), fadeIn, fadeOut);
    }

    @Override
    public boolean enabled() {
        return JasperClientConfig.FLASH.get();
    }

    @Override
    public PlayingEffect play(EffectContext context) {
        MolangContext molang = context.molang();
        return Flashes.start(color.getValue(), opacity.get(molang), new ScreenFade(ScreenFade.REAL_MILLIS, duration.get(molang), fadeIn.resolve(molang), fadeOut.resolve(molang), context.bound()));
    }
}
