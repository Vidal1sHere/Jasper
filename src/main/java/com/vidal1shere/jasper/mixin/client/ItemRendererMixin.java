package com.vidal1shere.jasper.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.item.model.JasperItemModel;
import com.vidal1shere.jasper.client.item.render.JasperItemRenderers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    // The entity and hand of the item renderStatic is drawing, for render below it; an item drawn inside another restores the outer one
    @Unique
    @Nullable
    private LivingEntity jasper$holder;
    @Unique
    @Nullable
    private InteractionHand jasper$hand;

    @WrapOperation(
            method = "renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V")
    )
    private void jasper$holdItem(ItemRenderer renderer, ItemStack stack, ItemDisplayContext displayContext, boolean leftHand, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                 int packedOverlay, BakedModel model, Operation<Void> original, @Local(argsOnly = true) @Nullable LivingEntity entity) {
        LivingEntity outerHolder = jasper$holder;
        InteractionHand outerHand = jasper$hand;
        boolean inHand = entity != null && isHand(displayContext);
        jasper$holder = inHand ? entity : null;
        jasper$hand = inHand ? ((leftHand ? HumanoidArm.LEFT : HumanoidArm.RIGHT) == entity.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND) : null;
        try {
            original.call(renderer, stack, displayContext, leftHand, poseStack, buffer, packedLight, packedOverlay, model);
        } finally {
            jasper$holder = outerHolder;
            jasper$hand = outerHand;
        }
    }

    // The model here is the one of this display context, after handleCameraTransforms
    @WrapOperation(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BlockEntityWithoutLevelRenderer;renderByItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V")
    )
    private void jasper$renderAnimatedItem(BlockEntityWithoutLevelRenderer renderer, ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer,
                                           int packedLight, int packedOverlay, Operation<Void> original, @Local(argsOnly = true) BakedModel model) {
        if (model instanceof JasperItemModel baked) {
            JasperItemRenderers.get(stack.getItem()).render(baked, stack, displayContext, jasper$holder, jasper$hand, poseStack, buffer, packedLight, packedOverlay);
        } else {
            original.call(renderer, stack, displayContext, poseStack, buffer, packedLight, packedOverlay);
        }
    }

    @Unique
    private static boolean isHand(ItemDisplayContext displayContext) {
        return displayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || displayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || displayContext == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }
}
