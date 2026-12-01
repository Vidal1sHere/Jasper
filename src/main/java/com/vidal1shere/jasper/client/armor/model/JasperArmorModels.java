package com.vidal1shere.jasper.client.armor.model;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

// The model class of an armor model layer, like JasperItemModels; a layer without one gets the plain AnimatedArmorModel
@OnlyIn(Dist.CLIENT)
public final class JasperArmorModels {
    private static final Map<ModelLayerLocation, BiFunction<ModelPart, String, AnimatedArmorModel>> FACTORIES = new ConcurrentHashMap<>();

    public static void register(ModelLayerLocation layer, BiFunction<ModelPart, String, AnimatedArmorModel> factory) {
        if (FACTORIES.putIfAbsent(layer, factory) != null) {
            throw new IllegalStateException("Armor model layer " + layer + " already has a model class");
        }
    }

    public static AnimatedArmorModel create(ModelLayerLocation layer, ModelPart root) {
        return FACTORIES.getOrDefault(layer, AnimatedArmorModel::new).apply(root, layer.toString());
    }
}
