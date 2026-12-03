package com.vidal1shere.jasper.client.animation.pose;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.animation.BlendMode;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class PartPoses {
    private static final Quaternionf ROTATION = new Quaternionf();

    public static void read(ModelPart part, BonePose out) {
        out.reset();
        out.position.set(part.x, part.y, part.z);
        out.rotation.set(part.xRot, part.yRot, part.zRot);
        out.scale.set(part.xScale, part.yScale, part.zScale);
    }

    public static void write(BonePose pose, ModelPart part) {
        part.x = pose.position.x;
        part.y = pose.position.y;
        part.z = pose.position.z;
        part.xRot = pose.rotation.x;
        part.yRot = pose.rotation.y;
        part.zRot = pose.rotation.z;
        part.xScale = pose.scale.x;
        part.yScale = pose.scale.y;
        part.zScale = pose.scale.z;
    }

    /*
     * Replace drops the whole current pose of the bone, its unanimated channels included, and starts from the rest pose; additive starts from the current one.
     * An animation that does not key the bone leaves it as it is.
     */
    public static void resolve(BonePose current, PartPose initial, BonePose pose, BlendMode mode, BonePose out) {
        if (!pose.isAnimated()) {
            out.set(current);
            return;
        }
        if (mode == BlendMode.REPLACE) {
            out.position.set(initial.x, initial.y, initial.z);
            out.rotation.set(initial.xRot, initial.yRot, initial.zRot);
            out.scale.set(1.0F, 1.0F, 1.0F);
            out.hasPosition = false;
            out.hasRotation = false;
            out.hasScale = false;
        } else {
            out.set(current);
        }
        if (pose.hasPosition) {
            out.position.add(pose.position);
            out.hasPosition = true;
        }
        if (pose.hasRotation) {
            out.rotation.add(pose.rotation);
            out.hasRotation = true;
        }
        if (pose.hasScale) {
            out.scale.mul(pose.scale);
            out.hasScale = true;
        }
    }

    public static void transform(PoseStack poseStack, BonePose pose, Vector3f pivot) {
        if (!pose.isAnimated()) {
            return;
        }
        poseStack.translate((pivot.x + pose.position.x) / 16.0F, (pivot.y + pose.position.y) / 16.0F, (pivot.z + pose.position.z) / 16.0F);
        poseStack.mulPose(ROTATION.rotationZYX(pose.rotation.z, pose.rotation.y, pose.rotation.x));
        poseStack.scale(pose.scale.x, pose.scale.y, pose.scale.z);
        poseStack.translate(-pivot.x / 16.0F, -pivot.y / 16.0F, -pivot.z / 16.0F);
    }
}
