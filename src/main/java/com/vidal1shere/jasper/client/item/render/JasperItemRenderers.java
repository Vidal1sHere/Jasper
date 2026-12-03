package com.vidal1shere.jasper.client.item.render;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// The renderer of each item, registered in client setup; items without one use the default renderer
@OnlyIn(Dist.CLIENT)
public final class JasperItemRenderers {
    private static final JasperItemRenderer DEFAULT = new JasperItemRenderer();
    private static final Map<Item, JasperItemRenderer> RENDERERS = new ConcurrentHashMap<>();

    public static void register(ItemLike item, JasperItemRenderer renderer) {
        if (RENDERERS.putIfAbsent(item.asItem(), renderer) != null) {
            throw new IllegalArgumentException("Item " + item.asItem() + " already has a jasper renderer");
        }
    }

    public static JasperItemRenderer get(Item item) {
        return RENDERERS.getOrDefault(item, DEFAULT);
    }
}
