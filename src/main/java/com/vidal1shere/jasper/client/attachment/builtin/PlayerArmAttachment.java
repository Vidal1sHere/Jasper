package com.vidal1shere.jasper.client.attachment.builtin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.armor.render.JasperArmorRenderers;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.attachment.AttachmentPlacement;
import com.vidal1shere.jasper.client.attachment.JasperModelAttachment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import java.util.EnumMap;
import java.util.Map;

/*
 * jasper:player_arm, the arm and sleeve of the player model of the holder, with its skin, first person only (in third person the
 * player model has its own arm). The shoulder pivot sits at the attachment; without a player holder, the default wide skin.
 * With armor, the arm of a worn Jasper chestplate draws over it.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public class PlayerArmAttachment extends JasperModelAttachment {
    public static final MapCodec<PlayerArmAttachment> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            AttachmentPlacement.CODEC.forGetter(JasperModelAttachment::placement),
            HumanoidArm.CODEC.fieldOf("arm").forGetter(PlayerArmAttachment::arm),
            Codec.BOOL.optionalFieldOf("armor", true).forGetter(PlayerArmAttachment::armor)
    ).apply(instance, PlayerArmAttachment::new));

    private static final Map<PlayerSkin.Model, ModelPart> MESHES = new EnumMap<>(PlayerSkin.Model.class);

    private final HumanoidArm arm;
    private final boolean armor;

    public PlayerArmAttachment(AttachmentPlacement placement, HumanoidArm arm) {
        this(placement, arm, true);
    }

    public PlayerArmAttachment(AttachmentPlacement placement, HumanoidArm arm, boolean armor) {
        super(placement);
        this.arm = arm;
        this.armor = armor;
    }

    public HumanoidArm arm() {
        return arm;
    }

    public boolean armor() {
        return armor;
    }

    @Override
    public void render(AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!context.displayContext().firstPerson()) {
            return;
        }
        AbstractClientPlayer player = context.holder() instanceof AbstractClientPlayer holder ? holder : null;
        ResourceLocation texture = texture(context);
        ModelPart mesh = MESHES.computeIfAbsent(player != null ? player.getSkin().model() : PlayerSkin.Model.WIDE, PlayerArmAttachment::bake);
        boolean left = arm == HumanoidArm.LEFT;
        ModelPart armPart = mesh.getChild(left ? PartNames.LEFT_ARM : PartNames.RIGHT_ARM);
        ModelPart sleevePart = mesh.getChild(left ? "left_sleeve" : "right_sleeve");
        sleevePart.visible = player == null || player.isModelPartShown(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE) && !(armor && JasperArmorRenderers.coversSleeve(player, arm));
        poseStack.pushPose();
        // Back to model space, Y down, where the arm hangs from its shoulder pivot
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        armPart.render(poseStack, buffer.getBuffer(RenderType.entitySolid(texture)), packedLight, OverlayTexture.NO_OVERLAY);
        sleevePart.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(texture)), packedLight, OverlayTexture.NO_OVERLAY);
        if (armor && player != null) {
            JasperArmorRenderers.renderArm(player, arm, armPart, poseStack, buffer, packedLight);
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation texture(AttachmentContext context) {
        return context.holder() instanceof AbstractClientPlayer player ? player.getSkin().texture() : DefaultPlayerSkin.getDefaultTexture();
    }

    // The arms rest at the shoulder pivot with no rotation, the pose the attachment draws them in
    private static ModelPart bake(PlayerSkin.Model model) {
        ModelPart mesh = Minecraft.getInstance().getEntityModels().bakeLayer(model == PlayerSkin.Model.SLIM ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER);
        mesh.getAllParts().forEach(part -> part.loadPose(PartPose.ZERO));
        return mesh;
    }

    // Baked again from the layer definitions of each resource load
    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MESHES.clear());
    }
}
