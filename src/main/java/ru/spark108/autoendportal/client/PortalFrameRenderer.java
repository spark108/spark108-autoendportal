package ru.spark108.autoendportal.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.model.obj.GroupObject;
import net.minecraftforge.client.model.obj.WavefrontObject;
import org.lwjgl.opengl.GL11;
import ru.spark108.autoendportal.AutoEndPortalMod;
import ru.spark108.autoendportal.PortalFrameBlock;

import java.util.Arrays;
import java.util.List;

final class PortalFrameRenderer extends TileEntitySpecialRenderer
        implements IItemRenderer, IResourceManagerReloadListener {
    private static final ResourceLocation MODEL = new ResourceLocation(AutoEndPortalMod.ID, "models/end_gate.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(AutoEndPortalMod.ID, "models/end_gate.png");
    // Keep triangles intact across the 65,536-vertex Tessellator buffer boundary.
    private static final int FACES_PER_BATCH = 16_384;
    private static final float ITEM_SCALE = 0.235F;
    private static final int TURN_TICKS = 200;
    // The top left 896 x 896 pixels of the 1024 x 1024 atlas hold the vortex.
    private static final float VORTEX_CENTER = 448.0F / 1024.0F;
    private static final int FRAME = 0, SURFACE = 1, GLOW = 2, LIST_COUNT = 3;
    private int lists;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        int metadata = tile.getWorldObj().getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5D, y, z + 0.5D);
            GL11.glRotatef((metadata & PortalFrameBlock.ROTATION_MASK) * 90.0F, 0.0F, 1.0F, 0.0F);
            double ticks = tile.getWorldObj().getTotalWorldTime() + (double) partialTick;
            renderModel((metadata & PortalFrameBlock.ACTIVE) != 0, ticks);
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type != ItemRenderType.FIRST_PERSON_MAP;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        try {
            if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                GL11.glTranslatef(0.5F, 0.0F, 0.5F);
            } else {
                GL11.glTranslatef(0.0F, -0.5F, 0.0F);
            }
            GL11.glScalef(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            renderModel(false, 0);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void renderModel(boolean active, double ticks) {
        if (lists == 0) {
            lists = compile(new WavefrontObject(MODEL));
        }
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
            // The atlas contains baked shading. The frame still receives the world's light map.
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glCallList(lists + FRAME);
            if (active) {
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
                renderActive(lists, ticks, Minecraft.getMinecraft().gameSettings.particleSetting);
            }
        } finally {
            if (active) {
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            }
            GL11.glPopAttrib();
        }
    }

    private static void renderActive(int lists, double ticks, int particleSetting) {
        double turn = (ticks % TURN_TICKS) / TURN_TICKS;
        // Rotate only the UVs. The opening and its depth buffer footprint stay fixed.
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(VORTEX_CENTER, VORTEX_CENTER, 0);
            GL11.glRotated(turn * 360, 0, 0, 1);
            GL11.glTranslatef(-VORTEX_CENTER, -VORTEX_CENTER, 0);
            GL11.glCallList(lists + SURFACE);
        } finally {
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
        }
        GL11.glCallList(lists + GLOW);
        if (particleSetting < 2) {
            renderSparks(turn, particleSetting == 0 ? 72 : 32);
        }
    }

    private static void renderSparks(double turn, int count) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDepthMask(false);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (int i = 0; i < count; i++) {
                // Stagger the orbits and lifetimes without creating particle entities.
                double life = (i * 0.61803398875 + turn * (2 + i % 3)) % 1;
                double angle = 2 * Math.PI * (turn + i * 0.232 + life * life * 0.48);
                double radius = 0.96 - 0.76 * life;
                double x = Math.cos(angle) * radius;
                double y = 1.58 + Math.sin(angle) * radius * (1.32 - 0.32 * life);
                double fade = Math.sin(Math.PI * life);
                double depth = 0.03 + fade * (0.18 + 0.11 * (i % 5));
                boolean star = i % 7 == 0;
                double size = (star ? 0.085 : 0.038 + 0.01 * (i % 4)) * (0.5 + 0.5 * fade);
                int color = star ? 0xECFFFF : (i % 2 == 0 ? 0x52FFF0 : 0xE585FF);
                tessellator.setColorRGBA_I(color, (int) (255 * fade));
                spark(tessellator, x, y, depth, size, star);
                spark(tessellator, x, y, -depth, size, star);
            }
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void spark(Tessellator tessellator, double x, double y, double z, double size, boolean star) {
        // Two 128px sprites along the bottom of the atlas, inset by one pixel.
        double u = (star ? 576 : 448) / 1024.0;
        double left = u + 1 / 1024.0, right = u + 127 / 1024.0;
        double top = 897 / 1024.0, bottom = 1023 / 1024.0;
        tessellator.addVertexWithUV(x - size, y - size, z, left, bottom);
        tessellator.addVertexWithUV(x + size, y - size, z, right, bottom);
        tessellator.addVertexWithUV(x + size, y + size, z, right, top);
        tessellator.addVertexWithUV(x - size, y + size, z, left, top);
    }

    private static int compile(WavefrontObject model) {
        int lists = GL11.glGenLists(LIST_COUNT);
        try {
            compileList(model, lists + FRAME, "frame");
            compileList(model, lists + SURFACE, "surface");
            compileList(model, lists + GLOW, "active", "halo");
            return lists;
        } catch (RuntimeException e) {
            GL11.glDeleteLists(lists, LIST_COUNT);
            throw e;
        }
    }

    private static void compileList(WavefrontObject model, int list, String... names) {
        List<String> groups = Arrays.asList(names);
        GL11.glNewList(list, GL11.GL_COMPILE);
        try {
            for (GroupObject group : model.groupObjects) {
                if (!groups.contains(group.name)) {
                    continue;
                }
                if ("halo".equals(group.name)) {
                    renderHalos(group);
                } else {
                    drawGroup(group);
                }
            }
        } finally {
            GL11.glEndList();
        }
    }

    private static void renderHalos(GroupObject group) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glDepthMask(false);
            drawGroup(group);
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void drawGroup(GroupObject group) {
        Tessellator tessellator = Tessellator.instance;
        for (int first = 0; first < group.faces.size(); first += FACES_PER_BATCH) {
            int end = Math.min(first + FACES_PER_BATCH, group.faces.size());
            tessellator.startDrawing(group.glDrawingMode);
            for (int face = first; face < end; face++) {
                group.faces.get(face).addFaceForRender(tessellator, 0.0F);
            }
            tessellator.draw();
        }
    }

    @Override
    public void onResourceManagerReload(IResourceManager resources) {
        if (lists != 0) {
            GL11.glDeleteLists(lists, LIST_COUNT);
            lists = 0;
        }
    }
}
