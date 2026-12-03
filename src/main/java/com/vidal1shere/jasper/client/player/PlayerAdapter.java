package com.vidal1shere.jasper.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.animation.LayerFrames;
import com.vidal1shere.jasper.client.animation.TrackFrame;
import com.vidal1shere.jasper.client.animation.locator.LocatorCapture;
import com.vidal1shere.jasper.client.animation.pose.BonePose;
import com.vidal1shere.jasper.client.animation.pose.PartPoses;
import com.vidal1shere.jasper.client.molang.BuiltinQueries;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.Layer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class PlayerAdapter {
    private static final float MODEL_UNIT = 1.0F / 16.0F;
    // Animations are written for the right arm and mirrored when the hand is on the left one
    private static final LayerFrames FRAMES = new LayerFrames(PlayerBones.PAIRS);
    private static final BonePose VIRTUAL = new BonePose();

    /*
     * The player LivingEntityRenderer.render is drawing with animations, from prepare to finish. Its model, layers and item
     * renders get no render of their own, so they read the frames of this render through it.
     */
    @Nullable
    private static Entity animating;

    // The world rotation is the pose at the start of the render, before the renderer turns it to the body
    public static void prepare(LivingEntity entity, float partialTick, Matrix3f world, PoseStack poseStack) {
        Matrix3f model = new Matrix3f(poseStack.last().normal());
        int size = FRAMES.evaluate(entity, AnimationTarget.MODEL, null, partialTick, (context, player, hand, tick) -> BuiltinQueries.fillLook(context, player, tick, world, model));
        animating = size > 0 ? entity : null;
    }

    public static void finish() {
        animating = null;
    }

    public static boolean isAnimating(Entity entity) {
        return animating == entity;
    }

    public static boolean isAnimating(Entity entity, Layer layer) {
        return animating == entity && FRAMES.contains(layer);
    }

    public static void applyRoot(PoseStack poseStack) {
        transform(poseStack, PlayerBones.ROOT, PlayerBones.ROOT_PIVOT);
    }

    public static void applyItem(HumanoidArm arm, PoseStack poseStack) {
        boolean right = arm == HumanoidArm.RIGHT;
        String bone = right ? PlayerBones.RIGHT_ITEM : PlayerBones.LEFT_ITEM;
        Vector3f pivot = right ? PlayerBones.RIGHT_ITEM_PIVOT : PlayerBones.LEFT_ITEM_PIVOT;
        transform(poseStack, bone, pivot);
    }

    // The virtual bones resolve layer over layer like the parts, from no transform, and move the pose stack once
    private static void transform(PoseStack poseStack, String bone, Vector3f pivot) {
        VIRTUAL.reset();
        for (int i = 0; i < FRAMES.size(); i++) {
            FRAMES.frame(i).resolve(bone, VIRTUAL, PartPose.ZERO);
        }
        PartPoses.transform(poseStack, VIRTUAL, pivot);
    }

    public static void captureModelLocators(LivingEntity entity, PlayerModel<?> model, PoseStack poseStack) {
        Matrix4f root = new Matrix4f(poseStack.last().pose());
        LocatorCapture.capture(entity, AnimationTarget.MODEL, FRAMES.frames(), FRAMES.size(), bone -> {
            if (bone.equals(PlayerBones.ROOT)) {
                return root;
            }
            ModelPart part = PlayerBones.part(model, bone);
            return part == null ? null : LocatorCapture.part(root, part);
        }, PlayerBones::counterpart, MODEL_UNIT);
    }

    public static void captureItemLocators(LivingEntity entity, HumanoidArm arm, PoseStack poseStack) {
        String bone = arm == HumanoidArm.RIGHT ? PlayerBones.RIGHT_ITEM : PlayerBones.LEFT_ITEM;
        Matrix4f item = new Matrix4f(poseStack.last().pose());
        LocatorCapture.capture(entity, AnimationTarget.MODEL, FRAMES.frames(), FRAMES.size(), name -> name.equals(bone) ? item : null, PlayerBones::counterpart, MODEL_UNIT);
    }
    
    public static void applyModel(PlayerModel<?> model) {
        PartPose[] rests = new PartPose[PlayerBones.PARTS.size()];
        for (int b = 0; b < rests.length; b++) {
            ModelPart part = PlayerBones.part(model, PlayerBones.PARTS.get(b));
            PartPose initial = part.getInitialPose();
            rests[b] = PartPose.offsetAndRotation(part.x, part.y, part.z, initial.xRot, initial.yRot, initial.zRot);
        }
        for (int i = 0; i < FRAMES.size(); i++) {
            TrackFrame frame = FRAMES.frame(i);
            for (int b = 0; b < rests.length; b++) {
                String bone = PlayerBones.PARTS.get(b);
                frame.apply(bone, PlayerBones.part(model, bone), PlayerBones.overlay(model, bone), rests[b]);
            }
        }
    }
}
