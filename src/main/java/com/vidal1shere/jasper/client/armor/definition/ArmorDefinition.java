package com.vidal1shere.jasper.client.armor.definition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.armor.ArmorBones;
import com.vidal1shere.jasper.client.armor.model.AnimatedArmorModel;
import com.vidal1shere.jasper.client.attachment.JasperModelAttachment;
import com.vidal1shere.jasper.client.attachment.JasperModelAttachments;
import com.vidal1shere.jasper.client.attachment.ModelAttachmentRenderer;
import com.vidal1shere.jasper.util.LayerLocations;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public final class ArmorDefinition {
    // The outer skin layers of the player model
    public static final List<String> SKIN_LAYERS = List.of("hat", "jacket", "right_sleeve", "left_sleeve", "right_pants", "left_pants");
    private static final Codec<String> SKIN_LAYER = Codec.STRING.validate(layer -> SKIN_LAYERS.contains(layer) ? DataResult.success(layer) : DataResult.error(() -> "unknown skin layer '" + layer + "', expected one of " + SKIN_LAYERS));
    private static final Codec<EquipmentSlot> ARMOR_SLOT = EquipmentSlot.CODEC.validate(slot -> slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR ? DataResult.success(slot) : DataResult.error(() -> "not an armor slot '" + slot.getSerializedName() + "', expected head, chest, legs or feet"));

    public static final MapCodec<ArmorDefinition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LayerLocations.CODEC.fieldOf("model").forGetter(ArmorDefinition::model),
            ResourceLocation.CODEC.fieldOf("texture").forGetter(ArmorDefinition::texture),
            ArmorBones.CODEC.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("bones").forGetter(definition -> definition.bones),
            JasperModelAttachments.CODEC.optionalFieldOf("attachments", List.of()).forGetter(definition -> definition.attachments),
            Codec.BOOL.optionalFieldOf("first_person", false).forGetter(ArmorDefinition::firstPerson),
            Codec.unboundedMap(ARMOR_SLOT, SKIN_LAYER.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf)).<Map<EquipmentSlot, Set<String>>>xmap(Map::copyOf, Map::copyOf).optionalFieldOf("hide", Map.of()).forGetter(definition -> definition.hide)
    ).apply(instance, ArmorDefinition::new));

    private final ModelLayerLocation model;
    private final ResourceLocation texture;
    private final Optional<Set<String>> bones;
    private final List<JasperModelAttachment> attachments;
    private final boolean firstPerson;
    private final Map<EquipmentSlot, Set<String>> hide;
    private final Map<AnimatedArmorModel, ModelAttachmentRenderer> resolved = new IdentityHashMap<>();

    public ArmorDefinition(ModelLayerLocation model, ResourceLocation texture, Optional<Set<String>> bones, List<JasperModelAttachment> attachments, boolean firstPerson, Map<EquipmentSlot, Set<String>> hide) {
        this.model = model;
        this.texture = texture;
        this.bones = bones;
        this.attachments = attachments;
        this.firstPerson = firstPerson;
        this.hide = hide;
    }

    public ModelLayerLocation model() {
        return model;
    }

    public ResourceLocation texture() {
        return texture;
    }

    // The arm bones of a chestplate also draw on the first person arm, off by default
    public boolean firstPerson() {
        return firstPerson;
    }

    // The skin layers hidden while the piece of that slot is worn, so they do not poke through it
    public Set<String> hide(EquipmentSlot slot) {
        return hide.getOrDefault(slot, Set.of());
    }

    public Set<String> bones(EquipmentSlot slot) {
        return bones.orElse(ArmorBones.defaults(slot));
    }

    public ModelAttachmentRenderer attachments(AnimatedArmorModel model) {
        return resolved.computeIfAbsent(model, armor -> ModelAttachmentRenderer.of(armor.parts(), attachments, armor.attachments()));
    }
}
