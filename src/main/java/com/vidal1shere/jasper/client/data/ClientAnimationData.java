package com.vidal1shere.jasper.client.data;

import com.vidal1shere.jasper.client.loading.JasperAnimationLoader;
import com.vidal1shere.jasper.data.AnimationClock;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.layer.Layer;
import com.vidal1shere.jasper.layer.LayerKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

@OnlyIn(Dist.CLIENT)
public final class ClientAnimationData {
    private final IAttachmentHolder entity;
    private final Map<LayerKey, LayerState> tracks = new HashMap<>();

    public ClientAnimationData(IAttachmentHolder entity) {
        this.entity = entity;
    }

    public LayerState track(AnimationTarget target, Layer layer, JasperAnimationLoader loader) {
        return tracks.computeIfAbsent(new LayerKey(target, layer), key -> new LayerState(loader, this::clock));
    }

    @Nullable
    public LayerState existing(AnimationTarget target, Layer layer) {
        return tracks.get(new LayerKey(target, layer));
    }

    // The server owns it, synced with the entity
    public AnimationClock clock() {
        return AnimationClock.of(entity);
    }

    public void forEach(BiConsumer<LayerKey, LayerState> action) {
        tracks.forEach(action);
    }
}
