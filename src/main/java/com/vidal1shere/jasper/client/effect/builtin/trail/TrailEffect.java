package com.vidal1shere.jasper.client.effect.builtin.trail;

import com.vidal1shere.jasper.client.effect.EffectNumber;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.util.Easing;
import com.vidal1shere.jasper.client.effect.AnimationEffect;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import com.vidal1shere.jasper.client.effect.spec.Blend;
import com.vidal1shere.jasper.client.effect.EffectCodecs;
import com.vidal1shere.jasper.client.effect.spec.Light;
import com.vidal1shere.jasper.util.EnumNames;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Optional;

// Lifetime and interval are game ticks
@OnlyIn(Dist.CLIENT)
public record TrailEffect(List<String> locators, EffectNumber lifetime, EffectNumber interval, List<TextColor> color, Optional<List<TextColor>> endColor,
                          List<EffectNumber> alpha, List<EffectNumber> endAlpha, Easing easing, EffectNumber shrink, Blend blend, Light light,
                          Optional<ResourceLocation> texture, EffectNumber width, EffectNumber smoothing, Space space) implements AnimationEffect {
    private static final Codec<EffectNumber> UNIT = EffectCodecs.number(0.0F, 1.0F);
    private static final Codec<EffectNumber> POSITIVE = EffectCodecs.number(0.001F, Float.MAX_VALUE);

    public static final MapCodec<TrailEffect> CODEC = RecordCodecBuilder.<TrailEffect>mapCodec(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("locators").forGetter(TrailEffect::locators),
            POSITIVE.optionalFieldOf("lifetime", EffectNumber.of(10.0F)).forGetter(TrailEffect::lifetime),
            POSITIVE.optionalFieldOf("interval", EffectNumber.of(0.5F)).forGetter(TrailEffect::interval),
            oneOrMore(TextColor.CODEC).optionalFieldOf("color", List.of(TextColor.fromLegacyFormat(ChatFormatting.WHITE))).forGetter(TrailEffect::color),
            oneOrMore(TextColor.CODEC).optionalFieldOf("end_color").forGetter(TrailEffect::endColor),
            oneOrMore(UNIT).optionalFieldOf("alpha", List.of(EffectNumber.of(1.0F))).forGetter(TrailEffect::alpha),
            oneOrMore(UNIT).optionalFieldOf("end_alpha", List.of(EffectNumber.of(0.0F))).forGetter(TrailEffect::endAlpha),
            Easing.CODEC.optionalFieldOf("easing", Easing.LINEAR).forGetter(TrailEffect::easing),
            UNIT.optionalFieldOf("shrink", EffectNumber.of(0.0F)).forGetter(TrailEffect::shrink),
            Blend.CODEC.optionalFieldOf("blend", Blend.ADDITIVE).forGetter(TrailEffect::blend),
            Light.CODEC.optionalFieldOf("light", Light.FULL).forGetter(TrailEffect::light),
            ResourceLocation.CODEC.optionalFieldOf("texture").forGetter(TrailEffect::texture),
            POSITIVE.optionalFieldOf("width", EffectNumber.of(0.25F)).forGetter(TrailEffect::width),
            EffectCodecs.integer(0, 16).optionalFieldOf("smoothing", EffectNumber.of(3.0F)).forGetter(TrailEffect::smoothing),
            Space.CODEC.optionalFieldOf("space", Space.WORLD).forGetter(TrailEffect::space)
    ).apply(instance, TrailEffect::new)).validate(effect -> effect.locators.isEmpty()
            ? DataResult.error(() -> "a trail needs at least one locator")
            : DataResult.success(effect));

    public TrailEffect(List<String> locators, float lifetime, float interval, List<TextColor> color, Optional<List<TextColor>> endColor, List<Float> alpha, List<Float> endAlpha,
                       Easing easing, float shrink, Blend blend, Light light, Optional<ResourceLocation> texture, float width, int smoothing, Space space) {
        this(locators, EffectNumber.of(lifetime), EffectNumber.of(interval), color, endColor, alpha.stream().map(EffectNumber::of).toList(), endAlpha.stream().map(EffectNumber::of).toList(),
                easing, EffectNumber.of(shrink), blend, light, texture, EffectNumber.of(width), EffectNumber.of(smoothing), space);
    }

    @Override
    public PlayingEffect start(EffectContext context) {
        return Trails.start(this, context);
    }

    static <T> T at(List<T> values, int index) {
        return values.get(Math.min(index, values.size() - 1));
    }

    private static <T> Codec<List<T>> oneOrMore(Codec<T> codec) {
        return Codec.either(codec, ExtraCodecs.nonEmptyList(codec.listOf())).xmap(
                either -> either.map(List::of, list -> list),
                list -> list.size() == 1 ? Either.left(list.getFirst()) : Either.right(list)
        );
    }

    // Entity rings follow the entity position, not its rotation
    public enum Space {
        WORLD,
        ENTITY;

        public static final Codec<Space> CODEC = EnumNames.codec(Space.class);
    }
}
