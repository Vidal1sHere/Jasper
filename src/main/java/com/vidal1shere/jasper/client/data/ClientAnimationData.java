package com.vidal1shere.jasper.client.data;

import com.vidal1shere.jasper.client.loading.JasperAnimationLoader;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.Layer;
import com.vidal1shere.jasper.layer.LayerKey;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

@OnlyIn(Dist.CLIENT)
public final class ClientAnimationData {
    private final Map<LayerKey, LayerState> tracks = new HashMap<>();
    private final Map<AnimationTarget, Item> held = new EnumMap<>(AnimationTarget.class);

    public LayerState track(AnimationTarget target, Layer layer, JasperAnimationLoader loader) {
        return tracks.computeIfAbsent(new LayerKey(target, layer), key -> new LayerState(loader));
    }

    @Nullable
    public LayerState existing(AnimationTarget target, Layer layer) {
        return tracks.get(new LayerKey(target, layer));
    }

    public boolean swapped(AnimationTarget target, Item item) {
        Item last = held.put(target, item);
        return last != null && last != item;
    }

    public void forEach(BiConsumer<LayerKey, LayerState> action) {
        tracks.forEach(action);
    }
}
