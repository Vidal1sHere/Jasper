package com.vidal1shere.jasper.client.armor.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vidal1shere.jasper.client.armor.ArmorAdapter;
import com.vidal1shere.jasper.client.armor.definition.ArmorDefinition;
import com.vidal1shere.jasper.client.armor.model.AnimatedArmorModel;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.attachment.ModelAttachmentRenderer;
import com.vidal1shere.jasper.client.effect.builtin.afterimage.Afterimages;
import com.vidal1shere.jasper.client.render.layer.ModelRenderLayer;
import com.vidal1shere.jasper.layer.AnimationTarget;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/*
 * Draws a piece of jasper armor from its definition. Items get one with JasperArmorRenderers.register, the others the default one.
 * Subclasses override the hooks; layers draw over the model after it.
 */
@OnlyIn(Dist.CLIENT)
public class JasperArmorRenderer {
    private final List<ModelRenderLayer> layers = new ArrayList<>();

    public JasperArmorRenderer withLayer(ModelRenderLayer layer) {
        layers.add(layer);
        return this;
    }

    public List<ModelRenderLayer> layers() {
        return Collections.unmodifiableList(layers);
    }

    // Null keeps the texture of the definition
    @Nullable
    protected ResourceLocation texture(ItemStack stack, LivingEntity wearer, EquipmentSlot slot) {
        return null;
    }

    protected RenderType renderType(AnimatedArmorModel model, ResourceLocation texture) {
        return model.renderType(texture);
    }

    // ARGB tint of the model and of the layers that follow it; dyeable armor takes its dye
    protected int color(ItemStack stack, LivingEntity wearer, EquipmentSlot slot) {
        return stack.is(ItemTags.DYEABLE) ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR)) : -1;
    }

    protected boolean foil(ItemStack stack) {
        return stack.hasFoil();
    }

    // After the animation posed the parts, before anything draws
    protected void preRender(AnimatedArmorModel model, AttachmentContext context, PoseStack poseStack) {
    }

    // After the model, the layers and the attachments drew
    protected void postRender(AnimatedArmorModel model, AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
    }

    // follow places the armor bones; the first person arm takes no afterimage, and its locators capture in the hand pass
    public void render(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, ArmorDefinition definition, AnimatedArmorModel model, Consumer<AnimatedArmorModel> follow,
                       boolean firstPersonArm, PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTick) {
        ResourceLocation override = texture(stack, wearer, slot);
        ResourceLocation texture = override != null ? override : definition.texture();
        ModelAttachmentRenderer attachments = definition.attachments(model);
        model.parts().root().getAllParts().forEach(ModelPart::resetPose);
        attachments.resetPoses();
        follow.accept(model);
        ArmorAdapter.applyParts(wearer, AnimationTarget.of(slot), model.parts(), attachments::bone, model::rest, firstPersonArm, poseStack, partialTick);
        AttachmentContext context = AttachmentContext.armor(stack, wearer, partialTick);
        preRender(model, context, poseStack);
        if (!firstPersonArm && Afterimages.wantsArmor(wearer)) {
            Afterimages.captureArmor(wearer, model, poseStack, packedLight, texture, attachments.draws(context, poseStack, packedLight, OverlayTexture.NO_OVERLAY));
        }
        int color = color(stack, wearer, slot);
        VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffer, renderType(model, texture), foil(stack));
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, color);
        for (ModelRenderLayer layer : layers) {
            layer.render(model, texture, context, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY, color);
        }
        attachments.render(context, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        postRender(model, context, poseStack, buffer, packedLight);
    }
}
