package com.vidal1shere.jasper.client.item.model;

import com.vidal1shere.jasper.client.attachment.JasperModelAttachment;
import com.vidal1shere.jasper.client.attachment.ModelAttachmentRenderer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BuiltInModel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class JasperItemModel extends BuiltInModel {
    private final ModelLayerLocation model;
    private final ResourceLocation texture;
    private final List<JasperModelAttachment> attachments;
    private final Map<AnimatedItemModel, ModelAttachmentRenderer> resolved = new IdentityHashMap<>();

    public JasperItemModel(ModelLayerLocation model, ResourceLocation texture, List<JasperModelAttachment> attachments, ItemTransforms transforms, ItemOverrides overrides, TextureAtlasSprite particle, boolean usesBlockLight) {
        super(transforms, overrides, particle, usesBlockLight);
        this.model = model;
        this.texture = texture;
        this.attachments = attachments;
    }

    public ModelAttachmentRenderer attachments(AnimatedItemModel model) {
        return resolved.computeIfAbsent(model, this::resolve);
    }

    public ModelLayerLocation model() {
        return model;
    }

    public ResourceLocation texture() {
        return texture;
    }

    private ModelAttachmentRenderer resolve(AnimatedItemModel model) {
        return ModelAttachmentRenderer.of(model.parts(), attachments, model.attachments());
    }
}
