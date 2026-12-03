package com.vidal1shere.jasper.client.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.animation.pose.RestPose;
import com.vidal1shere.jasper.client.registry.ClientAttachments;
import com.vidal1shere.jasper.client.animation.BlendMode;
import com.vidal1shere.jasper.client.animation.JasperAnimation;
import com.vidal1shere.jasper.client.animation.LayerFrames;
import com.vidal1shere.jasper.client.animation.TrackFrame;
import com.vidal1shere.jasper.client.animation.locator.LocatorCapture;
import com.vidal1shere.jasper.client.animation.pose.BonePose;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.data.ClientAnimationData;
import com.vidal1shere.jasper.client.data.LayerState;
import com.vidal1shere.jasper.client.molang.MolangQuery;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.Layer;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

@OnlyIn(Dist.CLIENT)
public final class ItemAdapter {
    public static final String BONE = "item";
    private static final Set<String> NOT_PARTS = Set.of(BONE);
    private static final float PIXEL = 1.0F / 16.0F;

    private static final Vector3f PIVOT = new Vector3f();
    private static final ItemTransform RESOLVED = new ItemTransform();
    private static final ItemTransform BELOW = new ItemTransform();
    private static final ItemTransform LAYER = new ItemTransform();
    private static final ItemTransform ANIMATED = new ItemTransform();
    private static final List<Predicate<LivingEntity>> SUPPRESSORS = new CopyOnWriteArrayList<>();
    // The item has no counterpart bone, so a mirrored frame only flips the poses
    private static final LayerFrames FRAMES = new LayerFrames(new String[0][]);

    public static void suppressWhen(Predicate<LivingEntity> suppressor) {
        SUPPRESSORS.add(suppressor);
    }

    public static boolean isActive(LivingEntity entity, InteractionHand hand, Layer layer, float partialTick) {
        ClientAnimationData data = entity.getExistingDataOrNull(ClientAttachments.ANIMATIONS);
        if (data == null || isSuppressed(entity)) {
            return false;
        }
        return isActive(data.existing(AnimationTarget.of(hand), layer), ClientView.now(entity.level(), partialTick));
    }

    public static void apply(LivingEntity entity, InteractionHand hand, PoseStack poseStack, float partialTick) {
        if (evaluate(entity, hand, true, partialTick) == 0) {
            return;
        }
        RESOLVED.reset();
        for (int f = 0; f < FRAMES.size(); f++) {
            resolve(FRAMES.frame(f));
        }
        RESOLVED.applyTo(poseStack);
        if (FRAMES.hasLocators()) {
            Matrix4f item = new Matrix4f(poseStack.last().pose());
            LocatorCapture.capture(entity, AnimationTarget.of(hand), FRAMES.frames(), FRAMES.size(), bone -> bone.equals(BONE) ? item : null, UnaryOperator.identity(), PIXEL);
        }
    }

    public static void applyParts(LivingEntity entity, InteractionHand hand, PartLookup parts, Function<String, ModelPart> bones, boolean firstPersonView, PoseStack poseStack, float partialTick) {
        if (evaluate(entity, hand, firstPersonView, partialTick) == 0) {
            return;
        }
        FRAMES.pose(entity, AnimationTarget.of(hand), parts, bones, RestPose.INITIAL, NOT_PARTS, firstPersonView, poseStack);
    }

    private static int evaluate(LivingEntity entity, InteractionHand hand, boolean firstPersonView, float partialTick) {
        if (firstPersonView && isSuppressed(entity)) {
            return 0;
        }
        // From the display context, since the camera is wrong for the player drawn in the inventory screen
        return FRAMES.evaluate(entity, AnimationTarget.of(hand), hand, partialTick, (context, holder, layerHand, tick) -> context.set(MolangQuery.IS_FIRST_PERSON, firstPersonView));
    }

    private static boolean isActive(@Nullable LayerState track, double now) {
        if (track == null) {
            return false;
        }
        track.advance(now);
        return track.track().isActive(now);
    }

    // Each layer starts from what the layers below left, like the parts; its fades then blend
    private static void resolve(TrackFrame frame) {
        BELOW.set(RESOLVED);
        for (int i = 0; i < frame.size(); i++) {
            transform(frame, i, i == 0 ? RESOLVED : LAYER);
            if (i > 0) {
                RESOLVED.lerp(LAYER, frame.blend(i));
            }
        }
    }

    private static boolean isSuppressed(LivingEntity entity) {
        for (Predicate<LivingEntity> suppressor : SUPPRESSORS) {
            if (suppressor.test(entity)) {
                return true;
            }
        }
        return false;
    }

    // A replace fade drops the layers below, an additive one goes on top of them, one that does not key the item leaves them
    private static void transform(TrackFrame frame, int index, ItemTransform out) {
        JasperAnimation animation = frame.animation(index);
        BonePose pose = frame.pose(index, BONE);
        if (animation == null || !pose.isAnimated()) {
            out.set(BELOW);
            return;
        }
        PIVOT.set(animation.pivot());
        if (frame.mirrored()) {
            PIVOT.x = -PIVOT.x;
        }
        if (animation.mode(BONE) == BlendMode.REPLACE) {
            out.set(pose, PIVOT);
        } else {
            ANIMATED.set(pose, PIVOT);
            out.set(BELOW);
            out.then(ANIMATED);
        }
    }
}
