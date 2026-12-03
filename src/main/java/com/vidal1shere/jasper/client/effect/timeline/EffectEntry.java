package com.vidal1shere.jasper.client.effect.timeline;

import com.vidal1shere.jasper.client.effect.AnimationEffect;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public record EffectEntry(float time, AnimationEffect effect, @Nullable String locator, boolean follow, Until until, boolean persist) {
}
