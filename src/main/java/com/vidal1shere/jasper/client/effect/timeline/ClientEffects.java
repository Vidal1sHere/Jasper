package com.vidal1shere.jasper.client.effect.timeline;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import com.vidal1shere.jasper.client.molang.MolangQuery;
import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.molang.BuiltinQueries;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.registry.ClientAttachments;
import com.vidal1shere.jasper.client.animation.AnimationTrack;
import com.vidal1shere.jasper.client.animation.JasperAnimation;
import com.vidal1shere.jasper.client.data.CapturedLocator;
import com.vidal1shere.jasper.client.data.ClientAnimationData;
import com.vidal1shere.jasper.client.data.EffectData;
import com.vidal1shere.jasper.client.data.LayerState;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import com.vidal1shere.jasper.client.molang.QuerySource;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.LayerKey;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class ClientEffects {
    // The effects that outlive their entity
    private static final List<EffectHandle> DETACHED = new ArrayList<>();
    private static final List<Runnable> CLEARS = new CopyOnWriteArrayList<>();

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        long now = minecraft.level.getGameTime();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            EffectData waiting = entity.getExistingDataOrNull(ClientAttachments.EFFECTS);
            if (waiting != null) {
                waiting.pending().removeIf(pending -> settle(entity, pending, now));
            }
            ClientAnimationData layers = entity.getExistingDataOrNull(ClientAttachments.ANIMATIONS);
            if (layers != null) {
                boolean firstPerson = ClientView.isFirstPerson(entity);
                layers.forEach((key, track) -> fire(entity, key, track, firstPerson, now));
            }
            EffectData effects = entity.getExistingDataOrNull(ClientAttachments.EFFECTS);
            if (effects != null) {
                effects.running().removeIf(handle -> !handle.tick(now, layers));
            }
        }
        DETACHED.removeIf(handle -> !handle.tick(now, null));
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()) {
            return;
        }
        EffectData effects = event.getEntity().getExistingDataOrNull(ClientAttachments.EFFECTS);
        if (effects == null) {
            return;
        }
        for (EffectHandle handle : effects.running()) {
            handle.end();
            if (!handle.ended()) {
                DETACHED.add(handle);
            }
        }
        effects.running().clear();
        effects.pending().clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        DETACHED.forEach(EffectHandle::discard);
        DETACHED.clear();
        CLEARS.forEach(Runnable::run);
    }

    // The effect managers keep state of the level they draw in, dropped when the client leaves it
    public static void clearOnLogout(Runnable clear) {
        CLEARS.add(clear);
    }

    // An entry of EffectJson.parseEntry started on an entity outside any animation; the position stands in without a captured locator, the queries add molang values of the caller
    @Nullable
    public static EffectHandle play(Entity entity, AnimationTarget target, EffectEntry entry, Supplier<Vec3> position, @Nullable QuerySource queries) {
        return play(entity, target, target.hand(), entry, 0.0F, null, null, entry.until(), position, queries);
    }

    // The one way an effect starts, from a keyframe (key and the fade that fired it) or from outside
    @Nullable
    private static EffectHandle play(Entity entity, AnimationTarget target, InteractionHand hand, EffectEntry effect, float at, @Nullable LayerKey key, @Nullable AnimationTrack.Fade fade,
                                     Until until, Supplier<Vec3> position, @Nullable QuerySource queries) {
        EffectContext context = new EffectContext(entity, target, effect.locator(), effect.follow(), effect.persist(), effect.until().bound(), position, fade,
                molang(entity, hand, at, queries));
        PlayingEffect instance = effect.effect().start(context);
        if (instance == null) {
            return null;
        }
        EffectHandle handle = new EffectHandle(instance, context, key, fade, entity.level().getGameTime(), until, effect.persist());
        entity.getData(ClientAttachments.EFFECTS).running().add(handle);
        return handle;
    }

    // Each fade fires the keyframes of the time it was on top, then the fades its successors cover are dropped
    private static void fire(Entity entity, LayerKey key, LayerState layer, boolean firstPerson, long now) {
        layer.advance(now);
        AnimationTrack track = layer.track();
        double time = layer.time(now);
        for (int i = 0; i < track.size(); i++) {
            AnimationTrack.Fade fade = track.fade(i);
            double until = i + 1 < track.size() ? Math.min(time, track.fade(i + 1).start()) : time;
            float to = fade.entry().elapsed(until);
            if (to > fade.fired()) {
                fire(entity, key, layer.hand(), fade, track.animation(i, firstPerson), firstPerson, fade.fired(), to, now);
                fade.setFired(to);
            }
        }
        track.prune(time);
    }

    // Effects start in the client tick, so the queries read the state of the tick
    private static MolangContext molang(Entity entity, InteractionHand hand, float at, @Nullable QuerySource queries) {
        MolangContext context = new MolangContext();
        if (entity instanceof LivingEntity living) {
            BuiltinQueries.fill(context, living, hand, 1.0F);
            if (queries != null) {
                queries.fill(context, living, hand, 1.0F);
            }
        }
        context.set(MolangQuery.ANIM_TIME, at);
        return context;
    }

    // The view picks the animation and where its effects show, so both read the same first person
    private static void fire(Entity entity, LayerKey key, InteractionHand hand, AnimationTrack.Fade fade, @Nullable JasperAnimation animation, boolean firstPerson, float from, float to,
                             long now) {
        if (animation == null || animation.effects().isEmpty()) {
            return;
        }
        animation.effects().fire(from, to, animation.length(), fade.entry().cycles(animation), (effect, at) -> {
            if (visible(firstPerson, key.target(), effect)) {
                Until until = effect.until().shifted(at - effect.time());
                PendingEffect pending = new PendingEffect(key, fade, hand, effect, at, until, locatedOnly(firstPerson, key.target(), effect), now);
                if (!settle(entity, pending, now)) {
                    entity.getData(ClientAttachments.EFFECTS).pending().add(pending);
                }
            }
        });
    }

    // Starts once a render of its animation drew its locators; past that wait it starts at the entity, or not at all where it would show only there
    private static boolean settle(Entity entity, PendingEffect pending, long now) {
        if (!located(pending.fade(), pending.effect(), now)) {
            if (now - pending.fired() < EffectContext.FRESH_TICKS) {
                return false;
            }
            if (pending.locatedOnly()) {
                return true;
            }
        }
        play(entity, pending.key().target(), pending.hand(), pending.effect(), pending.at(), pending.key(), pending.fade(), pending.until(), entity::position, null);
        return true;
    }

    private static boolean located(AnimationTrack.Fade fade, EffectEntry effect, long now) {
        if (effect.locator() != null && !located(fade, effect.locator(), now)) {
            return false;
        }
        for (String locator : effect.effect().locators()) {
            if (!located(fade, locator, now)) {
                return false;
            }
        }
        return true;
    }

    private static boolean located(AnimationTrack.Fade fade, String locator, long now) {
        CapturedLocator captured = fade.locator(locator);
        return captured != null && captured.tick() >= now - EffectContext.FRESH_TICKS;
    }

    // Armor is seen like the model, except on the first person arm
    private static boolean visible(boolean firstPerson, AnimationTarget target, EffectEntry effect) {
        if (!effect.effect().visual()) {
            return true;
        }
        if (target == AnimationTarget.MODEL) {
            return !firstPerson;
        }
        return !locatedOnly(firstPerson, target, effect) || effect.locator() != null || !effect.effect().locators().isEmpty();
    }

    // Hands outside first person and armor in first person show only at their locators: 3D item parts, the first person armor arm; elsewhere they would land at the feet
    private static boolean locatedOnly(boolean firstPerson, AnimationTarget target, EffectEntry effect) {
        return effect.effect().visual() && (target.isHand() ? !firstPerson && effect.effect().placed() : target != AnimationTarget.MODEL && firstPerson);
    }
}
