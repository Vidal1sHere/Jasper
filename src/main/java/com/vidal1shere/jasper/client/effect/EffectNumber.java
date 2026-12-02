package com.vidal1shere.jasper.client.effect;

import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.molang.MolangValue;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// A number of an effect: a constant, checked when loaded, or a molang expression, taken when the effect starts and kept in range
@OnlyIn(Dist.CLIENT)
public record EffectNumber(MolangValue value, float min, float max) {
    public static EffectNumber of(float value) {
        return of(MolangValue.constant(value));
    }

    public static EffectNumber of(MolangValue value) {
        return new EffectNumber(value, -Float.MAX_VALUE, Float.MAX_VALUE);
    }

    public float get(MolangContext context) {
        return Mth.clamp(value.get(context), min, max);
    }

    public int round(MolangContext context) {
        return Math.round(get(context));
    }
}
