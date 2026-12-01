package com.vidal1shere.jasper.client.armor.definition;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.armor.ArmorBones;
import com.vidal1shere.jasper.util.LayerLocations;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public record ArmorDefinition(ModelLayerLocation model, ResourceLocation texture, Optional<Set<String>> bones) {
    public static final MapCodec<ArmorDefinition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LayerLocations.CODEC.fieldOf("model").forGetter(ArmorDefinition::model),
            ResourceLocation.CODEC.fieldOf("texture").forGetter(ArmorDefinition::texture),
            ArmorBones.CODEC.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("bones").forGetter(ArmorDefinition::bones)
    ).apply(instance, ArmorDefinition::new));

    public Set<String> bones(EquipmentSlot slot) {
        return bones.orElse(ArmorBones.defaults(slot));
    }
}
