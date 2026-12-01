package com.vidal1shere.jasper.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.animation.LayerFrames;
import com.vidal1shere.jasper.client.animation.locator.LocatorCapture;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.data.ClientAnimationData;
import com.vidal1shere.jasper.client.data.LayerState;
import com.vidal1shere.jasper.client.loading.JasperAnimationLoader;
import com.vidal1shere.jasper.client.registry.ClientAttachments;
import com.vidal1shere.jasper.item.AnimatedArmor;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.ArmorAnimationDriver;
import com.vidal1shere.jasper.layer.JasperLayers;
import com.vidal1shere.jasper.layer.Layer;
import com.vidal1shere.jasper.layer.PlayOptions;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;

@OnlyIn(Dist.CLIENT)
public final class ArmorAdapter {
    private static final float PIXEL = 1.0F / 16.0F;
    // Left and right armor parts are real parts, so nothing mirrors
    private static final LayerFrames FRAMES = new LayerFrames(null, null);

    // The bones are the parts and the attachments; locators hang from the parts, like on 3D items, in the world or on the first person arm
    public static void applyParts(LivingEntity wearer, AnimationTarget target, PartLookup parts, Function<String, ModelPart> bones, boolean firstPersonArm, PoseStack poseStack, float partialTick) {
        if (FRAMES.evaluate(wearer, target, InteractionHand.MAIN_HAND, partialTick) == 0) {
            return;
        }
        FRAMES.apply(bones, Set.of());
        if (FRAMES.hasLocators() && (firstPersonArm || LocatorCapture.inLevel())) {
            Matrix4f root = new Matrix4f(poseStack.last().pose());
            LocatorCapture.capture(wearer, target, FRAMES.frames(), FRAMES.size(), bone -> parts.matrix(root, bone), UnaryOperator.identity(), PIXEL);
        }
    }

    // Runs for every piece the armor layer draws, Jasper armor or not, so a slot that changes stops its tracks
    public static void drive(LivingEntity wearer, AnimationTarget target, ItemStack stack, float partialTick) {
        AnimatedArmor armor = stack.getItem() instanceof AnimatedArmor animated ? animated : null;
        ClientAnimationData data = armor == null ? wearer.getExistingDataOrNull(ClientAttachments.ANIMATIONS) : wearer.getData(ClientAttachments.ANIMATIONS);
        if (data == null) {
            return;
        }
        double now = wearer.level().getGameTime() + partialTick;
        stopOnSwap(target, stack, data, now);
        for (Layer layer : JasperLayers.sorted()) {
            ArmorAnimationDriver driver = armor == null ? null : armor.armorDriver(layer);
            if (driver != null) {
                data.track(target, layer, JasperAnimationLoader.ARMOR).drive(driver.pick(stack, wearer, target.slot()), now);
                continue;
            }
            LayerState track = data.existing(target, layer);
            if (track != null && track.driverSeen()) {
                track.drive(null, now);
            }
        }
    }

    private static void stopOnSwap(AnimationTarget target, ItemStack stack, ClientAnimationData data, double now) {
        if (!data.swapped(target, stack.getItem())) {
            return;
        }
        for (Layer layer : JasperLayers.sorted()) {
            LayerState track = data.existing(target, layer);
            if (track != null) {
                track.play(null, (long) now, PlayOptions.DEFAULT);
            }
        }
    }
}
