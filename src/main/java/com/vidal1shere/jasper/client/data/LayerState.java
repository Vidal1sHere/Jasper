package com.vidal1shere.jasper.client.data;

import com.vidal1shere.jasper.client.animation.AnimationTrack;
import com.vidal1shere.jasper.client.animation.JasperAnimation;
import com.vidal1shere.jasper.client.loading.JasperAnimationLoader;
import com.vidal1shere.jasper.data.AnimationClock;
import com.vidal1shere.jasper.layer.PlayOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Supplier;

// The one place that decides what a track shows: a play over the driver pick, until it ends or stops. Callers pass level ticks, the track keeps the entity clock
@OnlyIn(Dist.CLIENT)
public final class LayerState {
    // A play this client learns about later than this was joined (a relog, a new tracking), so it is seen from when it arrived
    private static final double JOIN_TICKS = 10.0;

    private final JasperAnimationLoader loader;
    private final Supplier<AnimationClock> clock;
    private final AnimationTrack track;
    private InteractionHand hand = InteractionHand.MAIN_HAND;
    // What the target held when the play started, like PlayingAnimation.item on the server
    private Item item = Items.AIR;
    @Nullable
    private AnimationTrack.Entry played;
    @Nullable
    private AnimationTrack.Entry driven;

    public LayerState(JasperAnimationLoader loader, Supplier<AnimationClock> clock) {
        this.loader = loader;
        this.clock = clock;
        this.track = new AnimationTrack(loader);
    }

    public void play(ResourceLocation animation, double startTick, PlayOptions options, Item item, double now) {
        double start = time(startTick);
        double time = time(now);
        advanceTo(time);
        hand = options.hand();
        this.item = item;
        played = AnimationTrack.Entry.of(animation, start, options);
        track.push(played, start, time - start > JOIN_TICKS ? time : start);
    }

    public void stop(double tick) {
        double time = time(tick);
        advanceTo(time);
        if (played != null) {
            played = null;
            track.push(fallback(time), time, time);
        }
    }

    /*
     * The driver keeps running under a play, so its pick shows again where it is when the play ends.
     * A paused entity keeps its picks; a track without one (a client that met the entity paused) takes it whole at once.
     */
    public void drive(@Nullable ResourceLocation pick, double now) {
        AnimationClock current = clock.get();
        double time = current.time(now);
        advanceTo(time);
        if (Objects.equals(pick, driven == null ? null : driven.id()) || current.paused() && driven != null) {
            return;
        }
        driven = pick == null ? null : AnimationTrack.Entry.of(pick, phase(pick, time), PlayOptions.DEFAULT);
        if (played == null) {
            if (current.paused()) {
                track.cut(fallback(time), time, time);
            } else {
                track.push(fallback(time), time, time);
            }
        }
    }

    // Pushes the ends of play once animations at the tick they happen, so it does not matter who calls it or when
    public void advance(double now) {
        advanceTo(time(now));
    }

    public double time(double tick) {
        return clock.get().time(tick);
    }

    private void advanceTo(double time) {
        AnimationTrack.Entry shown = track.top().entry();
        double end = end(shown);
        while (end <= time) {
            if (shown == played) {
                played = null;
            }
            shown = fallback(end);
            track.push(shown, end, end);
            end = end(shown);
        }
    }

    // The same check as ServerAnimations, for the plays this client started itself
    public void endOnItemChange(Item held, double now) {
        if (held != item && isPlaying(now)) {
            stop(now);
        }
    }

    public boolean isPlaying(double now) {
        advance(now);
        return played != null;
    }

    // Some animation still shows, a play, a driven one or one fading out
    public boolean isShown(double now) {
        double time = time(now);
        advanceTo(time);
        return track.isActive(time);
    }

    public AnimationTrack track() {
        return track;
    }

    public InteractionHand hand() {
        return hand;
    }

    // A looping pick starts on the cycle of the entity clock, so every client and every reload shows the same frame
    private double phase(ResourceLocation pick, double time) {
        JasperAnimation animation = loader.get(pick);
        if (animation == null || animation.loop() != JasperAnimation.LoopType.LOOP || animation.length() <= 0.0F) {
            return time;
        }
        double cycle = animation.length() * 20.0;
        double into = time % cycle;
        return time - (into < 0.0 ? into + cycle : into);
    }

    private AnimationTrack.Entry fallback(double tick) {
        return driven != null && end(driven) > tick ? driven : AnimationTrack.Entry.none(tick);
    }

    // An animation that is not loaded ends at once, so the driver shows
    private double end(AnimationTrack.Entry entry) {
        if (entry.id() == null) {
            return Double.POSITIVE_INFINITY;
        }
        JasperAnimation animation = loader.get(entry.id());
        return animation == null ? entry.startTick() : entry.end(animation);
    }
}
