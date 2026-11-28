package com.vidal1shere.jasper.client.item.model;

import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.client.model.attachment.JasperModelAttachment;
import com.vidal1shere.jasper.client.model.attachment.ModelAttachmentRenderer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BuiltInModel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class JasperItemModel extends BuiltInModel {
    private static final Logger LOGGER = LogUtils.getLogger();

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

    // The JSON ones, then the ones of the model class; a code attachment named like a JSON one is dropped
    private ModelAttachmentRenderer resolve(AnimatedItemModel model) {
        List<JasperModelAttachment> all = new ArrayList<>(attachments);
        for (JasperModelAttachment attachment : model.attachments()) {
            if (attachments.stream().noneMatch(other -> other.name().equals(attachment.name()))) {
                all.add(attachment);
            } else {
                LOGGER.error("{} declares an attachment named '{}' in code and in its item JSON, the JSON one is used", model.parts().owner(), attachment.name());
            }
        }
        return new ModelAttachmentRenderer(model.parts(), all);
    }
}
