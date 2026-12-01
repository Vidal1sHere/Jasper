package com.vidal1shere.jasper.item;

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
}
