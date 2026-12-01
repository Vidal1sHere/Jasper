package com.vidal1shere.jasper.client.armor.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.armor.definition.ArmorDefinition;
import com.vidal1shere.jasper.client.armor.definition.ArmorDefinitions;
import com.vidal1shere.jasper.client.armor.model.AnimatedArmorModel;
import com.vidal1shere.jasper.client.armor.model.JasperArmorModels;
import com.vidal1shere.jasper.item.AnimatedArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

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
    public static boolean render(LivingEntity wearer, EquipmentSlot slot, HumanoidModel<?> body, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        ItemStack stack = wearer.getItemBySlot(slot);
        if (!(stack.getItem() instanceof AnimatedArmor armor) || wearer.getEquipmentSlotForItem(stack) != slot) {
            return false;
        }
        ArmorDefinition definition = ArmorDefinitions.INSTANCE.get(armor.armorDefinition(stack));
        if (definition == null) {
            return false;
        }
        AnimatedArmorModel model = MODELS.computeIfAbsent(definition.model(), JasperArmorRenderer::bake).orElse(null);
        if (model == null) {
            return true;
        }
        ResourceLocation texture = armor.armorTexture(stack, wearer, slot);
        model.parts().root().getAllParts().forEach(ModelPart::resetPose);
        model.follow(body, definition.bones(slot));
        VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffer, model.renderType(texture != null ? texture : definition.texture()), stack.hasFoil());
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, color(stack));
        return true;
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
