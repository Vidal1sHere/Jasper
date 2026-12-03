package com.vidal1shere.jasper.client.effect.spec;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.serialization.Codec;
import com.vidal1shere.jasper.util.EnumNames;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Function;

@OnlyIn(Dist.CLIENT)
public enum Blend {
    ADDITIVE,
    TRANSLUCENT;

    public static final Codec<Blend> CODEC = EnumNames.codec(Blend.class);

    private final Function<Boolean, RenderType> colored = Util.memoize(cull -> renderType(null, cull));
    private final BiFunction<ResourceLocation, Boolean, RenderType> textured = Util.memoize(this::renderType);

    public RenderStateShard.TransparencyStateShard transparency() {
        return this == ADDITIVE ? RenderStateShard.LIGHTNING_TRANSPARENCY : RenderStateShard.TRANSLUCENT_TRANSPARENCY;
    }

    // Vertices of position, color and light; cull off shows a face from both sides
    public RenderType colored(boolean cull) {
        return colored.apply(cull);
    }

    // Vertices of position, color, uv and light
    public RenderType textured(ResourceLocation texture, boolean cull) {
        return textured.apply(texture, cull);
    }

    // No depth write, so what one effect draws does not hide the rest of it
    private RenderType renderType(@Nullable ResourceLocation texture, boolean cull) {
        String name = "jasper_" + EnumNames.name(this) + (cull ? "" : "_no_cull") + (texture == null ? "" : "_" + texture.toDebugFileName());
        RenderType.CompositeState.CompositeStateBuilder state = RenderType.CompositeState.builder()
                .setLightmapState(RenderStateShard.LIGHTMAP)
                .setCullState(cull ? RenderStateShard.CULL : RenderStateShard.NO_CULL)
                .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .setTransparencyState(transparency());
        if (texture == null) {
            state.setShaderState(RenderStateShard.POSITION_COLOR_LIGHTMAP_SHADER);
            return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR_LIGHTMAP, VertexFormat.Mode.QUADS, 1536, false, true, state.createCompositeState(false));
        }
        state.setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false));
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS, 1536, false, true, state.createCompositeState(false));
    }
}
