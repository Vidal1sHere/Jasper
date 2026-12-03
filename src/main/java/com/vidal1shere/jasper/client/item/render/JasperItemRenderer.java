package com.vidal1shere.jasper.client.item.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.attachment.ModelAttachmentRenderer;
import com.vidal1shere.jasper.client.effect.builtin.afterimage.Afterimages;
import com.vidal1shere.jasper.client.item.ItemAdapter;
import com.vidal1shere.jasper.client.item.model.AnimatedItemModel;
import com.vidal1shere.jasper.client.item.model.JasperItemModel;
import com.vidal1shere.jasper.client.item.model.JasperItemModels;
import com.vidal1shere.jasper.client.render.layer.ModelRenderLayer;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/*
 * Draws a jasper item model, for the display contexts whose JSON model is a jasper one. Items get one with JasperItemRenderers.register,
 * the others the default one. Subclasses override the hooks; layers draw over the model after it.
 */
@OnlyIn(Dist.CLIENT)
public class JasperItemRenderer {
    private final List<ModelRenderLayer> layers = new ArrayList<>();

    public JasperItemRenderer withLayer(ModelRenderLayer layer) {
        layers.add(layer);
        return this;
    }

    public List<ModelRenderLayer> layers() {
        return Collections.unmodifiableList(layers);
    }

    // Null keeps the texture of the JSON model
    @Nullable
    protected ResourceLocation texture(ItemStack stack, @Nullable LivingEntity holder, @Nullable InteractionHand hand) {
        return null;
    }

    // Null keeps the layer of the JSON model; otherwise the layer name, under the model of the JSON one
    @Nullable
    protected String modelLayer(ItemStack stack, @Nullable LivingEntity holder, @Nullable InteractionHand hand) {
        return null;
    }

    protected RenderType renderType(AnimatedItemModel model, ResourceLocation texture) {
        return model.renderType(texture);
    }

    // ARGB tint of the model and of the layers that follow it
    protected int color(ItemStack stack, @Nullable LivingEntity holder, @Nullable InteractionHand hand) {
        return -1;
    }

    protected boolean foil(ItemStack stack) {
        return stack.hasFoil();
    }

    // After the animation posed the parts, before anything draws
    protected void preRender(AnimatedItemModel model, AttachmentContext context, PoseStack poseStack) {
    }

    // After the model, the layers and the attachments drew, still in the pose of the model
    protected void postRender(AnimatedItemModel model, AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
    }

    // The baked model is the one ItemRenderer.render resolved for this display context; the holder and hand are set for an item drawn in a hand
    public void render(JasperItemModel baked, ItemStack stack, ItemDisplayContext displayContext, @Nullable LivingEntity holder, @Nullable InteractionHand holderHand,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        String layerName = modelLayer(stack, holder, holderHand);
        ModelLayerLocation layer = layerName == null ? baked.model() : new ModelLayerLocation(baked.model().getModel(), layerName);
        AnimatedItemModel model = JasperItemModels.baked(layer);
        if (model == null) {
            return;
        }
        ResourceLocation override = texture(stack, holder, holderHand);
        ResourceLocation texture = override == null ? baked.texture() : override;
        poseStack.pushPose();
        // Placed like GeckoLib draws a geo item, so Blockbench GeckoLib display transforms fit
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        model.parts().root().getAllParts().forEach(ModelPart::resetPose);
        ModelAttachmentRenderer attachments = baked.attachments(model);
        attachments.resetPoses();
        float partialTick = holder != null ? ClientView.partialTick(holder) : ClientView.partialTick();
        if (holder != null && holderHand != null) {
            ItemAdapter.applyParts(holder, holderHand, model.parts(), attachments::bone, displayContext.firstPerson(), poseStack, partialTick);
        }
        AttachmentContext context = AttachmentContext.item(stack, holder, holderHand, displayContext, partialTick);
        preRender(model, context, poseStack);
        if (holder != null && holderHand != null && Afterimages.wants(holder, AnimationTarget.of(holderHand), displayContext.firstPerson())) {
            Afterimages.captureItem(holder, AnimationTarget.of(holderHand), displayContext.firstPerson(), model, poseStack, packedLight, texture, attachments.draws(context, poseStack, packedLight, packedOverlay));
        }
        int color = color(stack, holder, holderHand);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer, renderType(model, texture), false, foil(stack));
        model.renderToBuffer(poseStack, consumer, packedLight, packedOverlay, color);
        for (ModelRenderLayer renderLayer : layers) {
            renderLayer.render(model, texture, context, poseStack, buffer, packedLight, packedOverlay, color);
        }
        attachments.render(context, poseStack, buffer, packedLight, packedOverlay);
        postRender(model, context, poseStack, buffer, packedLight, packedOverlay);
        poseStack.popPose();
    }
}
