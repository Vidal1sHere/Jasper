package com.vidal1shere.jasper.client.armor.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.client.animation.pose.PartLookup;
import com.vidal1shere.jasper.client.armor.ArmorBones;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public class AnimatedArmorModel extends Model {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final PartLookup parts;
    private final Map<String, ModelPart> bones = new LinkedHashMap<>();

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

    // Each armor bone takes the pose of its humanoid part, hidden when the piece does not show it or the part is hidden
    public void follow(HumanoidModel<?> body, Set<String> shown) {
        for (Map.Entry<String, ModelPart> entry : bones.entrySet()) {
            ModelPart part = ArmorBones.part(body, entry.getKey());
            ModelPart bone = entry.getValue();
            bone.copyFrom(part);
            bone.visible = part.visible && shown.contains(entry.getKey());
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        parts.root().render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
