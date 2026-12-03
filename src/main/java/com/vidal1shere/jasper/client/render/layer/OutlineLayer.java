package com.vidal1shere.jasper.client.render.layer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.vidal1shere.jasper.client.attachment.AttachableModel;
import com.vidal1shere.jasper.client.attachment.AttachmentContext;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.function.Predicate;

/*
 * An opaque outline around the model, like the enchantment outline resource packs: each face is drawn again pushed out by the thickness
 * and turned inside out, so only the shell around the edges of the model shows. It follows the cubes, not the transparent pixels of the texture.
 */
@OnlyIn(Dist.CLIENT)
public final class OutlineLayer implements ModelRenderLayer {
    private static final RenderType RENDER_TYPE = RenderType.create("jasper_outline", DefaultVertexFormat.POSITION_COLOR_LIGHTMAP, VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_LIGHTMAP_SHADER)
                    .setLightmapState(RenderStateShard.LIGHTMAP)
                    .setCullState(RenderStateShard.CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .createCompositeState(false));
    private static final Vector3f SCALE = new Vector3f();

    private final int color;
    private final float thickness;
    private final boolean fullBright;
    private final Predicate<AttachmentContext> when;

    // The color is RGB, always opaque; the thickness is in model pixels; full bright ignores the light of the world
    public OutlineLayer(int color, float thickness, boolean fullBright, Predicate<AttachmentContext> when) {
        this.color = 0xFF000000 | color;
        this.thickness = thickness;
        this.fullBright = fullBright;
        this.when = when;
    }

    public static OutlineLayer enchanted(int color) {
        return new OutlineLayer(color, 0.5F, true, context -> context.stack().isEnchanted());
    }

    @Override
    public void render(AttachableModel model, ResourceLocation texture, AttachmentContext context, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay,
                       int tint) {
        if (!when.test(context)) {
            return;
        }
        // The vertices arrive transformed, so the thickness takes the scale of the item pose (16 in the GUI)
        poseStack.last().pose().getScale(SCALE);
        float scale = (SCALE.x + SCALE.y + SCALE.z) / 3.0F;
        Shell shell = new Shell(buffer.getBuffer(RENDER_TYPE), thickness / 16.0F * scale, color, fullBright ? LightTexture.FULL_BRIGHT : packedLight);
        model.renderToBuffer(poseStack, shell, packedLight, packedOverlay, -1);
        shell.flush();
    }

    // Takes the quads of the model and draws each one pushed out along its normal, grown on its edges and with its winding reversed
    private static final class Shell implements VertexConsumer {
        private final VertexConsumer out;
        private final float distance;
        private final int color;
        private final int light;
        private final Vector3f[] quad = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        private final Vector3f[] grown = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        private final Vector3f face = new Vector3f();
        private final Vector3f normal = new Vector3f();
        private final Vector3f pending = new Vector3f();
        private final Vector3f edge = new Vector3f();
        private final Vector3f other = new Vector3f();
        private boolean hasPending;
        private int count;

        private Shell(VertexConsumer out, float distance, int color, int light) {
            this.out = out;
            this.distance = distance;
            this.color = color;
            this.light = light;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            flush();
            pending.set(x, y, z);
            hasPending = true;
            return this;
        }

        // The normal of the last vertex of a quad orients the face
        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            normal.set(normalX, normalY, normalZ);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        private void flush() {
            if (!hasPending) {
                return;
            }
            hasPending = false;
            quad[count++].set(pending);
            if (count == 4) {
                count = 0;
                emit();
            }
        }

        private void emit() {
            // The face normal from the corners, pointing the side the model normal says is the front; faces without area are skipped
            quad[1].sub(quad[0], edge).cross(quad[2].sub(quad[0], other), face);
            if (face.lengthSquared() < 1.0E-12F) {
                return;
            }
            face.normalize();
            if (face.dot(normal) < 0.0F) {
                face.negate();
            }
            for (int i = 0; i < 4; i++) {
                quad[i].sub(quad[(i + 1) % 4], edge);
                quad[i].sub(quad[(i + 3) % 4], other);
                if (edge.lengthSquared() < 1.0E-12F || other.lengthSquared() < 1.0E-12F) {
                    return;
                }
                edge.normalize().add(other.normalize()).add(face).mul(distance).add(quad[i], grown[i]);
            }
            for (int i = 3; i >= 0; i--) {
                out.addVertex(grown[i].x, grown[i].y, grown[i].z).setColor(color).setLight(light);
            }
        }
    }
}
