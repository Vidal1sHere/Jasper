package com.vidal1shere.jasper.client.effect.timeline;

import net.minecraft.world.InteractionHand;
import com.vidal1shere.jasper.client.animation.AnimationTrack;
import com.vidal1shere.jasper.layer.LayerKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// A keyframe effect fired before a render of its animation drew the locators it is placed at
@OnlyIn(Dist.CLIENT)
public record PendingEffect(LayerKey key, AnimationTrack.Fade fade, InteractionHand hand, EffectEntry effect, float at, Until until, boolean locatedOnly, long fired) {
}
