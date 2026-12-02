package com.vidal1shere.jasper.client.molang;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
@FunctionalInterface
public interface MolangValue {
    MolangValue ZERO = constant(0.0F);

    float get(MolangContext context);

    default boolean isConstant() {
        return false;
    }

    // A unit conversion, folded into a constant
    default MolangValue scaled(float factor) {
        if (factor == 1.0F) {
            return this;
        }
        if (isConstant()) {
            return constant(get(null) * factor);
        }
        return context -> get(context) * factor;
    }

    static MolangValue constant(float value) {
        return new Constant(value);
    }

    @OnlyIn(Dist.CLIENT)
    record Constant(float value) implements MolangValue {
        @Override
        public float get(MolangContext context) {
            return value;
        }

        @Override
        public boolean isConstant() {
            return true;
        }
    }
}
