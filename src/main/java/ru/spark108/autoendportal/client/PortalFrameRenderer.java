package ru.spark108.autoendportal.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import ru.spark108.autoendportal.AutoEndPortalMod;
import ru.spark108.autoendportal.PortalFrameBlock;
import ru.spark108.autoendportal.PortalFrameCollider;
import ru.spark108.autoendportal.PortalFrameTile;

final class PortalFrameRenderer extends SimplePreparableReloadListener<PortalFrameModel>
        implements BlockEntityRenderer<PortalFrameTile> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(AutoEndPortalMod.ID, "models/end_gate.obj");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AutoEndPortalMod.ID, "models/end_gate.png");
    private static final float ITEM_SCALE = 0.235F;
    // The top halo extends above the solid crown.
    private static final double RENDER_HEIGHT = 4.5D;
    private static final int TURN_TICKS = 200;
    // The top left 896 x 896 pixels of the 1024 x 1024 atlas hold the vortex.
    private static final float VORTEX_CENTER = 448.0F / 1024.0F;
    private static final RenderType FRAME = layer("frame", VertexFormat.Mode.TRIANGLES, RenderStateShard.NO_TRANSPARENCY);
    private static final RenderType HALO = layer("halo", VertexFormat.Mode.TRIANGLES, RenderStateShard.ADDITIVE_TRANSPARENCY);
    private static final RenderType SPARKS = layer("sparks", VertexFormat.Mode.QUADS, RenderStateShard.LIGHTNING_TRANSPARENCY);

    private PortalFrameModel model;

    private static RenderType layer(String name, VertexFormat.Mode mode, RenderStateShard.TransparencyStateShard blend) {
        // The atlas has baked shading. Use lightmap and fog without diffuse lighting.
        return RenderType.create(AutoEndPortalMod.ID + "_" + name, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                mode, 1536, RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_TEXT_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(TEXTURE, true, false))
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setTransparencyState(blend)
                        .setCullState(mode == VertexFormat.Mode.QUADS ? RenderStateShard.NO_CULL : RenderStateShard.CULL)
                        .setWriteMaskState(blend == RenderStateShard.NO_TRANSPARENCY
                                ? RenderStateShard.COLOR_DEPTH_WRITE : RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    @Override
    protected PortalFrameModel prepare(ResourceManager resources, ProfilerFiller profiler) {
        try (BufferedReader input = resources.openAsReader(MODEL)) {
            return PortalFrameModel.read(input);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + MODEL, e);
        }
    }

    @Override
    protected void apply(PortalFrameModel prepared, ResourceManager resources, ProfilerFiller profiler) {
        model = prepared;
    }

    @Override
    public AABB getRenderBoundingBox(PortalFrameTile tile) {
        BlockPos pos = tile.getBlockPos();
        double radius = PortalFrameCollider.RADIUS;
        return new AABB(0.5D - radius, 0, 0.5D - radius, 0.5D + radius, RENDER_HEIGHT, 0.5D + radius).move(pos);
    }

    @Override
    public void render(PortalFrameTile tile, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (model == null || tile.getLevel() == null) {
            return;
        }
        BlockState state = tile.getBlockState();
        pose.pushPose();
        try {
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(state.getValue(PortalFrameBlock.FACING).get2DDataValue() * 90.0F));
            Matrix4f matrix = pose.last().pose();
            VertexConsumer solid = buffers.getBuffer(FRAME);
            draw(model.frame(), solid, matrix, packedLight, 0);
            if (state.getValue(PortalFrameBlock.ACTIVE)) {
                double turn = ((tile.getLevel().getGameTime() % TURN_TICKS) + (double) partialTick) / TURN_TICKS;
                draw(model.surface(), solid, matrix, LightTexture.FULL_BRIGHT, turn * Math.TAU);
                draw(model.active(), solid, matrix, LightTexture.FULL_BRIGHT, 0);
                draw(model.halo(), buffers.getBuffer(HALO), matrix, LightTexture.FULL_BRIGHT, 0);
                ParticleStatus particles = Minecraft.getInstance().options.particles().get();
                if (particles != ParticleStatus.MINIMAL) {
                    renderSparks(buffers.getBuffer(SPARKS), matrix, turn, particles == ParticleStatus.ALL ? 72 : 32);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    void renderItem(PoseStack pose, MultiBufferSource buffers, int light) {
        if (model == null) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            draw(model.frame(), buffers.getBuffer(FRAME), pose.last().pose(), light, 0);
        } finally {
            pose.popPose();
        }
    }

    private static void draw(float[] mesh, VertexConsumer buffer, Matrix4f pose, int light, double angle) {
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        Vector3f vertex = new Vector3f();
        for (int i = 0; i < mesh.length; i += 5) {
            pose.transformPosition(mesh[i], mesh[i + 1], mesh[i + 2], vertex);
            float u = mesh[i + 3], v = mesh[i + 4];
            if (angle != 0) {
                // Rotate only the UVs, keeping the opening and its depth footprint stationary.
                float du = u - VORTEX_CENTER, dv = v - VORTEX_CENTER;
                u = VORTEX_CENTER + du * cos - dv * sin;
                v = VORTEX_CENTER + du * sin + dv * cos;
            }
            buffer.addVertex(vertex.x, vertex.y, vertex.z).setColor(-1).setUv(u, v).setLight(light);
        }
    }

    private static void renderSparks(VertexConsumer buffer, Matrix4f pose, double turn, int count) {
        for (int i = 0; i < count; i++) {
            double life = (i * 0.61803398875 + turn * (2 + i % 3)) % 1;
            double angle = Math.TAU * (turn + i * 0.232 + life * life * 0.48);
            double radius = 0.96 - 0.76 * life;
            float x = (float) (Math.cos(angle) * radius);
            float y = (float) (1.58 + Math.sin(angle) * radius * (1.32 - 0.32 * life));
            double fade = Math.sin(Math.PI * life);
            float depth = (float) (0.03 + fade * (0.18 + 0.11 * (i % 5)));
            boolean star = i % 7 == 0;
            float size = (float) ((star ? 0.085 : 0.038 + 0.01 * (i % 4)) * (0.5 + 0.5 * fade));
            int rgb = star ? 0xECFFFF : (i % 2 == 0 ? 0x52FFF0 : 0xE585FF);
            int color = ((int) (255 * fade) << 24) | rgb;
            spark(buffer, pose, x, y, depth, size, star, color);
            spark(buffer, pose, x, y, -depth, size, star, color);
        }
    }

    private static void spark(VertexConsumer buffer, Matrix4f pose, float x, float y, float z, float size,
                              boolean star, int color) {
        float u = (star ? 576 : 448) / 1024.0F;
        float left = u + 1 / 1024.0F, right = u + 127 / 1024.0F;
        float top = 897 / 1024.0F, bottom = 1023 / 1024.0F;
        buffer.addVertex(pose, x - size, y - size, z).setColor(color).setUv(left, bottom).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(pose, x + size, y - size, z).setColor(color).setUv(right, bottom).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(pose, x + size, y + size, z).setColor(color).setUv(right, top).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(pose, x - size, y + size, z).setColor(color).setUv(left, top).setLight(LightTexture.FULL_BRIGHT);
    }
}
