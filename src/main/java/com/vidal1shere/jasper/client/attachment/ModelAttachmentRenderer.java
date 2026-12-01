package com.vidal1shere.jasper.client.attachment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.effect.builtin.afterimage.Afterimages;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public final class ModelAttachmentRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_CHAIN = 16;

    private final PartLookup parts;
    private final List<JasperModelAttachment> attachments;
    private final Map<String, ModelPart> poses = new HashMap<>();
    private final Set<JasperModelAttachment> loops = new HashSet<>();

    public ModelAttachmentRenderer(PartLookup parts, List<JasperModelAttachment> attachments) {
        this.parts = parts;
        this.attachments = List.copyOf(attachments);
        for (JasperModelAttachment attachment : attachments) {
            if (!parts.has(attachment.name())) {
                poses.put(attachment.name(), attachment.pose());
            } else {
                LOGGER.error("{} has an attachment named '{}' like one of its parts, its animations move the part", parts.owner(), attachment.name());
            }
        }
    }

    // The JSON ones, then the ones of the model class; a code attachment named like a JSON one is dropped
    public static ModelAttachmentRenderer of(PartLookup parts, List<JasperModelAttachment> json, List<JasperModelAttachment> code) {
        List<JasperModelAttachment> all = new ArrayList<>(json);
        for (JasperModelAttachment attachment : code) {
            if (json.stream().noneMatch(other -> other.name().equals(attachment.name()))) {
                all.add(attachment);
            } else {
                LOGGER.error("{} declares an attachment named '{}' in code and in its JSON, the JSON one is used", parts.owner(), attachment.name());
            }
        }
        return new ModelAttachmentRenderer(parts, all);
    }

    public static void add(List<JasperModelAttachment> attachments, JasperModelAttachment attachment, String owner) {
        if (attachments.stream().anyMatch(other -> other.name().equals(attachment.name()))) {
            throw new IllegalArgumentException(owner + " already has an attachment named " + attachment.name());
        }
        attachments.add(attachment);
    }

    public boolean isEmpty() {
        return attachments.isEmpty();
    }

    public void resetPoses() {
        for (JasperModelAttachment attachment : attachments) {
            attachment.pose().resetPose();
            attachment.resetParts();
        }
    }

    @Nullable
    public ModelPart bone(String bone) {
        ModelPart pose = poses.get(bone);
        if (pose != null) {
            return pose;
        }
        int split = bone.indexOf(JasperModelAttachment.PART_SEPARATOR);
        if (split >= 0) {
            String name = bone.substring(0, split);
            for (JasperModelAttachment attachment : attachments) {
                ModelPart part = attachment.name().equals(name) ? attachment.part(bone.substring(split + 1)) : null;
                if (part != null) {
                    return part;
                }
            }
        }
        return parts.part(bone);
    }

    public void render(AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        for (JasperModelAttachment attachment : attachments) {
            render(attachment, context, poseStack, buffer, packedLight, packedOverlay);
        }
    }

    public List<Afterimages.AttachmentDraw> draws(AttachmentContext context, PoseStack poseStack, int packedLight, int packedOverlay) {
        List<Afterimages.AttachmentDraw> draws = new ArrayList<>(attachments.size());
        for (JasperModelAttachment attachment : attachments) {
            draws.add(new Afterimages.AttachmentDraw(attachment.name(), attachment.texture(context), recording -> render(attachment, context, poseStack, recording, packedLight, packedOverlay)));
        }
        return draws;
    }

    private void render(JasperModelAttachment attachment, AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        poseStack.pushPose();
        if (place(attachment, poseStack, 0)) {
            attachment.render(context, poseStack, buffer, packedLight, packedOverlay);
        }
        poseStack.popPose();
    }

    // At the transform of its bone, a model part first, else another attachment, then its own placement; false when the bone does not exist, is hidden or the chain loops
    private boolean place(JasperModelAttachment attachment, PoseStack poseStack, int depth) {
        if (depth > MAX_CHAIN) {
            if (loops.add(attachment)) {
                LOGGER.error("{} has attachments whose bones loop through '{}', they are not drawn", parts.owner(), attachment.name());
            }
            return false;
        }
        AttachmentPlacement placement = attachment.placement();
        List<ModelPart> chain = parts.has(placement.bone()) ? parts.chain(placement.bone()) : null;
        if (chain != null) {
            for (ModelPart part : chain) {
                if (!part.visible) {
                    return false;
                }
                part.translateAndRotate(poseStack);
            }
            // Back to Y up at the bone
            poseStack.scale(-1.0F, -1.0F, 1.0F);
        } else {
            JasperModelAttachment parent = parent(attachment);
            if (parent == null || !place(parent, poseStack, depth + 1)) {
                return false;
            }
        }
        poseStack.translate(placement.translation().x / 16.0F, placement.translation().y / 16.0F, placement.translation().z / 16.0F);
        poseStack.mulPose(new Quaternionf().rotationXYZ(placement.rotation().x * Mth.DEG_TO_RAD, placement.rotation().y * Mth.DEG_TO_RAD, placement.rotation().z * Mth.DEG_TO_RAD));
        poseStack.scale(placement.scale(), placement.scale(), placement.scale());
        // The animated pose reads like a part's, in model space with Y down
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        attachment.pose().translateAndRotate(poseStack);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        return true;
    }

    @Nullable
    private JasperModelAttachment parent(JasperModelAttachment attachment) {
        String bone = attachment.placement().bone();
        for (JasperModelAttachment other : attachments) {
            if (other != attachment && other.name().equals(bone)) {
                return other;
            }
        }
        return null;
    }
}
