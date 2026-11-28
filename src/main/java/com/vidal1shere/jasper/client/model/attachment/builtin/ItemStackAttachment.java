package com.vidal1shere.jasper.client.model.attachment.builtin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.model.attachment.AttachmentContext;
import com.vidal1shere.jasper.client.model.attachment.AttachmentPlacement;
import com.vidal1shere.jasper.client.model.attachment.JasperModelAttachment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

// jasper:item, a stack drawn with its own item model; override stack to show what the item holds, like the ammo it is loaded with
@OnlyIn(Dist.CLIENT)
public class ItemStackAttachment extends JasperModelAttachment {
    public static final MapCodec<ItemStackAttachment> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            AttachmentPlacement.CODEC.forGetter(JasperModelAttachment::placement),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(attachment -> attachment.stack.getItem()),
            ItemDisplayContext.CODEC.optionalFieldOf("display_context", ItemDisplayContext.NONE).forGetter(attachment -> attachment.displayContext)
    ).apply(instance, (placement, item, displayContext) -> new ItemStackAttachment(placement, new ItemStack(item), displayContext)));

    private final ItemStack stack;
    private final ItemDisplayContext displayContext;

    public ItemStackAttachment(AttachmentPlacement placement, ItemStack stack) {
        this(placement, stack, ItemDisplayContext.NONE);
    }

    public ItemStackAttachment(AttachmentPlacement placement, ItemStack stack, ItemDisplayContext displayContext) {
        super(placement);
        this.stack = stack;
        this.displayContext = displayContext;
    }

    protected ItemStack stack(AttachmentContext context) {
        return stack;
    }
    
    @Nullable
    protected ItemDisplayContext displayContext(AttachmentContext context) {
        return displayContext;
    }

    // Item models draw from the block atlas; a stack with a renderer of its own may use other textures
    @Override
    public ResourceLocation texture(AttachmentContext context) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack shown = stack(context);
        // A 3D item holding a stack of its own item would draw itself forever
        if (shown.isEmpty() || shown.getItem() == context.stack().getItem()) {
            return;
        }
        ItemDisplayContext shownContext = displayContext(context) == null ? ItemDisplayContext.NONE : displayContext(context);
        boolean leftHand = shownContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || shownContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getItemRenderer().renderStatic(context.holder(), shown, shownContext, leftHand, poseStack, buffer, minecraft.level, packedLight, packedOverlay, 0);
    }
}
