package com.vidal1shere.jasper.client.animation.pose;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// The pose a REPLACE animation starts from, the baked initial pose unless the model places the part each frame, like the armor following the body or the player crouching
@OnlyIn(Dist.CLIENT)
@FunctionalInterface
public interface RestPose {
    RestPose INITIAL = (bone, part) -> part.getInitialPose();

    PartPose of(String bone, ModelPart part);
}
