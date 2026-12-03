package com.vidal1shere.jasper.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Set;
import java.util.stream.Collectors;

@OnlyIn(Dist.CLIENT)
public final class JsonFields {
    // The fields a map codec reads
    public static Set<String> keys(MapCodec<?> codec) {
        return codec.keys(JsonOps.INSTANCE).map(JsonElement::getAsString).collect(Collectors.toSet());
    }

    public static void check(JsonObject json, Set<String> allowed, String field) {
        for (String key : json.keySet()) {
            if (!allowed.contains(key)) {
                throw new JsonParseException((field.isEmpty() ? "" : field + ".") + key + ": unknown field, expected one of " + allowed);
            }
        }
    }
}
