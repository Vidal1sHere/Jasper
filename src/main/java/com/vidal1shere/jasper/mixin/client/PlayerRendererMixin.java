package com.vidal1shere.jasper.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.armor.render.JasperArmorRenderers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    private static final String SET_MODEL_PROPERTIES = "Lnet/minecraft/client/renderer/entity/player/PlayerRenderer;setModelProperties(Lnet/minecraft/client/player/AbstractClientPlayer;)V";

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At(value = "INVOKE", target = SET_MODEL_PROPERTIES, shift = At.Shift.AFTER))
    private void jasper$hideSkinLayers(AbstractClientPlayer entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        JasperArmorRenderers.hideSkinLayers(entity, ((PlayerRenderer) (Object) this).getModel());
    }

    @Inject(method = "renderHand", at = @At(value = "INVOKE", target = SET_MODEL_PROPERTIES, shift = At.Shift.AFTER))
    private void jasper$hideSleeve(PoseStack poseStack, MultiBufferSource buffer, int combinedLight, AbstractClientPlayer player, ModelPart rendererArm, ModelPart rendererArmwear, CallbackInfo ci) {
        if (JasperArmorRenderers.coversSleeve(player, jasper$arm(rendererArm))) {
            rendererArmwear.visible = false;
        }
    }

    // The first person empty hand, after vanilla drew the arm and posed it
    @Inject(method = "renderHand", at = @At("RETURN"))
    private void jasper$renderArmorArm(PoseStack poseStack, MultiBufferSource buffer, int combinedLight, AbstractClientPlayer player, ModelPart rendererArm, ModelPart rendererArmwear, CallbackInfo ci) {
        JasperArmorRenderers.renderArm(player, jasper$arm(rendererArm), rendererArm, poseStack, buffer, combinedLight);
    }

    @Unique
    private HumanoidArm jasper$arm(ModelPart rendererArm) {
        return rendererArm == ((PlayerRenderer) (Object) this).getModel().rightArm ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
    }
}
