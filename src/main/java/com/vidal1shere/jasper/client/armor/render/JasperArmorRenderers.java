package com.vidal1shere.jasper.client.armor.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.armor.ArmorBones;
import com.vidal1shere.jasper.client.armor.definition.ArmorDefinition;
import com.vidal1shere.jasper.client.armor.definition.ArmorDefinitions;
import com.vidal1shere.jasper.client.armor.model.AnimatedArmorModel;
import com.vidal1shere.jasper.client.armor.model.JasperArmorModels;
import com.vidal1shere.jasper.item.AnimatedArmor;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 * The renderer of each armor item, registered in client setup (items without one use the default renderer),
 * and what the armor mixins call to draw a worn piece by its definition.
 */
@OnlyIn(Dist.CLIENT)
public final class JasperArmorRenderers {
    private static final JasperArmorRenderer DEFAULT = new JasperArmorRenderer();
    private static final Map<Item, JasperArmorRenderer> RENDERERS = new ConcurrentHashMap<>();

    public static void register(ItemLike item, JasperArmorRenderer renderer) {
        if (RENDERERS.putIfAbsent(item.asItem(), renderer) != null) {
            throw new IllegalArgumentException("Item " + item.asItem() + " already has a jasper armor renderer");
        }
    }

    public static JasperArmorRenderer get(Item item) {
        return RENDERERS.getOrDefault(item, DEFAULT);
    }

    // False when the piece is not Jasper armor, so the armor layer draws it
    public static boolean render(LivingEntity wearer, EquipmentSlot slot, HumanoidModel<?> body, PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTick) {
        AnimationTarget target = AnimationTarget.of(slot);
        if (target == null) {
            return false;
        }
        ItemStack stack = wearer.getItemBySlot(slot);
        ArmorDefinition definition = definition(wearer, stack, slot);
        if (definition == null) {
            return false;
        }
        AnimatedArmorModel model = JasperArmorModels.baked(definition.model());
        if (model != null) {
            get(stack.getItem()).render(wearer, stack, slot, definition, model, pose -> pose.follow(body, definition.bones(slot)), false, poseStack, buffer, packedLight, partialTick);
        }
        return true;
    }

    // The arm bone of the worn chestplate, on the arm part the first person hand just drew (posed by the hand renderer)
    public static void renderArm(LivingEntity wearer, HumanoidArm arm, ModelPart armPart, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        ItemStack stack = wearer.getItemBySlot(EquipmentSlot.CHEST);
        ArmorDefinition definition = definition(wearer, stack, EquipmentSlot.CHEST);
        String bone = arm == HumanoidArm.RIGHT ? ArmorBones.RIGHT_ARM : ArmorBones.LEFT_ARM;
        if (definition == null || !definition.firstPerson() || !definition.bones(EquipmentSlot.CHEST).contains(bone)) {
            return;
        }
        AnimatedArmorModel model = JasperArmorModels.baked(definition.model());
        if (model != null) {
            get(stack.getItem()).render(wearer, stack, EquipmentSlot.CHEST, definition, model, pose -> pose.followArm(bone, armPart), true, poseStack, buffer, packedLight,
                    ClientView.partialTick(wearer));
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
}
