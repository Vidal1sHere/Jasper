package com.vidal1shere.jasper;

import com.vidal1shere.jasper.data.AnimationClock;
import com.vidal1shere.jasper.data.AnimationData;
import com.vidal1shere.jasper.data.PlayingAnimation;
import com.vidal1shere.jasper.data.SavedAnimation;
import com.vidal1shere.jasper.data.SavedAnimationData;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.EndCondition;
import com.vidal1shere.jasper.layer.JasperLayers;
import com.vidal1shere.jasper.layer.Layer;
import com.vidal1shere.jasper.layer.LayerKey;
import com.vidal1shere.jasper.layer.PlayOptions;
import com.vidal1shere.jasper.network.JasperNetwork;
import com.vidal1shere.jasper.registry.JasperAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@EventBusSubscriber(modid = Jasper.MOD_ID)
public final class ServerAnimations {
    // Returns the start tick in the time of the entity clock, the one stop takes
    public static long play(LivingEntity entity, Layer layer, AnimationTarget target, ResourceLocation animation, PlayOptions options) {
        AnimationClock clock = AnimationClock.of(entity);
        long now = clock.time(entity.level().getGameTime());
        if (layer.policy().persistent() || clock.paused()) {
            entity.setData(JasperAttachments.SAVED_ANIMATIONS, entity.getData(JasperAttachments.SAVED_ANIMATIONS)
                    .with(new SavedAnimation(target, layer.id(), animation, now, options)));
        }
        start(entity, new LayerKey(target, layer), animation, now, options);
        return now;
    }

    // Every animation of the entity stands still, on every client and through saves, until resume; what plays meanwhile is saved too
    public static void pause(LivingEntity entity) {
        AnimationClock clock = AnimationClock.of(entity);
        if (entity.level().isClientSide() || clock.paused()) {
            return;
        }
        entity.setData(JasperAttachments.CLOCK, clock.pause(entity.level().getGameTime()));
        AnimationData tracks = entity.getExistingDataOrNull(JasperAttachments.ANIMATIONS);
        if (tracks != null) {
            SavedAnimationData saved = entity.getData(JasperAttachments.SAVED_ANIMATIONS);
            for (PlayingAnimation playing : tracks.playing().values()) {
                LayerKey key = playing.key();
                saved = saved.with(new SavedAnimation(key.target(), key.layer().id(), playing.animation(), playing.startTick(), playing.options()));
            }
            entity.setData(JasperAttachments.SAVED_ANIMATIONS, saved);
        }
    }

    // The animations go on from where they stood
    public static void resume(LivingEntity entity) {
        AnimationClock clock = AnimationClock.of(entity);
        if (entity.level().isClientSide() || !clock.paused()) {
            return;
        }
        entity.setData(JasperAttachments.CLOCK, clock.resume(entity.level().getGameTime()));
        if (entity.hasData(JasperAttachments.SAVED_ANIMATIONS)) {
            entity.setData(JasperAttachments.SAVED_ANIMATIONS, entity.getData(JasperAttachments.SAVED_ANIMATIONS).only(ServerAnimations::persistent));
        }
    }

    public static boolean isPaused(LivingEntity entity) {
        return AnimationClock.of(entity).paused();
    }

    private static boolean persistent(SavedAnimation saved) {
        Layer layer = JasperLayers.get(saved.layer());
        return layer != null && layer.policy().persistent();
    }

    public static void stop(LivingEntity entity, Layer layer, AnimationTarget target) {
        PlayingAnimation playing = playing(entity, new LayerKey(target, layer));
        if (playing != null) {
            end(entity, playing);
        }
    }

    // Only stops it if the animation that started at that tick (the one play returned) is still the one playing
    public static void stop(LivingEntity entity, Layer layer, AnimationTarget target, long startTick) {
        PlayingAnimation playing = playing(entity, new LayerKey(target, layer));
        if (playing != null && playing.startTick() == startTick) {
            end(entity, playing);
        }
    }

