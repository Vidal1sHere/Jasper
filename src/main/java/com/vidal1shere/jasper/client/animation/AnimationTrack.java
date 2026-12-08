package com.vidal1shere.jasper.client.animation;

import com.vidal1shere.jasper.client.animation.keyframe.BoneSampler;
import com.vidal1shere.jasper.client.animation.pose.AnimationPose;
import com.vidal1shere.jasper.client.data.CapturedLocator;
import com.vidal1shere.jasper.client.loading.JasperAnimationLoader;
import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.molang.MolangQuery;
import com.vidal1shere.jasper.layer.PlayOptions;
import com.vidal1shere.jasper.layer.PlayView;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public final class AnimationTrack {
    public static final int MAX_FADES = 8;
    public static final float BEFORE_START = -1.0F;

    public record Entry(@Nullable ResourceLocation id, double startTick, float speed, boolean loop, @Nullable ResourceLocation firstPerson, PlayView view) {
        public static Entry none(double tick) {
            return new Entry(null, tick, 1.0F, false, null, PlayView.ALL);
        }

        public static Entry of(ResourceLocation id, double startTick, PlayOptions options) {
            return new Entry(id, startTick, options.speed(), options.loop(), options.firstPerson(), options.view());
        }

        // Never wrapped, so the cycles of a loop can be counted
        public float elapsed(double now) {
            return (float) Math.max(0.0, (now - startTick) / 20.0 * speed);
        }

        public float seconds(double now, JasperAnimation animation) {
            float seconds = elapsed(now);
            return loops(animation) && animation.length() > 0.0F ? seconds % animation.length() : seconds;
        }

        public boolean loops(JasperAnimation animation) {
            return loop && animation.loop() == JasperAnimation.LoopType.PLAY_ONCE;
        }

        public boolean cycles(JasperAnimation animation) {
            return animation.loop() == JasperAnimation.LoopType.LOOP || loops(animation);
        }

        // The tick a play once animation ends by itself, infinity for the others
        public double end(JasperAnimation animation) {
            if (animation.loop() != JasperAnimation.LoopType.PLAY_ONCE || loop) {
                return Double.POSITIVE_INFINITY;
            }
            return startTick + animation.length() * 20.0 / speed;
        }
    }

    // Seen from the tick its effects start firing, which is later than its start when it resumes or was joined late
    public static final class Fade {
        private final Entry entry;
        private final double start;
        private final float ticks;
        private float fired;
        // Where the locators of its animation were drawn, so an effect it fires never takes those of another animation
        private final Map<String, CapturedLocator> locators = new HashMap<>();

        private Fade(Entry entry, double start, float ticks, double seen) {
            this.entry = entry;
            this.start = start;
            this.ticks = ticks;
            this.fired = seen > entry.startTick() ? entry.elapsed(seen) : BEFORE_START;
        }

        public Entry entry() {
            return entry;
        }

        public double start() {
            return start;
        }

        public float fired() {
            return fired;
        }

        public void setFired(float fired) {
            this.fired = fired;
        }

        public void capture(String locator, CapturedLocator captured) {
            locators.put(locator, captured);
        }

        @Nullable
        public CapturedLocator locator(String locator) {
            return locators.get(locator);
        }

        private float blend(double now) {
            return ticks <= 0.0F ? 1.0F : (float) Math.min(1.0, Math.max(0.0, (now - start) / ticks));
        }
    }

    private final JasperAnimationLoader loader;
    private final List<Fade> fades = new ArrayList<>();

    public AnimationTrack(JasperAnimationLoader loader) {
        this.loader = loader;
        fades.add(new Fade(Entry.none(0.0), 0.0, 0.0F, 0.0));
    }
    
    public void push(Entry entry, double start, double seen) {
        add(entry, start, seen, false);
    }

    // Shown whole from its start, without a fade
    public void cut(Entry entry, double start, double seen) {
        add(entry, start, seen, true);
    }

    private void add(Entry entry, double start, double seen, boolean cut) {
        if (fades.size() > 1 && fades.getLast().start >= start) {
            fades.removeLast();
        }
        JasperAnimation incoming = entry.id() == null ? null : loader.get(entry.id());
        JasperAnimation leaving = animation(fades.size() - 1);
        float ticks = cut ? 0.0F : incoming != null ? incoming.blendTicks() : leaving != null ? leaving.blendTicks() : 0.0F;
        if (fades.size() >= MAX_FADES) {
            fades.removeFirst();
        }
        fades.add(new Fade(entry, start, ticks, seen));
    }

    // Drops the fades under the newest one that fully covers them; only once their effects fired
    public void prune(double now) {
        for (int i = fades.size() - 1; i > 0; i--) {
            if (fades.get(i).blend(now) >= 1.0F) {
                fades.subList(0, i).clear();
                return;
            }
        }
    }

    public Fade top() {
        return fades.getLast();
    }

    public Fade fade(int i) {
        return fades.get(i);
    }

    public int size() {
        return fades.size();
    }

    public float blend(int i, double now) {
        return i == 0 ? 1.0F : fades.get(i).blend(now);
    }

    public boolean isActive(double now) {
        float covered = 1.0F;
        for (int i = fades.size() - 1; i >= 0 && covered > 0.0F; i--) {
            float blend = blend(i, now);
            if (animation(i) != null && blend > 0.0F) {
                return true;
            }
            covered *= 1.0F - blend;
        }
        return false;
    }

    @Nullable
    public JasperAnimation animation(int i) {
        ResourceLocation id = fades.get(i).entry().id();
        return id == null ? null : loader.get(id);
    }

    @Nullable
    public JasperAnimation animation(int i, boolean firstPerson) {
        Entry entry = fades.get(i).entry();
        if (entry.view() == (firstPerson ? PlayView.THIRD_PERSON : PlayView.FIRST_PERSON)) {
            return null;
        }
        if (firstPerson && entry.firstPerson() != null) {
            JasperAnimation variant = loader.get(entry.firstPerson());
            if (variant != null) {
                return variant;
            }
        }
        return animation(i);
    }

    // The view comes from the is_first_person query of the context
    @Nullable
    public JasperAnimation evaluate(int i, double now, MolangContext context, AnimationPose pose) {
        pose.reset();
        JasperAnimation animation = animation(i, context.query(MolangQuery.IS_FIRST_PERSON) > 0.5F);
        if (animation != null) {
            BoneSampler.evaluate(animation, fades.get(i).entry().seconds(now, animation), context, pose);
        }
        return animation;
    }
}
