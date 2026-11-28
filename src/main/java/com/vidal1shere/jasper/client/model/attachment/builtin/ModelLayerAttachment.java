package com.vidal1shere.jasper.client.model.attachment.builtin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.model.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.model.attachment.AttachmentPlacement;
import com.vidal1shere.jasper.client.model.attachment.JasperModelAttachment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

// jasper:model_layer, a model layer drawn with a texture of its own
@OnlyIn(Dist.CLIENT)
public class ModelLayerAttachment extends JasperModelAttachment {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Codec<ModelLayerLocation> LAYER_CODEC = Codec.STRING.comapFlatMap(ModelLayerAttachment::layer, layer -> layer.getModel() + "#" + layer.getLayer());
    public static final MapCodec<ModelLayerAttachment> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            AttachmentPlacement.CODEC.forGetter(JasperModelAttachment::placement),
            LAYER_CODEC.fieldOf("model").forGetter(ModelLayerAttachment::model),
            ResourceLocation.CODEC.fieldOf("texture").forGetter(ModelLayerAttachment::texture)
    ).apply(instance, ModelLayerAttachment::new));

    private final ModelLayerLocation model;
    private final ResourceLocation texture;
    @Nullable
    private ModelPart root;
    @Nullable
    private PartLookup parts;
    private boolean missing;

    public ModelLayerAttachment(AttachmentPlacement placement, ModelLayerLocation model, ResourceLocation texture) {
        super(placement);
        this.model = model;
        this.texture = texture;
    }

    public ModelLayerLocation model() {
        return model;
    }

    public ResourceLocation texture() {
        return texture;
    }

    @Override
    public ResourceLocation texture(AttachmentContext context) {
        return texture;
    }

    @Override
    public void render(AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ModelPart part = root();
        if (part == null) {
            return;
        }
        poseStack.pushPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        part.render(poseStack, ItemRenderer.getFoilBufferDirect(buffer, RenderType.entityCutoutNoCull(texture), false, hasFoil(context)), packedLight, packedOverlay);
        poseStack.popPose();
    }

    @Nullable
    @Override
    public ModelPart part(String name) {
        return root() != null && parts.has(name) ? parts.part(name) : null;
    }

    @Override
    public void resetParts() {
        if (root != null) {
            root.getAllParts().forEach(ModelPart::resetPose);
        }
    }

    @Nullable
    private ModelPart root() {
        if (root == null && !missing) {
            try {
                root = Minecraft.getInstance().getEntityModels().bakeLayer(model);
                parts = new PartLookup(root, model.toString());
            } catch (IllegalArgumentException exception) {
                missing = true;
                LOGGER.error("Model layer {} of attachment '{}' is not registered, it renders nothing", model, name());
            }
        }
        return root;
    }

    private static DataResult<ModelLayerLocation> layer(String value) {
        int split = value.indexOf('#');
        String id = split < 0 ? value : value.substring(0, split);
        String layer = split < 0 ? "main" : value.substring(split + 1);
        return ResourceLocation.read(id).map(location -> new ModelLayerLocation(location, layer));
    }
}
