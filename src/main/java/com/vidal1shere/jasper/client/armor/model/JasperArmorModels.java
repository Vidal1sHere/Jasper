package com.vidal1shere.jasper.client.armor.model;

import com.vidal1shere.jasper.util.ModelFactories;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// The model classes of the armor model layers
@OnlyIn(Dist.CLIENT)
public final class JasperArmorModels {
    public static final ModelFactories<AnimatedArmorModel> FACTORIES = new ModelFactories<>("Armor", AnimatedArmorModel::new);
}
