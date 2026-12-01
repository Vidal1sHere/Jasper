package com.vidal1shere.jasper.client.armor.definition;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.util.JsonFields;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Jasper.MOD_ID, value = Dist.CLIENT)
public final class ArmorDefinitions extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String DIRECTORY = "jasper/armor";
    private static final Set<String> FIELDS = ArmorDefinition.CODEC.keys(JsonOps.INSTANCE).map(JsonElement::getAsString).collect(Collectors.toSet());

    public static final ArmorDefinitions INSTANCE = new ArmorDefinitions();

    private final Set<ResourceLocation> missing = new HashSet<>();
    private Map<ResourceLocation, ArmorDefinition> definitions = Map.of();

    private ArmorDefinitions() {
        super(new Gson(), DIRECTORY);
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(INSTANCE);
    }

    // Null without a file, so the armor renders like vanilla
    @Nullable
    public ArmorDefinition get(ResourceLocation id) {
        ArmorDefinition definition = definitions.get(id);
        if (definition == null && missing.add(id)) {
            LOGGER.warn("Armor {} has no definition at assets/{}/{}/{}.json, it renders like vanilla armor", id, id.getNamespace(), DIRECTORY, id.getPath());
        }
        return definition;
    }

    public int reload(ResourceManager manager) {
        apply(prepare(manager, InactiveProfiler.INSTANCE), manager, InactiveProfiler.INSTANCE);
        return definitions.size();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, ArmorDefinition> loaded = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                JsonObject object = GsonHelper.convertToJsonObject(json, "armor definition");
                JsonFields.check(object, FIELDS, "");
                loaded.put(id, ArmorDefinition.CODEC.codec().parse(JsonOps.INSTANCE, object).getOrThrow(JsonParseException::new));
            } catch (RuntimeException exception) {
                LOGGER.error("Armor definition {} failed to load: {}", id, exception.getMessage());
            }
        });
        definitions = Map.copyOf(loaded);
        missing.clear();
    }
}
