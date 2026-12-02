package com.vidal1shere.jasper.client.molang;

import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@OnlyIn(Dist.CLIENT)
public record MolangVector(MolangValue x, MolangValue y, MolangValue z) {
    public static final MolangVector ZERO = constant(0.0F, 0.0F, 0.0F);

    public static MolangVector constant(float x, float y, float z) {
        return new MolangVector(MolangValue.constant(x), MolangValue.constant(y), MolangValue.constant(z));
    }

    public static MolangVector constant(Vec3 vector) {
        return constant((float) vector.x, (float) vector.y, (float) vector.z);
    }

    public boolean isConstant() {
        return x.isConstant() && y.isConstant() && z.isConstant();
    }

    public MolangVector scaled(Vector3fc units) {
        return new MolangVector(x.scaled(units.x()), y.scaled(units.y()), z.scaled(units.z()));
    }

    public Vector3f get(MolangContext context, Vector3f out) {
        return out.set(x.get(context), y.get(context), z.get(context));
    }

    public Vec3 get(MolangContext context) {
        return new Vec3(x.get(context), y.get(context), z.get(context));
    }
}
