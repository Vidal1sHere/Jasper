package com.vidal1shere.jasper.util;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

@OnlyIn(Dist.CLIENT)
public final class ModelFactories<M> {
    private final String kind;
    private final BiFunction<ModelPart, String, M> plain;
    private final Map<ModelLayerLocation, BiFunction<ModelPart, String, M>> factories = new ConcurrentHashMap<>();

    public ModelFactories(String kind, BiFunction<ModelPart, String, M> plain) {
        this.kind = kind;
        this.plain = plain;
    }

    public void register(ModelLayerLocation layer, BiFunction<ModelPart, String, M> factory) {
        if (factories.putIfAbsent(layer, factory) != null) {
            throw new IllegalStateException(kind + " model layer " + layer + " already has a model class");
        }
    }

    public M create(ModelLayerLocation layer, ModelPart root) {
        return factories.getOrDefault(layer, plain).apply(root, layer.toString());
    }
}
