package com.vidal1shere.jasper.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.model.attachment.JasperModelAttachment;
import com.vidal1shere.jasper.client.model.attachment.ModelAttachmentRenderer;
import com.vidal1shere.jasper.entity.AnimatedEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.util.ArrayList;
import java.util.List;

// Subclasses call super.setupAnim first and add their own logic after it
@OnlyIn(Dist.CLIENT)
public abstract class AnimatedModel<T extends LivingEntity & AnimatedEntity> extends HierarchicalModel<T> {
    private final PartLookup parts;
    private final List<JasperModelAttachment> attached = new ArrayList<>();
    @Nullable
    private ModelAttachmentRenderer attachments;

    protected AnimatedModel(ModelPart root) {
        this.parts = new PartLookup(root, getClass().getSimpleName());
    }

    @Override
    public ModelPart root() {
        return parts.root();
    }

    public abstract ModelPart head();

    protected void attach(JasperModelAttachment attachment) {
        if (attachments != null) {
            throw new IllegalStateException(parts.owner() + " attaches " + attachment.name() + " after its attachments were used");
        }
        ModelAttachmentRenderer.add(attached, attachment, parts.owner());
    }

    public ModelAttachmentRenderer attachments() {
        if (attachments == null) {
            attachments = new ModelAttachmentRenderer(parts, attached);
        }
        return attachments;
    }

    public PartLookup parts() {
        return parts;
    }

    @Nullable
    public ModelPart part(String bone) {
        return parts.part(bone);
    }

    @Nullable
    public Matrix4f matrix(Matrix4fc base, String bone) {
        return parts.matrix(base, bone);
    }

    @Nullable
    public List<ModelPart> chain(String bone) {
        return parts.chain(bone);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        EntityAdapter.captureLocators(this, poseStack);
        super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, color);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        attachments().resetPoses();
        EntityAdapter.apply(entity, this, ageInTicks, netHeadYaw, headPitch);
    }
}
