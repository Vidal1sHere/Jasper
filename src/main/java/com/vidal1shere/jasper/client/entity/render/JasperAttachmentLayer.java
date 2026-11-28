package com.vidal1shere.jasper.client.entity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.entity.AnimatedModel;
import com.vidal1shere.jasper.client.model.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.model.attachment.ModelAttachmentRenderer;
import com.vidal1shere.jasper.entity.AnimatedEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class JasperAttachmentLayer<T extends LivingEntity & AnimatedEntity, M extends AnimatedModel<T>> extends RenderLayer<T, M> {
    public JasperAttachmentLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ModelAttachmentRenderer attachments = getParentModel().attachments();
        if (!attachments.isEmpty() && !entity.isInvisible()) {
            attachments.render(AttachmentContext.entity(entity, partialTick), poseStack, buffer, packedLight, LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
        }
    }
}
