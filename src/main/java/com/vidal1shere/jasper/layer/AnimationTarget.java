package com.vidal1shere.jasper.layer;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

// New targets go last, the payload sends the ordinal
public enum AnimationTarget {
    MODEL,
    MAIN_HAND,
    OFF_HAND,
    HEAD,
    CHEST,
    LEGS,
    FEET;

    public static AnimationTarget of(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? MAIN_HAND : OFF_HAND;
    }

    // Null for the hand slots and the body slot of horses and wolves
    @Nullable
    public static AnimationTarget of(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> HEAD;
            case CHEST -> CHEST;
            case LEGS -> LEGS;
            case FEET -> FEET;
            default -> null;
        };
    }

    // The model and the armor play on the main hand side
    public InteractionHand hand() {
        return this == OFF_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    // The item a play of this target follows; the model follows the hand it plays on
    public Item item(LivingEntity entity, InteractionHand hand) {
        EquipmentSlot slot = slot();
        return (slot != null ? entity.getItemBySlot(slot) : entity.getItemInHand(this == MODEL ? hand : hand())).getItem();
    }

    public boolean isHand() {
        return this == MAIN_HAND || this == OFF_HAND;
    }

    @Nullable
    public EquipmentSlot slot() {
        return switch (this) {
            case HEAD -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case FEET -> EquipmentSlot.FEET;
            default -> null;
        };
    }
}
