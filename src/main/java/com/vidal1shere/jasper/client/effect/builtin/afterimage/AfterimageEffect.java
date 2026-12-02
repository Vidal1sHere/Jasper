package com.vidal1shere.jasper.client.effect.builtin.afterimage;

import com.vidal1shere.jasper.client.effect.EffectNumber;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.effect.AnimationEffect;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import com.vidal1shere.jasper.client.effect.spec.Blend;
import com.vidal1shere.jasper.client.effect.EffectCodecs;
import com.vidal1shere.jasper.client.effect.spec.Fade;
import com.vidal1shere.jasper.client.effect.spec.Light;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

// Game ticks
@OnlyIn(Dist.CLIENT)
public record AfterimageEffect(List<String> bones, TextColor color, EffectNumber alpha, EffectNumber scale, EffectNumber endScale, Fade fadeIn, EffectNumber duration, Fade fadeOut,
                               Optional<EffectNumber> interval,
                               boolean texture, Blend blend, Light light) implements AnimationEffect {
    private static final Codec<EffectNumber> TICKS = EffectCodecs.number(0.0F, Float.MAX_VALUE);
    private static final Codec<EffectNumber> SCALE = EffectCodecs.number(0.0F, Float.MAX_VALUE);

    public static final MapCodec<AfterimageEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("bones", List.of()).forGetter(AfterimageEffect::bones),
            TextColor.CODEC.optionalFieldOf("color", TextColor.fromLegacyFormat(ChatFormatting.WHITE)).forGetter(AfterimageEffect::color),
            EffectCodecs.number(0.0F, 1.0F).optionalFieldOf("alpha", EffectNumber.of(0.5F)).forGetter(AfterimageEffect::alpha),
            SCALE.optionalFieldOf("scale", EffectNumber.of(1.0F)).forGetter(AfterimageEffect::scale),
            SCALE.optionalFieldOf("end_scale", EffectNumber.of(1.0F)).forGetter(AfterimageEffect::endScale),
            Fade.CODEC.optionalFieldOf("fade_in", Fade.NONE).forGetter(AfterimageEffect::fadeIn),
            TICKS.optionalFieldOf("duration", EffectNumber.of(2.0F)).forGetter(AfterimageEffect::duration),
            Fade.CODEC.optionalFieldOf("fade_out", Fade.of(6.0F)).forGetter(AfterimageEffect::fadeOut),
            EffectCodecs.number(0.05F, Float.MAX_VALUE).optionalFieldOf("interval").forGetter(AfterimageEffect::interval),
            Codec.BOOL.optionalFieldOf("texture", false).forGetter(AfterimageEffect::texture),
            Blend.CODEC.optionalFieldOf("blend", Blend.TRANSLUCENT).forGetter(AfterimageEffect::blend),
            Light.CODEC.optionalFieldOf("light", Light.FULL).forGetter(AfterimageEffect::light)
    ).apply(instance, AfterimageEffect::new));

    public AfterimageEffect(List<String> bones, TextColor color, float alpha, float scale, float endScale, Fade fadeIn, float duration, Fade fadeOut, Optional<Float> interval,
                            boolean texture, Blend blend, Light light) {
        this(bones, color, EffectNumber.of(alpha), EffectNumber.of(scale), EffectNumber.of(endScale), fadeIn, EffectNumber.of(duration), fadeOut, interval.map(EffectNumber::of), texture, blend, light);
    }

    @Override
    @Nullable
    public PlayingEffect start(EffectContext context) {
        if (!(context.entity() instanceof LivingEntity)) {
            return null;
        }
        return Afterimages.start(this, context);
    }

    @Override
    public boolean placed() {
        return false;
    }
}
