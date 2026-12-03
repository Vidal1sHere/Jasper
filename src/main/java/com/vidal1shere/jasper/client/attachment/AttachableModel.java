package com.vidal1shere.jasper.client.attachment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@OnlyIn(Dist.CLIENT)
public abstract class AttachableModel extends Model {
    private final PartLookup parts;
    private final List<JasperModelAttachment> attachments = new ArrayList<>();

    protected AttachableModel(Function<ResourceLocation, RenderType> renderType, ModelPart root, String name) {
        super(renderType);
        this.parts = new PartLookup(root, name);
    }

    public PartLookup parts() {
        return parts;
    }

    // Drawn after the attachments of the JSON
    public List<JasperModelAttachment> attachments() {
        return Collections.unmodifiableList(attachments);
    }

    protected void attach(JasperModelAttachment attachment) {
        ModelAttachmentRenderer.add(attachments, attachment, parts.owner());
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        parts.root().render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
