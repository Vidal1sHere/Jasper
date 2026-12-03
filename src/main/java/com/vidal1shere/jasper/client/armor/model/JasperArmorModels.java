package com.vidal1shere.jasper.client.armor.model;

import com.mojang.logging.LogUtils;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.util.ModelFactories;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// The model classes of the armor model layers, and the models baked from them
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class JasperArmorModels {
    public static final ModelFactories<AnimatedArmorModel> FACTORIES = new ModelFactories<>("Armor", AnimatedArmorModel::new);
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ModelLayerLocation, Optional<AnimatedArmorModel>> MODELS = new HashMap<>();

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MODELS.clear());
    }

    // Null when the layer is not registered, logged once per reload
    @Nullable
    public static AnimatedArmorModel baked(ModelLayerLocation layer) {
        return MODELS.computeIfAbsent(layer, JasperArmorModels::bake).orElse(null);
    }

    private static Optional<AnimatedArmorModel> bake(ModelLayerLocation layer) {
        try {
            return Optional.of(FACTORIES.create(layer, Minecraft.getInstance().getEntityModels().bakeLayer(layer)));
        } catch (IllegalArgumentException exception) {
            LOGGER.error("Armor model layer {} is not registered, the armor using it renders nothing", layer);
            return Optional.empty();
        }
    }
}
