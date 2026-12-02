package com.vidal1shere.jasper.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.client.animation.pose.RestPose;
import com.vidal1shere.jasper.client.registry.ClientAttachments;
import com.vidal1shere.jasper.client.animation.BlendMode;
import com.vidal1shere.jasper.client.animation.JasperAnimation;
import com.vidal1shere.jasper.client.animation.LayerFrames;
import com.vidal1shere.jasper.client.animation.TrackFrame;
import com.vidal1shere.jasper.client.animation.locator.LocatorCapture;
import com.vidal1shere.jasper.client.data.ClientAnimationData;
import com.vidal1shere.jasper.client.loading.JasperAnimationLoader;
import com.vidal1shere.jasper.entity.AnimatedEntity;
import com.vidal1shere.jasper.layer.AnimationDriver;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.JasperLayers;
import com.vidal1shere.jasper.layer.Layer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import java.util.Set;
import java.util.function.UnaryOperator;

@OnlyIn(Dist.CLIENT)
public final class EntityAdapter {
    private static final float MODEL_UNIT = 1.0F / 16.0F;

    public static <T extends LivingEntity & AnimatedEntity> void apply(T entity, AnimatedModel<T> model, LayerFrames frames, float partialTick, float netHeadYaw, float headPitch) {
        ClientAnimationData data = entity.getData(ClientAttachments.ANIMATIONS);
        double now = entity.level().getGameTime() + partialTick;
        drive(entity, data, now);
        frames.evaluate(entity, AnimationTarget.MODEL, InteractionHand.MAIN_HAND, partialTick, null);
        frames.apply(model.attachments()::bone, RestPose.INITIAL, Set.of());
        look(frames, model.head(), netHeadYaw, headPitch);
    }

    public static void captureLocators(LivingEntity entity, AnimatedModel<?> model, LayerFrames frames, PoseStack poseStack) {
        Matrix4f root = new Matrix4f(poseStack.last().pose());
        LocatorCapture.capture(entity, AnimationTarget.MODEL, frames.frames(), frames.size(), bone -> model.parts().matrix(root, bone), UnaryOperator.identity(), MODEL_UNIT);
    }

    private static <T extends LivingEntity & AnimatedEntity> void drive(T entity, ClientAnimationData data, double now) {
        for (Layer layer : JasperLayers.sorted()) {
            AnimationDriver driver = entity.driver(layer, AnimationTarget.MODEL);
            if (driver != null) {
                data.track(AnimationTarget.MODEL, layer, JasperAnimationLoader.ENTITY).drive(driver.pick(entity), now);
            }
        }
    }

    private static void look(LayerFrames frames, ModelPart head, float netHeadYaw, float headPitch) {
        float pitch = 0.0F;
        float yaw = 0.0F;
        float visible = 1.0F;
        for (int f = frames.size() - 1; f >= 0 && visible > 0.0F; f--) {
            TrackFrame frame = frames.frame(f);
            float covered = 0.0F;
            for (int i = 0; i < frame.size(); i++) {
                JasperAnimation animation = frame.animation(i);
                if (animation == null) {
                    continue;
                }
                float weight = frame.weight(i);
                pitch += animation.look().pitch() ? visible * weight : 0.0F;
                yaw += animation.look().yaw() ? visible * weight : 0.0F;
                covered += animation.mode() == BlendMode.REPLACE ? weight : 0.0F;
            }
            visible *= 1.0F - Math.min(1.0F, covered);
        }
        head.xRot += pitch * (headPitch * Mth.DEG_TO_RAD - head.getInitialPose().xRot);
        head.yRot += yaw * (netHeadYaw * Mth.DEG_TO_RAD - head.getInitialPose().yRot);
    }
}
