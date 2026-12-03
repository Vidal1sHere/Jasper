package com.vidal1shere.jasper.client.data;

import com.vidal1shere.jasper.client.animation.AnimationTrack;
import com.vidal1shere.jasper.client.animation.JasperAnimation;
import com.vidal1shere.jasper.client.loading.JasperAnimationLoader;
import com.vidal1shere.jasper.layer.PlayOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

// The one place that decides what a track shows: a play over the driver pick, until it ends or stops
@OnlyIn(Dist.CLIENT)
public final class LayerState {
    // A play this client learns about later than this was joined (a relog, a new tracking), so it is seen from when it arrived
    private static final double JOIN_TICKS = 10.0;

    private final JasperAnimationLoader loader;
    private final AnimationTrack track;
    private InteractionHand hand = InteractionHand.MAIN_HAND;
    // What the target held when the play started, like PlayingAnimation.item on the server
    private Item item = Items.AIR;
    @Nullable
    private AnimationTrack.Entry played;
    @Nullable
    private AnimationTrack.Entry driven;

    public LayerState(JasperAnimationLoader loader) {
        this.loader = loader;
        this.track = new AnimationTrack(loader);
    }

    public void play(ResourceLocation animation, double startTick, PlayOptions options, Item item, double now) {
        advance(now);
        hand = options.hand();
        this.item = item;
        played = AnimationTrack.Entry.of(animation, startTick, options);
        track.push(played, startTick, now - startTick > JOIN_TICKS ? now : startTick);
    }

    public void stop(double tick) {
        advance(tick);
        if (played != null) {
            played = null;
            track.push(fallback(tick), tick, tick);
        }
    }

    // The driver keeps running under a play, so its pick shows again where it is when the play ends
    public void drive(@Nullable ResourceLocation pick, double now) {
        advance(now);
        if (Objects.equals(pick, driven == null ? null : driven.id())) {
            return;
        }
        driven = pick == null ? null : AnimationTrack.Entry.of(pick, now, PlayOptions.DEFAULT);
        if (played == null) {
            track.push(fallback(now), now, now);
        }
    }

    // Pushes the ends of play once animations at the tick they happen, so it does not matter who calls it or when
    public void advance(double now) {
        AnimationTrack.Entry shown = track.top().entry();
        double end = end(shown);
        while (end <= now) {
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
        advance(now);
        return track.isActive(now);
    }

    public AnimationTrack track() {
        return track;
    }

    public InteractionHand hand() {
        return hand;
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
