package com.vidal1shere.jasper.client.attachment;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.attachment.builtin.ItemModelAttachment;
import com.vidal1shere.jasper.client.attachment.builtin.ItemStackAttachment;
import com.vidal1shere.jasper.client.attachment.builtin.ModelLayerAttachment;
import com.vidal1shere.jasper.client.attachment.builtin.PlayerArmAttachment;
import com.vidal1shere.jasper.util.ParentChains;
import com.vidal1shere.jasper.util.TypeRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.GsonHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The kinds the "type" of a JSON attachment names; the built-in ones register when the class first loads, mods register theirs in the client mod constructor, before the first resource load
@OnlyIn(Dist.CLIENT)
public final class JasperModelAttachments {
    public static final TypeRegistry<JasperModelAttachment> TYPES = new TypeRegistry<>("Attachment");

    public static final ResourceLocation ITEM_MODEL = TYPES.register(Jasper.id("item_model"), ItemModelAttachment.CODEC);
    public static final ResourceLocation ITEM = TYPES.register(Jasper.id("item"), ItemStackAttachment.CODEC);
    public static final ResourceLocation PLAYER_ARM = TYPES.register(Jasper.id("player_arm"), PlayerArmAttachment.CODEC);
    public static final ResourceLocation MODEL_LAYER = TYPES.register(Jasper.id("model_layer"), ModelLayerAttachment.CODEC);

    // The "attachments" object of a JSON, decode only
    public static final Codec<List<JasperModelAttachment>> CODEC = ExtraCodecs.JSON.flatXmap(json -> {
        try {
            return DataResult.success(parse(GsonHelper.convertToJsonObject(json, "attachments")));
        } catch (JsonParseException exception) {
            return DataResult.error(exception::getMessage);
        }
    }, attachments -> DataResult.error(() -> "Attachments are never encoded"));

    // The map key is the attachment name; "type" names its kind, jasper:item_model by default
    public static List<JasperModelAttachment> parse(JsonObject json) {
        Map<String, JasperModelAttachment> attachments = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String field = "attachments." + entry.getKey();
            JsonObject object = GsonHelper.convertToJsonObject(entry.getValue(), field).deepCopy();
            object.addProperty("name", entry.getKey());
            attachments.put(entry.getKey(), TYPES.decode(object, field, ITEM_MODEL, Set.of()));
        }
        // An attachment whose bone is its own name sits on the model part of that name, so it never parents itself
        String loop = ParentChains.loop(attachments.keySet(), name -> {
            JasperModelAttachment attachment = attachments.get(name);
            String bone = attachment == null ? null : attachment.placement().bone();
            return name.equals(bone) ? null : bone;
        });
        if (loop != null) {
            throw new JsonParseException("attachments." + loop + ": its bone chain loops");
        }
        return List.copyOf(attachments.values());
    }
}
