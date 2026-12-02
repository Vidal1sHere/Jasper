package com.vidal1shere.jasper.client.effect.builtin.trail;

import net.minecraft.util.Mth;
import net.minecraft.util.FastColor;
import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.effect.EffectNumber;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class PlayingTrail implements PlayingEffect {
    private static final int MAX_RINGS = 1024;

    final TrailEffect effect;
    final Deque<Ring> rings = new ArrayDeque<>();
    private final Entity entity;
    private final EffectContext context;
    private final boolean hand;
    private final boolean persist;
    final float lifetime;
    private final float interval;
    private final float[] alpha;
    private final float[] endAlpha;
    private final float shrink;
    final float width;
    final int smoothing;
    private boolean recording = true;
    private double lastRing = Double.NEGATIVE_INFINITY;
    private Vec3 anchor;

    PlayingTrail(TrailEffect effect, EffectContext context) {
        this.effect = effect;
        this.entity = context.entity();
        this.context = context;
        this.hand = context.inHandPass();
        this.persist = context.persist();
        MolangContext molang = context.molang();
        this.lifetime = effect.lifetime().get(molang);
        this.interval = effect.interval().get(molang);
        this.alpha = resolve(effect.alpha(), molang);
        this.endAlpha = resolve(effect.endAlpha(), molang);
        this.shrink = effect.shrink().get(molang);
        this.width = effect.width().get(molang);
        this.smoothing = effect.smoothing().round(molang);
        this.anchor = entity.position();
    }

    @Override
    public boolean tick(EffectContext context) {
        return recording;
    }

    @Override
    public void end() {
        recording = false;
        if (!persist) {
            rings.clear();
        }
    }

    @Override
    public boolean endsByItself() {
        return false;
    }

    // A ring never mixes positions of two frames
    void record(long frame, double now, float partialTick) {
        if (!recording || now - lastRing < interval) {
            return;
        }
        Vec3 origin = origin(partialTick);
        Vec3[] points = new Vec3[effect.locators().size()];
        for (int i = 0; i < points.length; i++) {
            Vec3 point = context.inFrame(effect.locators().get(i), frame);
            if (point == null) {
                return;
            }
            points[i] = point.subtract(origin);
        }
        rings.addLast(new Ring(points, now));
        lastRing = now;
        if (rings.size() > MAX_RINGS) {
            rings.removeFirst();
        }
    }

    Vec3 origin(float partialTick) {
        if (effect.space() == TrailEffect.Space.WORLD) {
            return Vec3.ZERO;
        }
        if (!entity.isRemoved()) {
            anchor = entity.getPosition(partialTick);
        }
        return anchor;
    }

    boolean hand() {
        return hand;
    }

    void trim(double now) {
        while (!rings.isEmpty() && now - rings.peekFirst().time() >= lifetime) {
            rings.removeFirst();
        }
    }

    boolean finished() {
        return !recording && rings.isEmpty();
    }

    int argb(float age, int index) {
        float t = effect.easing().apply(Mth.clamp(age, 0.0F, 1.0F), effect.easing().defaultArgument());
        int start = TrailEffect.at(effect.color(), index).getValue();
        int end = TrailEffect.at(effect.endColor().orElse(effect.color()), index).getValue();
        int rgb = FastColor.ARGB32.lerp(t, start, end) & 0xFFFFFF;
        float opacity = Mth.lerp(t, alpha[Math.min(index, alpha.length - 1)], endAlpha[Math.min(index, endAlpha.length - 1)]);
        return Math.round(Mth.clamp(opacity, 0.0F, 1.0F) * 255.0F) << 24 | rgb;
    }

    float shrinking(float age) {
        return shrink * effect.easing().apply(Mth.clamp(age, 0.0F, 1.0F), effect.easing().defaultArgument());
    }

    private static float[] resolve(List<EffectNumber> values, MolangContext context) {
        float[] resolved = new float[values.size()];
        for (int i = 0; i < resolved.length; i++) {
            resolved[i] = values.get(i).get(context);
        }
        return resolved;
    }

    record Ring(Vec3[] points, double time) {
    }
}
