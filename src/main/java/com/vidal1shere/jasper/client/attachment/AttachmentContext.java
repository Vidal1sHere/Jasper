package com.vidal1shere.jasper.client.attachment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

// The holder and the hand are null on the ground, in frames and in the GUI; on an entity the stack is empty and the holder is the entity; on armor the holder is the wearer
@OnlyIn(Dist.CLIENT)
public record AttachmentContext(ItemStack stack, @Nullable LivingEntity holder, @Nullable InteractionHand hand, ItemDisplayContext displayContext, float partialTick) {
    public static AttachmentContext entity(LivingEntity entity, float partialTick) {
        return new AttachmentContext(ItemStack.EMPTY, entity, null, ItemDisplayContext.NONE, partialTick);
    }

    public static AttachmentContext armor(ItemStack stack, LivingEntity wearer, float partialTick) {
        return new AttachmentContext(stack, wearer, null, ItemDisplayContext.NONE, partialTick);
    }
}
