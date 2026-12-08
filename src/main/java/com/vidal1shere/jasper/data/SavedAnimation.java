package com.vidal1shere.jasper.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.PlayOptions;
import com.vidal1shere.jasper.util.EnumNames;
import net.minecraft.resources.ResourceLocation;

// Keeps the original start tick, in the time of the entity clock: it goes on across saves, so a finished play once stays finished
public record SavedAnimation(AnimationTarget target, ResourceLocation layer, ResourceLocation animation, long startTick, PlayOptions options) {
    private static final Codec<AnimationTarget> TARGET_CODEC = EnumNames.codec(AnimationTarget.class);

    public static final Codec<SavedAnimation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TARGET_CODEC.optionalFieldOf("target", AnimationTarget.MODEL).forGetter(SavedAnimation::target),
            ResourceLocation.CODEC.fieldOf("layer").forGetter(SavedAnimation::layer),
            ResourceLocation.CODEC.fieldOf("animation").forGetter(SavedAnimation::animation),
            Codec.LONG.fieldOf("start_tick").forGetter(SavedAnimation::startTick),
            PlayOptions.CODEC.forGetter(SavedAnimation::options)
    ).apply(instance, SavedAnimation::new));

    public boolean sameKey(AnimationTarget target, ResourceLocation layer) {
        return this.target == target && this.layer.equals(layer);
    }
}
