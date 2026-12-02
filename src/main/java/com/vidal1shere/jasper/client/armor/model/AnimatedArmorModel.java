package com.vidal1shere.jasper.client.armor.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.armor.ArmorBones;
import com.vidal1shere.jasper.client.attachment.JasperModelAttachment;
import com.vidal1shere.jasper.client.attachment.ModelAttachmentRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public class AnimatedArmorModel extends Model {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final PartLookup parts;
    private final Map<String, ModelPart> bones = new LinkedHashMap<>();
    // The pose follow gave each armor bone this draw; the baked initial pose stays the one of the model file
    private final Map<String, PartPose> followed = new HashMap<>();
    private final List<JasperModelAttachment> attachments = new ArrayList<>();

    public AnimatedArmorModel(ModelPart root, String name) {
        super(RenderType::armorCutoutNoCull);
        this.parts = new PartLookup(root, name);
        for (String bone : ArmorBones.ALL) {
            if (root.hasChild(bone)) {
                bones.put(bone, root.getChild(bone));
            }
        }
        if (bones.isEmpty()) {
            LOGGER.warn("Armor model {} has none of the root children {}, nothing follows the body", name, ArmorBones.ALL);
        }
    }

    public PartLookup parts() {
        return parts;
    }

    // The armor bones this model has, by name
    public Set<String> bones() {
        return Collections.unmodifiableSet(bones.keySet());
    }

    // Drawn with the attachments of the armor definition, which come first
    public List<JasperModelAttachment> attachments() {
        return Collections.unmodifiableList(attachments);
    }

    protected void attach(JasperModelAttachment attachment) {
        ModelAttachmentRenderer.add(attachments, attachment, parts.owner());
    }

    // Each armor bone takes the pose of its humanoid part
    public void follow(HumanoidModel<?> body, Set<String> shown) {
        for (Map.Entry<String, ModelPart> entry : bones.entrySet()) {
            ModelPart part = ArmorBones.part(body, entry.getKey());
            ModelPart bone = entry.getValue();
            bone.copyFrom(part);
            bone.visible = part.visible && shown.contains(entry.getKey());
            if (body.young) {
                baby(bone, body, entry.getKey().equals(ArmorBones.HEAD));
            }
            followed.put(entry.getKey(), bone.storePose());
        }
    }

    // Only that arm bone shows, on the arm the first person hand draws
    public void followArm(String arm, ModelPart part) {
        for (Map.Entry<String, ModelPart> entry : bones.entrySet()) {
            ModelPart bone = entry.getValue();
            bone.copyFrom(part);
            bone.visible = entry.getKey().equals(arm);
            followed.put(entry.getKey(), bone.storePose());
        }
    }

    // An armor bone rests where follow placed it, so replace animations play on top of the body
    public PartPose rest(String bone, ModelPart part) {
        PartPose pose = bones.get(bone) == part ? followed.get(bone) : null;
        return pose != null ? pose : part.getInitialPose();
    }

    // The scale and offset AgeableListModel.renderToBuffer gives the head or the body parts of a young model, folded into the bone
    private static void baby(ModelPart bone, HumanoidModel<?> body, boolean head) {
        float scale = head ? (body.scaleHead ? 1.5F / body.babyHeadScale : 1.0F) : 1.0F / body.babyBodyScale;
        bone.x *= scale;
        bone.y = (bone.y + (head ? body.babyYHeadOffset : body.bodyYOffset)) * scale;
        bone.z = (bone.z + (head ? body.babyZHeadOffset : 0.0F)) * scale;
        bone.xScale *= scale;
        bone.yScale *= scale;
        bone.zScale *= scale;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        parts.root().render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
