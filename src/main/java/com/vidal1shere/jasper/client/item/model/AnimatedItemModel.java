package com.vidal1shere.jasper.client.item.model;

import com.vidal1shere.jasper.client.attachment.AttachableModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class AnimatedItemModel extends AttachableModel {
    public AnimatedItemModel(ModelPart root, String name) {
        super(RenderType::entityCutoutNoCull, root, name);
    }
}
