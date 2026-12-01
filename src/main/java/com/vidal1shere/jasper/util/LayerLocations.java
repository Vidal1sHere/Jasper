package com.vidal1shere.jasper.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// "<namespace>:<path>#<layer>", the layer main by default
@OnlyIn(Dist.CLIENT)
public final class LayerLocations {
    public static final Codec<ModelLayerLocation> CODEC = Codec.STRING.comapFlatMap(LayerLocations::parse, layer -> layer.getModel() + "#" + layer.getLayer());

    public static DataResult<ModelLayerLocation> parse(String value) {
        int split = value.indexOf('#');
        String id = split < 0 ? value : value.substring(0, split);
        String layer = split < 0 ? "main" : value.substring(split + 1);
        return ResourceLocation.read(id).map(location -> new ModelLayerLocation(location, layer));
    }
}
