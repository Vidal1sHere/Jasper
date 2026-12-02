package com.vidal1shere.jasper.client.animation.locator;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.animation.AnimationTrack;
import com.vidal1shere.jasper.client.registry.ClientAttachments;
import com.vidal1shere.jasper.client.animation.JasperAnimation;
import com.vidal1shere.jasper.client.animation.TrackFrame;
import com.vidal1shere.jasper.client.animation.pose.BonePose;
import com.vidal1shere.jasper.client.data.CapturedLocator;
import com.vidal1shere.jasper.client.data.LocatorData;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;

// Positions are taken from the matrices a render pass is drawing with, which are relative to the camera in world axes, the first person hands included
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class LocatorCapture {
    private static final BonePose POSE = new BonePose();
    private static final Vector3f POINT = new Vector3f();

    // Entities also render outside of the world, like the player in the inventory screen
    private static boolean inLevel;
    private static long renderFrame;

    public static long renderFrame() {
        return renderFrame;
    }

    public static boolean inLevel() {
        return inLevel;
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            inLevel = true;
            renderFrame++;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            inLevel = false;
        }
    }

    public static void capture(Entity entity, AnimationTarget target, List<TrackFrame> frames, int count, Function<String, Matrix4fc> parents, UnaryOperator<String> counterpart, float unit) {
        if (target == AnimationTarget.MODEL && !inLevel) {
            return;
        }
        LocatorData data = null;
        Vec3 camera = ClientView.camera();
        long tick = entity.level().getGameTime();
        // Oldest first, so the newest animation holds a name for the effects that look it up without one
        for (int f = 0; f < count; f++) {
            TrackFrame frame = frames.get(f);
            for (int i = 0; i < frame.size(); i++) {
                JasperAnimation animation = frame.animation(i);
                if (animation == null) {
                    continue;
                }
                for (String name : animation.locators().keySet()) {
                    data = store(entity, target, frame.fade(i), name, matrix(name, animation.locators(), frame.mirrored(), frames, count, parents, counterpart, unit), camera, tick, data);
                }
                for (String bone : animation.boneLocators()) {
                    data = store(entity, target, frame.fade(i), bone, bone(frame.mirrored() ? counterpart.apply(bone) : bone, parents), camera, tick, data);
                }
            }
        }
    }

    // Returns the locator data, fetched the first time a locator is stored
    @Nullable
    private static LocatorData store(Entity entity, AnimationTarget target, AnimationTrack.Fade fade, String name, @Nullable Matrix4f matrix, Vec3 camera, long tick, @Nullable LocatorData data) {
        if (matrix == null) {
            return data;
        }
        matrix.transformPosition(POINT.zero());
        CapturedLocator captured = new CapturedLocator(camera.add(POINT.x, POINT.y, POINT.z), tick, renderFrame);
        fade.capture(name, captured);
        LocatorData stored = data != null ? data : entity.getData(ClientAttachments.LOCATORS);
        stored.put(target, name, captured);
        return stored;
    }

    @Nullable
    private static Matrix4f bone(String bone, Function<String, Matrix4fc> parents) {
        Matrix4fc base = parents.apply(bone);
        return base == null ? null : new Matrix4f(base);
    }

    public static Matrix4f part(Matrix4fc base, ModelPart part) {
        return new Matrix4f(base).translate(part.x / 16.0F, part.y / 16.0F, part.z / 16.0F).rotateZYX(part.zRot, part.yRot, part.xRot).scale(part.xScale, part.yScale, part.zScale);
    }

    @Nullable
    private static Matrix4f matrix(String name, Map<String, Locator> locators, boolean mirrored, List<TrackFrame> frames, int count, Function<String, Matrix4fc> parents, UnaryOperator<String> counterpart, float unit) {
        Locator locator = locators.get(name);
        Matrix4f matrix = locators.containsKey(locator.parent())
                ? matrix(locator.parent(), locators, mirrored, frames, count, parents, counterpart, unit)
                : bone(mirrored ? counterpart.apply(locator.parent()) : locator.parent(), parents);
        if (matrix == null) {
            return null;
        }
        PartPose rest = locator.rest(mirrored);
        POSE.reset();
        POSE.position.set(rest.x, rest.y, rest.z);
        for (int f = 0; f < count; f++) {
            frames.get(f).resolve(name, POSE, rest);
        }
        return matrix.translate(POSE.position.x * unit, POSE.position.y * unit, POSE.position.z * unit)
                .rotateZYX(POSE.rotation.z, POSE.rotation.y, POSE.rotation.x)
                .scale(POSE.scale.x, POSE.scale.y, POSE.scale.z);
    }
}
