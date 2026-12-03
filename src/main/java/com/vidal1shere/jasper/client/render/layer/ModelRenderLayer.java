package com.vidal1shere.jasper.client.render.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.attachment.AttachableModel;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// A pass over a whole item or armor model, drawn after it in its pose with its tint; the attachments are not part of it
@OnlyIn(Dist.CLIENT)
@FunctionalInterface
public interface ModelRenderLayer {
    void render(AttachableModel model, ResourceLocation texture, AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay, int color);
}
