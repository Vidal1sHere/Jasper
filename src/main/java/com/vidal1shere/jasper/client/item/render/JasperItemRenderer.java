package com.vidal1shere.jasper.client.item.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.effect.builtin.afterimage.Afterimages;
import com.vidal1shere.jasper.client.item.ItemAdapter;
import com.vidal1shere.jasper.client.item.model.AnimatedItemModel;
import com.vidal1shere.jasper.client.item.model.JasperItemModel;
import com.vidal1shere.jasper.client.item.model.JasperItemModels;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.attachment.ModelAttachmentRenderer;
import com.vidal1shere.jasper.item.AnimatedItem;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class JasperItemRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ModelLayerLocation, Optional<AnimatedItemModel>> MODELS = new HashMap<>();

    // renderByItem gets no entity, so the hand renderers set it
    @Nullable
    private static LivingEntity holder;
    @Nullable
    private static InteractionHand holderHand;

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            MODELS.clear();
        });
    }

    public static void setHolder(LivingEntity entity, InteractionHand hand) {
        holder = entity;
        holderHand = hand;
    }

    public static void clearHolder() {
        holder = null;
        holderHand = null;
    }

    // The baked model is the one ItemRenderer.render resolved for this display context
    public static void render(JasperItemModel baked, ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ModelLayerLocation layer = baked.model();
        if (stack.getItem() instanceof AnimatedItem item) {
            String override = item.modelLayer(stack, holder, holderHand);
            if (override != null) {
                layer = new ModelLayerLocation(layer.getModel(), override);
            }
        }
        AnimatedItemModel model = MODELS.computeIfAbsent(layer, JasperItemRenderer::bake).orElse(null);
        if (model == null) {
            return;
        }
        ResourceLocation texture = baked.texture();
        if (stack.getItem() instanceof AnimatedItem item) {
            ResourceLocation override = item.texture(stack, holder, holderHand);
            if (override != null) {
                texture = override;
            }
        }
        poseStack.pushPose();
        // Placed like GeckoLib draws a geo item, so Blockbench GeckoLib display transforms fit
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        model.parts().root().getAllParts().forEach(ModelPart::resetPose);
        ModelAttachmentRenderer attachments = baked.attachments(model);
        attachments.resetPoses();
        float partialTick = holder != null ? ClientView.partialTick(holder) : ClientView.partialTick();
        if (holder != null && holderHand != null) {
            ItemAdapter.applyParts(holder, holderHand, model.parts(), attachments::bone, displayContext.firstPerson(), poseStack, partialTick);
        }
        AttachmentContext context = AttachmentContext.item(stack, holder, holderHand, displayContext, partialTick);
        if (holder != null && holderHand != null && Afterimages.wants(holder, AnimationTarget.of(holderHand), displayContext.firstPerson())) {
            Afterimages.captureItem(holder, AnimationTarget.of(holderHand), displayContext.firstPerson(), model, poseStack, packedLight, texture, attachments.draws(context, poseStack, packedLight, packedOverlay));
        }
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer, model.renderType(texture), false, stack.hasFoil());
        model.renderToBuffer(poseStack, consumer, packedLight, packedOverlay);
        attachments.render(context, poseStack, buffer, packedLight, packedOverlay);
        poseStack.popPose();
    }

    private static Optional<AnimatedItemModel> bake(ModelLayerLocation layer) {
        try {
            return Optional.of(JasperItemModels.FACTORIES.create(layer, Minecraft.getInstance().getEntityModels().bakeLayer(layer)));
        } catch (IllegalArgumentException exception) {
            LOGGER.error("Item model layer {} is not registered, the items using it render nothing", layer);
            return Optional.empty();
        }
    }
}
