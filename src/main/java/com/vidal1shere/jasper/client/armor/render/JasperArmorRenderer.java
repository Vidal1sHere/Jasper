package com.vidal1shere.jasper.client.armor.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.armor.ArmorAdapter;
import com.vidal1shere.jasper.client.armor.ArmorBones;
import com.vidal1shere.jasper.client.armor.definition.ArmorDefinition;
import com.vidal1shere.jasper.client.armor.definition.ArmorDefinitions;
import com.vidal1shere.jasper.client.armor.model.AnimatedArmorModel;
import com.vidal1shere.jasper.client.armor.model.JasperArmorModels;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.attachment.ModelAttachmentRenderer;
import com.vidal1shere.jasper.client.effect.builtin.afterimage.Afterimages;
import com.vidal1shere.jasper.item.AnimatedArmor;
import com.vidal1shere.jasper.layer.AnimationTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class JasperArmorRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ModelLayerLocation, Optional<AnimatedArmorModel>> MODELS = new HashMap<>();

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MODELS.clear());
    }

    // False when the piece is not Jasper armor, so the armor layer draws it
    public static boolean render(LivingEntity wearer, EquipmentSlot slot, HumanoidModel<?> body, PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTick) {
        AnimationTarget target = AnimationTarget.of(slot);
        if (target == null) {
            return false;
        }
        ItemStack stack = wearer.getItemBySlot(slot);
        ArmorAdapter.drive(wearer, target, stack, partialTick);
        ArmorDefinition definition = definition(wearer, stack, slot);
        if (definition == null) {
            return false;
        }
        AnimatedArmorModel model = MODELS.computeIfAbsent(definition.model(), JasperArmorRenderer::bake).orElse(null);
        if (model != null) {
            draw(wearer, stack, slot, definition, model, pose -> pose.follow(body, definition.bones(slot)), false, poseStack, buffer, packedLight, partialTick);
        }
        return true;
    }

    // The arm bone of the worn chestplate, on the arm part the first person hand just drew (posed by the hand renderer)
    public static void renderArm(LivingEntity wearer, HumanoidArm arm, ModelPart armPart, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        ItemStack stack = wearer.getItemBySlot(EquipmentSlot.CHEST);
        // The armor layer does not draw the local player in first person, so the arm drives the chest tracks
        ArmorAdapter.drive(wearer, AnimationTarget.CHEST, stack, partialTick);
        ArmorDefinition definition = definition(wearer, stack, EquipmentSlot.CHEST);
        String bone = arm == HumanoidArm.RIGHT ? ArmorBones.RIGHT_ARM : ArmorBones.LEFT_ARM;
        if (definition == null || !definition.firstPerson() || !definition.bones(EquipmentSlot.CHEST).contains(bone)) {
            return;
        }
        AnimatedArmorModel model = MODELS.computeIfAbsent(definition.model(), JasperArmorRenderer::bake).orElse(null);
        if (model != null) {
            draw(wearer, stack, EquipmentSlot.CHEST, definition, model, pose -> pose.followArm(bone, armPart), true, poseStack, buffer, packedLight, partialTick);
        }
    }

    // Run after the player renderer showed the skin layers for this render
    public static void hideSkinLayers(LivingEntity wearer, PlayerModel<?> model) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ArmorDefinition definition = slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR ? definition(wearer, wearer.getItemBySlot(slot), slot) : null;
            if (definition != null) {
                for (String layer : definition.hide(slot)) {
                    skinLayer(model, layer).visible = false;
                }
            }
        }
    }

    // On the first person arm, only a chestplate drawn there covers the sleeve
    public static boolean coversSleeve(LivingEntity wearer, HumanoidArm arm) {
        ArmorDefinition definition = definition(wearer, wearer.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST);
        boolean right = arm == HumanoidArm.RIGHT;
        return definition != null && definition.firstPerson() && definition.hide(EquipmentSlot.CHEST).contains(right ? "right_sleeve" : "left_sleeve")
                && definition.bones(EquipmentSlot.CHEST).contains(right ? ArmorBones.RIGHT_ARM : ArmorBones.LEFT_ARM);
    }

    private static ModelPart skinLayer(PlayerModel<?> model, String layer) {
        return switch (layer) {
            case "hat" -> model.hat;
            case "jacket" -> model.jacket;
            case "right_sleeve" -> model.rightSleeve;
            case "left_sleeve" -> model.leftSleeve;
            case "right_pants" -> model.rightPants;
            case "left_pants" -> model.leftPants;
            default -> throw new IllegalArgumentException("Unknown skin layer " + layer);
        };
    }

    @Nullable
    private static ArmorDefinition definition(LivingEntity wearer, ItemStack stack, EquipmentSlot slot) {
        if (!(stack.getItem() instanceof AnimatedArmor armor) || wearer.getEquipmentSlotForItem(stack) != slot) {
            return null;
        }
        return ArmorDefinitions.INSTANCE.get(armor.armorDefinition(stack));
    }

    // follow places the armor bones; the first person arm takes no afterimage, and its locators capture in the hand pass
    private static void draw(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, ArmorDefinition definition, AnimatedArmorModel model, Consumer<AnimatedArmorModel> follow,
                             boolean firstPersonArm, PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTick) {
        ResourceLocation override = ((AnimatedArmor) stack.getItem()).armorTexture(stack, wearer, slot);
        ResourceLocation texture = override != null ? override : definition.texture();
        ModelAttachmentRenderer attachments = definition.attachments(model);
        model.parts().root().getAllParts().forEach(ModelPart::resetPose);
        attachments.resetPoses();
        follow.accept(model);
        ArmorAdapter.applyParts(wearer, AnimationTarget.of(slot), model.parts(), attachments::bone, model::rest, firstPersonArm, poseStack, partialTick);
        AttachmentContext context = AttachmentContext.armor(stack, wearer, partialTick);
        if (!firstPersonArm && Afterimages.wantsArmor(wearer)) {
            Afterimages.captureArmor(wearer, model, poseStack, packedLight, texture, attachments.draws(context, poseStack, packedLight, OverlayTexture.NO_OVERLAY));
        }
        VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffer, model.renderType(texture), stack.hasFoil());
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, color(stack));
        attachments.render(context, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
    }

    private static int color(ItemStack stack) {
        return stack.is(ItemTags.DYEABLE) ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR)) : -1;
    }

    private static Optional<AnimatedArmorModel> bake(ModelLayerLocation layer) {
        try {
            return Optional.of(JasperArmorModels.create(layer, Minecraft.getInstance().getEntityModels().bakeLayer(layer)));
        } catch (IllegalArgumentException exception) {
            LOGGER.error("Armor model layer {} is not registered, the armor using it renders nothing", layer);
            return Optional.empty();
        }
    }
}
