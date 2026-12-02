package com.vidal1shere.jasper.client.animation.keyframe;

import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.molang.MolangVector;
import com.vidal1shere.jasper.util.Easing;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;
import org.joml.Vector3fc;

// The value is in model units: radians, and position with Y down; the channel helpers take Blockbench units, like the JSON
@OnlyIn(Dist.CLIENT)
public record BoneKeyframe(float time, MolangVector value, Easing easing, float easingArgument) {
    public static final Vector3fc POSITION_UNITS = new Vector3f(1.0F, -1.0F, 1.0F);
    public static final Vector3fc ROTATION_UNITS = new Vector3f(Mth.DEG_TO_RAD);
    public static final Vector3fc SCALE_UNITS = new Vector3f(1.0F);

    public static BoneKeyframe of(float time, float x, float y, float z) {
        return of(time, x, y, z, Easing.LINEAR);
    }

    public static BoneKeyframe of(float time, float x, float y, float z, Easing easing) {
        return new BoneKeyframe(time, MolangVector.constant(x, y, z), easing, easing.defaultArgument());
    }

    public static BoneKeyframe rotation(float time, float x, float y, float z) {
        return rotation(time, x, y, z, Easing.LINEAR);
    }

    public static BoneKeyframe rotation(float time, float x, float y, float z, Easing easing) {
        return rotation(time, MolangVector.constant(x, y, z), easing);
    }

    public static BoneKeyframe rotation(float time, MolangVector degrees) {
        return rotation(time, degrees, Easing.LINEAR);
    }

    public static BoneKeyframe rotation(float time, MolangVector degrees, Easing easing) {
        return new BoneKeyframe(time, degrees.scaled(ROTATION_UNITS), easing, easing.defaultArgument());
    }

    public static BoneKeyframe position(float time, float x, float y, float z) {
        return position(time, x, y, z, Easing.LINEAR);
    }

    public static BoneKeyframe position(float time, float x, float y, float z, Easing easing) {
        return position(time, MolangVector.constant(x, y, z), easing);
    }

    public static BoneKeyframe position(float time, MolangVector pixels) {
        return position(time, pixels, Easing.LINEAR);
    }

    public static BoneKeyframe position(float time, MolangVector pixels, Easing easing) {
        return new BoneKeyframe(time, pixels.scaled(POSITION_UNITS), easing, easing.defaultArgument());
    }

    public static BoneKeyframe scale(float time, float x, float y, float z) {
        return scale(time, x, y, z, Easing.LINEAR);
    }

    public static BoneKeyframe scale(float time, float x, float y, float z, Easing easing) {
        return scale(time, MolangVector.constant(x, y, z), easing);
    }

    public static BoneKeyframe scale(float time, MolangVector scale) {
        return scale(time, scale, Easing.LINEAR);
    }

    public static BoneKeyframe scale(float time, MolangVector scale, Easing easing) {
        return new BoneKeyframe(time, scale, easing, easing.defaultArgument());
    }

    public Vector3f evaluate(MolangContext context, Vector3f out) {
        return value.get(context, out);
    }
}
