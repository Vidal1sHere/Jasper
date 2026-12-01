package com.vidal1shere.jasper.client.item.model;

import com.google.gson.JsonParseException;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.attachment.JasperModelAttachments;
import com.vidal1shere.jasper.client.attachment.JasperModelAttachment;
import com.vidal1shere.jasper.util.LayerLocations;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import java.util.List;
import java.util.function.Function;

// "model" is "<namespace>:<path>#<layer>", the layer main by default
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public record AnimatedItemGeometry(ModelLayerLocation model, ResourceLocation texture, List<JasperModelAttachment> attachments) implements IUnbakedGeometry<AnimatedItemGeometry> {
    public static final ResourceLocation LOADER_ID = Jasper.id("animated");
    public static final IGeometryLoader<AnimatedItemGeometry> LOADER = (json, context) -> new AnimatedItemGeometry(layer(GsonHelper.getAsString(json, "model")), parse(GsonHelper.getAsString(json, "texture")), json.has("attachments") ? JasperModelAttachments.parse(GsonHelper.getAsJsonObject(json, "attachments")) : List.of());

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(LOADER_ID, LOADER);
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        for (JasperModelAttachment attachment : attachments) {
            attachment.resolveParents(modelGetter);
        }
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides overrides) {
        TextureAtlasSprite particle = spriteGetter.apply(context.getMaterial("particle"));
        for (JasperModelAttachment attachment : attachments) {
            attachment.bake(baker, spriteGetter);
        }
        return new JasperItemModel(model, texture, attachments, context.getTransforms(), overrides, particle, context.useBlockLight());
    }

    private static ModelLayerLocation layer(String value) {
        return LayerLocations.parse(value).getOrThrow(message -> new JsonParseException("Invalid model '" + value + "' in a " + LOADER_ID + " model: " + message));
    }

    private static ResourceLocation parse(String value) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            throw new JsonParseException("Invalid id '" + value + "' in a " + LOADER_ID + " model");
        }
        return id;
    }
}
