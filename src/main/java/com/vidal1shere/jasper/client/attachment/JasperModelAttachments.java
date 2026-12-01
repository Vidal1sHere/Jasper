package com.vidal1shere.jasper.client.attachment;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.attachment.builtin.ItemModelAttachment;
import com.vidal1shere.jasper.client.attachment.builtin.ItemStackAttachment;
import com.vidal1shere.jasper.client.attachment.builtin.ModelLayerAttachment;
import com.vidal1shere.jasper.client.attachment.builtin.PlayerArmAttachment;
import com.vidal1shere.jasper.util.JsonFields;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.GsonHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

// The kinds the "type" of a JSON attachment names; filled in the client mod constructor, before the first resource load
@OnlyIn(Dist.CLIENT)
public final class JasperModelAttachments {
    private static final Map<ResourceLocation, MapCodec<? extends JasperModelAttachment>> TYPES = new ConcurrentHashMap<>();

    public static final ResourceLocation ITEM_MODEL = register(Jasper.id("item_model"), ItemModelAttachment.CODEC);
    public static final ResourceLocation ITEM = register(Jasper.id("item"), ItemStackAttachment.CODEC);
    public static final ResourceLocation PLAYER_ARM = register(Jasper.id("player_arm"), PlayerArmAttachment.CODEC);
    public static final ResourceLocation MODEL_LAYER = register(Jasper.id("model_layer"), ModelLayerAttachment.CODEC);

    // The "attachments" object of a JSON, decode only
    public static final Codec<List<JasperModelAttachment>> CODEC = ExtraCodecs.JSON.flatXmap(json -> {
        try {
            return DataResult.success(parse(GsonHelper.convertToJsonObject(json, "attachments")));
        } catch (JsonParseException exception) {
            return DataResult.error(exception::getMessage);
        }
    }, attachments -> DataResult.error(() -> "Attachments are never encoded"));

    public static ResourceLocation register(ResourceLocation id, MapCodec<? extends JasperModelAttachment> codec) {
        if (TYPES.putIfAbsent(id, codec) != null) {
            throw new IllegalStateException("Attachment type " + id + " is already registered");
        }
        return id;
    }

    @Nullable
    public static MapCodec<? extends JasperModelAttachment> get(ResourceLocation id) {
        return TYPES.get(id);
    }

    // The map key is the attachment name; "type" names its kind, jasper:item_model by default
    public static List<JasperModelAttachment> parse(JsonObject json) {
        Map<String, JasperModelAttachment> attachments = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String field = "attachments." + entry.getKey();
            JsonObject object = GsonHelper.convertToJsonObject(entry.getValue(), field).deepCopy();
            ResourceLocation type = object.has("type") ? ResourceLocation.tryParse(GsonHelper.getAsString(object, "type")) : ITEM_MODEL;
            MapCodec<? extends JasperModelAttachment> codec = type == null ? null : get(type);
            if (codec == null) {
                throw new JsonParseException(field + ".type: unknown attachment type " + object.get("type"));
            }
            object.remove("type");
            object.addProperty("name", entry.getKey());
            Set<String> fields = codec.keys(JsonOps.INSTANCE).map(JsonElement::getAsString).collect(Collectors.toSet());
            JsonFields.check(object, fields, field);
            attachments.put(entry.getKey(), codec.codec().parse(JsonOps.INSTANCE, object).getOrThrow(message -> new JsonParseException(field + ": " + message)));
        }
        for (JasperModelAttachment attachment : attachments.values()) {
            checkChain(attachment, attachments);
        }
        return List.copyOf(attachments.values());
    }

    // An attachment whose bone is its own name sits on the model part of that name, so it never parents itself
    private static void checkChain(JasperModelAttachment attachment, Map<String, JasperModelAttachment> attachments) {
        Set<String> seen = new HashSet<>();
        JasperModelAttachment current = attachment;
        while (current != null) {
            if (!seen.add(current.name())) {
                throw new JsonParseException("attachments." + attachment.name() + ": its bone chain loops through " + current.name());
            }
            String bone = current.placement().bone();
            current = bone.equals(current.name()) ? null : attachments.get(bone);
        }
    }
}