    @Nullable
    private static PlayingAnimation playing(LivingEntity entity, LayerKey key) {
        AnimationData tracks = entity.getExistingDataOrNull(JasperAttachments.ANIMATIONS);
        return tracks == null ? null : tracks.playing().get(key);
    }

    private static void end(LivingEntity entity, PlayingAnimation playing) {
        LayerKey key = playing.key();
        if (entity.hasData(JasperAttachments.SAVED_ANIMATIONS)) {
            entity.setData(JasperAttachments.SAVED_ANIMATIONS, entity.getData(JasperAttachments.SAVED_ANIMATIONS).without(key.target(), key.layer().id()));
        }
        AnimationData tracks = entity.getData(JasperAttachments.ANIMATIONS);
        tracks.playing().remove(key);
        JasperNetwork.sendStop(entity, playing);
        if (tracks.playing().isEmpty()) {
            entity.removeData(JasperAttachments.ANIMATIONS);
        }
    }

    public static void stopAll(LivingEntity entity) {
        entity.removeData(JasperAttachments.SAVED_ANIMATIONS);
        AnimationData tracks = entity.removeData(JasperAttachments.ANIMATIONS);
        if (tracks != null) {
            tracks.playing().values().forEach(playing -> JasperNetwork.sendStop(entity, playing));
        }
    }

    private static void start(LivingEntity entity, LayerKey key, ResourceLocation animation, long startTick, PlayOptions options) {
        Item item = key.endsOnItemChange() ? key.target().item(entity, options.hand()) : Items.AIR;
        PlayingAnimation playing = new PlayingAnimation(key, animation, startTick, options, item);
        entity.getData(JasperAttachments.ANIMATIONS).playing().put(key, playing);
        JasperNetwork.sendAnimation(entity, playing);
    }

    private static void end(LivingEntity entity, EndCondition condition) {
        AnimationData tracks = entity.getExistingDataOrNull(JasperAttachments.ANIMATIONS);
        if (tracks != null) {
            for (PlayingAnimation playing : List.copyOf(tracks.playing().values())) {
                if (playing.key().layer().policy().endsOn(condition)) {
                    stop(entity, playing.key().layer(), playing.key().target());
                }
            }
        }
    }

    private static void restore(LivingEntity entity) {
        if (!entity.hasData(JasperAttachments.SAVED_ANIMATIONS)) {
            return;
        }
        for (SavedAnimation saved : entity.getData(JasperAttachments.SAVED_ANIMATIONS).animations()) {
            Layer layer = JasperLayers.get(saved.layer());
            if (layer != null) {
                start(entity, new LayerKey(saved.target(), layer), saved.animation(), saved.startTick(), saved.options());
            }
        }
    }

    private static void resend(LivingEntity entity) {
        AnimationData tracks = entity.getExistingDataOrNull(JasperAttachments.ANIMATIONS);
        if (tracks != null) {
            tracks.playing().values().forEach(playing -> JasperNetwork.sendAnimation(entity, playing));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        AnimationData tracks = entity.getExistingDataOrNull(JasperAttachments.ANIMATIONS);
        if (tracks == null) {
            return;
        }
        for (PlayingAnimation playing : List.copyOf(tracks.playing().values())) {
            if (playing.key().endsOnItemChange() && playing.key().target().item(entity, playing.options().hand()) != playing.item()) {
                stop(entity, playing.key().layer(), playing.key().target());
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer watcher) || !(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        AnimationData tracks = target.getExistingDataOrNull(JasperAttachments.ANIMATIONS);
        if (tracks != null) {
            tracks.playing().values().forEach(playing -> JasperNetwork.sendAnimationTo(watcher, target, playing));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            end(event.getEntity(), EndCondition.DEATH);
        }
    }

    // Players come back through their own events below, once their client knows them
    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity entity && !(entity instanceof ServerPlayer)) {
            restore(entity);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            restore(player);
        }
    }

    // The clock comes through death so saved plays keep their time, but a pause does not
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            resume(player);
            restore(player);
        }
    }

    // The client builds a new player, so whatever is still playing is sent again
    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            end(player, EndCondition.DIMENSION_CHANGE);
            resend(player);
        }
    }
}
