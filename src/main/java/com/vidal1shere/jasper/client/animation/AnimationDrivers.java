package com.vidal1shere.jasper.client.animation;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.ClientAnimations;
import com.vidal1shere.jasper.client.data.ClientAnimationData;
import com.vidal1shere.jasper.client.data.LayerState;
import com.vidal1shere.jasper.client.registry.ClientAttachments;
import com.vidal1shere.jasper.entity.AnimatedEntity;
import com.vidal1shere.jasper.item.AnimatedArmor;
import com.vidal1shere.jasper.item.AnimatedItem;
import com.vidal1shere.jasper.layer.AnimationDriver;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.ArmorAnimationDriver;
import com.vidal1shere.jasper.layer.ItemAnimationDriver;
import com.vidal1shere.jasper.layer.JasperLayers;
import com.vidal1shere.jasper.layer.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

// Every driver picks in the client tick, from what the entity holds and wears then, whether or not it is drawn
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class AnimationDrivers {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    // Before ClientEffects, so the effects of a new pick fire on the tick it starts
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        long now = minecraft.level.getGameTime();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living) {
                tick(living, now);
            }
        }
    }

    private static void tick(LivingEntity entity, long now) {
        endOnItemChange(entity, now);
        if (entity instanceof AnimatedEntity animated) {
            drive(entity, AnimationTarget.MODEL, now, layer -> {
                AnimationDriver driver = animated.driver(layer, AnimationTarget.MODEL);
                return driver == null ? null : driver.pick(entity);
            });
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = entity.getItemInHand(hand);
            AnimatedItem item = stack.getItem() instanceof AnimatedItem animated ? animated : null;
            drive(entity, AnimationTarget.of(hand), now, layer -> {
                ItemAnimationDriver driver = item == null ? null : item.driver(layer);
                return driver == null ? null : driver.pick(stack, entity, hand);
            });
        }
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = entity.getItemBySlot(slot);
            AnimatedArmor armor = stack.getItem() instanceof AnimatedArmor animated ? animated : null;
            drive(entity, AnimationTarget.of(slot), now, layer -> {
                ArmorAnimationDriver driver = armor == null ? null : armor.armorDriver(layer);
                return driver == null ? null : driver.pick(stack, entity, slot);
            });
        }
    }

    // The tracks of a pick are made on demand; a layer without a pick lets its driven animation go
    private static void drive(LivingEntity entity, AnimationTarget target, long now, Function<Layer, @Nullable ResourceLocation> pick) {
        ClientAnimationData data = entity.getExistingDataOrNull(ClientAttachments.ANIMATIONS);
        for (Layer layer : JasperLayers.sorted()) {
            ResourceLocation picked = pick.apply(layer);
            if (picked != null) {
                if (data == null) {
                    data = entity.getData(ClientAttachments.ANIMATIONS);
                }
                data.track(target, layer, ClientAnimations.loader(entity, target)).drive(picked, now);
            } else if (data != null) {
                LayerState track = data.existing(target, layer);
                if (track != null) {
                    track.drive(null, now);
                }
            }
        }
    }

    private static void endOnItemChange(LivingEntity entity, long now) {
        ClientAnimationData data = entity.getExistingDataOrNull(ClientAttachments.ANIMATIONS);
        if (data != null) {
            data.forEach((key, track) -> {
                if (key.endsOnItemChange()) {
                    track.endOnItemChange(key.target().item(entity, track.hand()), now);
                }
            });
        }
    }
}
