package com.vidal1shere.jasper.client.armor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.vidal1shere.jasper.client.player.PlayerBones;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Map;
import java.util.Set;

// The root children of an armor model, each following one part of the humanoid model
@OnlyIn(Dist.CLIENT)
public final class ArmorBones {
    public static final String HEAD = PlayerBones.HEAD;
    public static final String TORSO = PlayerBones.TORSO;
    public static final String WAIST = "waist";
    public static final String RIGHT_ARM = PlayerBones.RIGHT_ARM;
    public static final String LEFT_ARM = PlayerBones.LEFT_ARM;
    public static final String RIGHT_LEG = PlayerBones.RIGHT_LEG;
    public static final String LEFT_LEG = PlayerBones.LEFT_LEG;
    public static final String RIGHT_BOOT = "right_boot";
    public static final String LEFT_BOOT = "left_boot";

    public static final List<String> ALL = List.of(HEAD, TORSO, WAIST, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG, RIGHT_BOOT, LEFT_BOOT);
    public static final Codec<String> CODEC = Codec.STRING.validate(bone -> ALL.contains(bone) ? DataResult.success(bone) : DataResult.error(() -> "unknown armor bone '" + bone + "', expected one of " + ALL));

    private static final Map<EquipmentSlot, Set<String>> DEFAULTS = Map.of(
            EquipmentSlot.HEAD, Set.of(HEAD),
            EquipmentSlot.CHEST, Set.of(TORSO, RIGHT_ARM, LEFT_ARM),
            EquipmentSlot.LEGS, Set.of(WAIST, RIGHT_LEG, LEFT_LEG),
            EquipmentSlot.FEET, Set.of(RIGHT_BOOT, LEFT_BOOT));

    public static Set<String> defaults(EquipmentSlot slot) {
        return DEFAULTS.getOrDefault(slot, Set.of());
    }

    // The player bone an armor bone rides, the name afterimage bones use
    public static String playerBone(String bone) {
        return switch (bone) {
            case WAIST -> TORSO;
            case RIGHT_BOOT -> RIGHT_LEG;
            case LEFT_BOOT -> LEFT_LEG;
            default -> bone;
        };
    }

    public static ModelPart part(HumanoidModel<?> model, String bone) {
        return switch (bone) {
            case HEAD -> model.head;
            case TORSO, WAIST -> model.body;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_LEG, RIGHT_BOOT -> model.rightLeg;
            case LEFT_LEG, LEFT_BOOT -> model.leftLeg;
            default -> throw new IllegalArgumentException("Unknown armor bone " + bone);
        };
    }
}
