package com.vidal1shere.jasper.layer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface ArmorAnimationDriver {
    @Nullable
    ResourceLocation pick(ItemStack stack, LivingEntity wearer, EquipmentSlot slot);
}
