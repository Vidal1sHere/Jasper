package com.vidal1shere.jasper.client.render.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.attachment.AttachableModel;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/*
 * Draws the model again, at full light with an emissive shader, with the glowmask of its texture: foo.png glows with foo_glowmask.png,
 * where only the glowing pixels are opaque, like the GeckoLib glow layer. A texture without a glowmask draws nothing.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class GlowLayer implements ModelRenderLayer {
    public static final GlowLayer INSTANCE = new GlowLayer();
    private static final String SUFFIX = "_glowmask";
    private static final Map<ResourceLocation, Optional<ResourceLocation>> MASKS = new HashMap<>();

    private GlowLayer() {
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MASKS.clear());
    }

    @Override
    public void render(AttachableModel model, ResourceLocation texture, AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay,
                       int color) {
        MASKS.computeIfAbsent(texture, GlowLayer::mask).ifPresent(mask ->
                model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(mask)), LightTexture.FULL_BRIGHT, packedOverlay, color));
    }

    private static Optional<ResourceLocation> mask(ResourceLocation texture) {
        ResourceLocation mask = texture.withPath(path -> path.endsWith(".png") ? path.substring(0, path.length() - 4) + SUFFIX + ".png" : path + SUFFIX);
        return Minecraft.getInstance().getResourceManager().getResource(mask).map(resource -> mask);
    }
}
