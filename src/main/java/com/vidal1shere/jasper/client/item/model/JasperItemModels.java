package com.vidal1shere.jasper.client.item.model;

import com.vidal1shere.jasper.util.ModelFactories;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// The model classes of the item model layers
@OnlyIn(Dist.CLIENT)
public final class JasperItemModels {
    public static final ModelFactories<AnimatedItemModel> FACTORIES = new ModelFactories<>("Item", AnimatedItemModel::new);
}
