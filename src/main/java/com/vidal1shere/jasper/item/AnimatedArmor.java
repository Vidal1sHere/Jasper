package com.vidal1shere.jasper.item;

import com.vidal1shere.jasper.ServerAnimations;
import com.vidal1shere.jasper.client.ClientAnimations;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.ArmorAnimationDriver;
import com.vidal1shere.jasper.layer.JasperLayers;
import com.vidal1shere.jasper.layer.Layer;
import com.vidal1shere.jasper.layer.PlayOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public interface AnimatedArmor {
    // assets/<namespace>/jasper/armor/<path>.json, the item id by default
    default ResourceLocation armorDefinition(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    @Nullable
    default ResourceLocation armorTexture(ItemStack stack, LivingEntity wearer, EquipmentSlot slot) {
        return null;
    }

    default boolean hasArmorAttachmentFoil(ItemStack stack, String attachment) {
        return stack.hasFoil();
    }

    // Named apart from AnimatedItem.driver, so an item can be both
    @Nullable
    default ArmorAnimationDriver armorDriver(Layer layer) {
        return null;
    }

    default void setAnimation(LivingEntity wearer, EquipmentSlot slot, ResourceLocation animation) {
        setAnimation(wearer, slot, JasperLayers.BASE, animation);
    }

    default void setAnimation(LivingEntity wearer, EquipmentSlot slot, Layer layer, ResourceLocation animation) {
        if (wearer.level().isClientSide()) {
            ClientAnimations.play(wearer, layer, target(slot), animation, PlayOptions.DEFAULT);
        } else {
            ServerAnimations.play(wearer, layer, target(slot), animation, PlayOptions.DEFAULT);
        }
    }

    default void stopAnimation(LivingEntity wearer, EquipmentSlot slot) {
        stopAnimation(wearer, slot, JasperLayers.BASE);
    }

    default void stopAnimation(LivingEntity wearer, EquipmentSlot slot, Layer layer) {
        if (wearer.level().isClientSide()) {
            ClientAnimations.stop(wearer, layer, target(slot));
        } else {
            ServerAnimations.stop(wearer, layer, target(slot));
        }
    }

    private static AnimationTarget target(EquipmentSlot slot) {
        AnimationTarget target = AnimationTarget.of(slot);
        if (target == null) {
            throw new IllegalArgumentException(slot + " is not an armor slot");
        }
        return target;
    }
}
