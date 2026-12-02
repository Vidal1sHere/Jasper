package com.vidal1shere.jasper.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.animation.LayerFrames;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.animation.pose.RestPose;
import com.vidal1shere.jasper.layer.AnimationTarget;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Set;
import java.util.function.Function;

@OnlyIn(Dist.CLIENT)
public final class ArmorAdapter {
    // Left and right armor parts are real parts, so nothing mirrors
    private static final LayerFrames FRAMES = new LayerFrames(null);

    // The bones are the parts and the attachments; locators hang from the parts, like on 3D items, in the world or on the first person arm
    public static void applyParts(LivingEntity wearer, AnimationTarget target, PartLookup parts, Function<String, ModelPart> bones, RestPose rest, boolean firstPersonArm, PoseStack poseStack, float partialTick) {
        if (FRAMES.evaluate(wearer, target, InteractionHand.MAIN_HAND, partialTick, null) == 0) {
            return;
        }
        FRAMES.pose(wearer, target, parts, bones, rest, Set.of(), firstPersonArm, poseStack);
    }
}
