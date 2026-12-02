package com.vidal1shere.jasper.client.effect.spec;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.effect.EffectCodecs;
import com.vidal1shere.jasper.client.effect.EffectNumber;
import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.util.Easing;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Optional;

// In the time unit of the effect that uses it
@OnlyIn(Dist.CLIENT)
public record Fade(EffectNumber duration, Easing easing, Optional<EffectNumber> argument) {
    public static final Fade NONE = of(0.0F);
    private static final Codec<EffectNumber> DURATION = EffectCodecs.number(0.0F, Float.MAX_VALUE);
    private static final Codec<Fade> FULL = RecordCodecBuilder.create(instance -> instance.group(
            DURATION.fieldOf("duration").forGetter(Fade::duration),
            Easing.CODEC.optionalFieldOf("easing", Easing.LINEAR).forGetter(Fade::easing),
            EffectCodecs.number(-Float.MAX_VALUE, Float.MAX_VALUE).optionalFieldOf("argument").forGetter(Fade::argument)
    ).apply(instance, Fade::new));
    public static final Codec<Fade> CODEC = Codec.either(DURATION, FULL).xmap(
            either -> either.map(Fade::of, fade -> fade),
            fade -> fade.easing == Easing.LINEAR ? Either.left(fade.duration) : Either.right(fade)
    );

    public static Fade of(float duration) {
        return of(EffectNumber.of(duration));
    }

    public static Fade of(EffectNumber duration) {
        return new Fade(duration, Easing.LINEAR, Optional.empty());
    }

    public Curve resolve(MolangContext context) {
        return new Curve(duration.get(context), easing, argument.map(value -> value.get(context)).orElse(easing.defaultArgument()));
    }

    public record Curve(float duration, Easing easing, float argument) {
        public float progress(double elapsed) {
            if (duration <= 0.0F) {
                return 1.0F;
            }
            return easing.apply((float) Mth.clamp(elapsed / duration, 0.0, 1.0), argument);
        }
    }
}
