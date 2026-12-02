package com.vidal1shere.jasper.client.effect.builtin.afterimage;

import net.minecraft.util.Mth;
import net.minecraft.util.FastColor;
import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.effect.spec.Fade;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import com.vidal1shere.jasper.layer.AnimationTarget;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Optional;

@OnlyIn(Dist.CLIENT)
public final class PlayingAfterimage implements PlayingEffect {
    final AfterimageEffect effect;
    final LivingEntity entity;
    final AnimationTarget target;
    final boolean hand;
    private final boolean persist;
    private final float alpha;
    private final float scale;
    private final float endScale;
    private final Fade.Curve fadeIn;
    private final float duration;
    private final Fade.Curve fadeOut;
    private final Optional<Float> interval;
    private boolean emitting = true;
    private double lastCopy = Double.NEGATIVE_INFINITY;
    int copies;

    PlayingAfterimage(AfterimageEffect effect, EffectContext context) {
        this.effect = effect;
        this.entity = (LivingEntity) context.entity();
        this.target = context.target();
        this.hand = context.inHandPass();
        this.persist = context.persist();
        MolangContext molang = context.molang();
        this.alpha = effect.alpha().get(molang);
        this.scale = effect.scale().get(molang);
        this.endScale = effect.endScale().get(molang);
        this.fadeIn = effect.fadeIn().resolve(molang);
        this.duration = effect.duration().get(molang);
        this.fadeOut = effect.fadeOut().resolve(molang);
        this.interval = effect.interval().map(value -> value.get(molang));
    }

    // Alive while its copies show, so a stop without persist still removes them
    @Override
    public boolean tick(EffectContext context) {
        return emitting || copies > 0;
    }

    @Override
    public void end() {
        emitting = false;
        if (!persist) {
            Afterimages.remove(this);
        }
    }

    @Override
    public boolean endsByItself() {
        return false;
    }

    boolean done() {
        return (!emitting || entity.isRemoved()) && copies == 0;
    }

    boolean due(double now) {
        return emitting && now - lastCopy >= interval.orElse(0.0F);
    }

    void copied(double now) {
        lastCopy = now;
        copies++;
        if (interval.isEmpty()) {
            emitting = false;
        }
    }

    float lifetime() {
        return fadeIn.duration() + duration + fadeOut.duration();
    }

    float scaleAt(float age) {
        float lifetime = lifetime();
        return Mth.lerp(lifetime <= 0.0F ? 1.0F : Mth.clamp(age / lifetime, 0.0F, 1.0F), scale, endScale);
    }

    int argb(float age) {
        float strength;
        if (age < fadeIn.duration()) {
            strength = fadeIn.progress(age);
        } else if (age < fadeIn.duration() + duration) {
            strength = 1.0F;
        } else {
            strength = 1.0F - fadeOut.progress(age - fadeIn.duration() - duration);
        }
        return FastColor.ARGB32.color(Math.round(alpha * strength * 255.0F), effect.color().getValue());
    }
}
