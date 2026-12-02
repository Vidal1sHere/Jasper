package com.vidal1shere.jasper.client.effect;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.vidal1shere.jasper.client.molang.MolangParser;
import com.vidal1shere.jasper.client.molang.MolangValue;
import com.vidal1shere.jasper.client.molang.MolangVector;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

// Effect numbers that take a number or a molang string
@OnlyIn(Dist.CLIENT)
public final class EffectCodecs {
    public static Codec<EffectNumber> number(float min, float max) {
        return Codec.either(Codec.FLOAT, Codec.STRING).flatXmap(
                either -> either.map(value -> constant(value, min, max), expression -> expression(expression, min, max)),
                number -> number.value() instanceof MolangValue.Constant constant
                        ? DataResult.success(Either.left(constant.value()))
                        : DataResult.error(() -> "a molang number is not written back"));
    }

    public static Codec<EffectNumber> integer(int min, int max) {
        return number(min, max).validate(number -> number.value() instanceof MolangValue.Constant constant && constant.value() != Math.rint(constant.value())
                ? DataResult.error(() -> "expected a whole number, got " + constant.value())
                : DataResult.success(number));
    }

    public static Codec<MolangVector> vector() {
        return number(-Float.MAX_VALUE, Float.MAX_VALUE).listOf(3, 3).xmap(
                list -> new MolangVector(list.get(0).value(), list.get(1).value(), list.get(2).value()),
                vector -> List.of(EffectNumber.of(vector.x()), EffectNumber.of(vector.y()), EffectNumber.of(vector.z())));
    }

    private static DataResult<EffectNumber> constant(float value, float min, float max) {
        if (value < min || value > max) {
            return DataResult.error(() -> "value " + value + " outside of range [" + min + ":" + max + "]");
        }
        return DataResult.success(new EffectNumber(MolangValue.constant(value), min, max));
    }

    private static DataResult<EffectNumber> expression(String expression, float min, float max) {
        MolangValue value;
        try {
            value = MolangParser.parse(expression);
        } catch (IllegalArgumentException e) {
            return DataResult.error(() -> "invalid molang '" + expression + "': " + e.getMessage());
        }
        if (value.isConstant()) {
            return constant(value.get(null), min, max);
        }
        return DataResult.success(new EffectNumber(value, min, max));
    }
}
