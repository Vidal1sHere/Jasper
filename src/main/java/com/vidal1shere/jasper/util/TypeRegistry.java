package com.vidal1shere.jasper.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.vidal1shere.jasper.Jasper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// The kinds a "type" field of a JSON names, like the effect and the model attachment types
@OnlyIn(Dist.CLIENT)
public final class TypeRegistry<T> {
    private final String kind;
    private final Map<ResourceLocation, MapCodec<? extends T>> types = new ConcurrentHashMap<>();

    public TypeRegistry(String kind) {
        this.kind = kind;
    }

    public ResourceLocation register(ResourceLocation id, MapCodec<? extends T> codec) {
        if (types.putIfAbsent(id, codec) != null) {
            throw new IllegalStateException(kind + " type " + id + " is already registered");
        }
        return id;
    }

    @Nullable
    public MapCodec<? extends T> get(ResourceLocation id) {
        return types.get(id);
    }

    public Set<ResourceLocation> ids() {
        return Set.copyOf(types.keySet());
    }

    /*
     * The type is in the jasper namespace when it names none, and the fallback when the object has no "type" (required without one).
     * The extra fields are the ones the caller reads besides the codec.
     */
    public T decode(JsonObject json, String field, @Nullable ResourceLocation fallback, Set<String> extra) {
        if (!json.has("type") && fallback == null) {
            throw new JsonParseException(field + ".type: missing, expected one of " + ids());
        }
        String name = json.has("type") ? GsonHelper.getAsString(json, "type") : fallback.toString();
        ResourceLocation type = name.indexOf(':') < 0 ? ResourceLocation.tryBuild(Jasper.MOD_ID, name) : ResourceLocation.tryParse(name);
        MapCodec<? extends T> codec = type == null ? null : types.get(type);
        if (codec == null) {
            throw new JsonParseException(field + ".type: unknown " + kind + " type '" + name + "', expected one of " + ids());
        }
        Set<String> allowed = new HashSet<>(JsonFields.keys(codec));
        allowed.addAll(extra);
        allowed.add("type");
        JsonFields.check(json, allowed, field);
        return codec.codec().parse(JsonOps.INSTANCE, json).getOrThrow(message -> new JsonParseException(field + ": " + message));
    }
}
