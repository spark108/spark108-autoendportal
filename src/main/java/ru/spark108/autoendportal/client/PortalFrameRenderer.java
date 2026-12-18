package ru.spark108.autoendportal.client;

import com.google.common.io.CharStreams;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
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
import ru.spark108.autoendportal.PortalFrameTile;

final class PortalFrameRenderer extends TileEntitySpecialRenderer
        implements IItemRenderer, IResourceManagerReloadListener {
    private static final ResourceLocation PALETTE = new ResourceLocation(AutoEndPortalMod.ID, "models/NetherPortal.png");
    private static final float ITEM_MODEL_SCALE = 0.125F;
    // Tessellator splits at 65,536 vertices, which can cut a triangle in half.
    private static final int FACES_PER_BATCH = 16_384;
    private final int[] displayLists = new int[2];

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        int metadata = tile.getWorldObj().getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        int model = (metadata & PortalFrameBlock.ACTIVE) == 0 ? 0 : 1;

        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5D, y, z + 0.5D);
            GL11.glRotatef((metadata & PortalFrameBlock.ROTATION_MASK) * 90.0F, 0.0F, 1.0F, 0.0F);
            renderModel(model, PortalFrameTile.WORLD_MODEL_SCALE);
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
            renderModel(0, ITEM_MODEL_SCALE);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void renderModel(int index, float scale) {
        if (displayLists[index] == 0) {
            displayLists[index] = compileModel(index);
        }

        Minecraft.getMinecraft().getTextureManager().bindTexture(PALETTE);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glScalef(scale, scale, scale);
            GL11.glTranslatef(-4.3F, 0.0F, 0.0F);
            GL11.glCallList(displayLists[index]);
        } finally {
            GL11.glPopAttrib();
        }
    }

    private int compileModel(int index) {
        ResourceLocation location = new ResourceLocation(AutoEndPortalMod.ID, "models/end_portal_" + index + ".obj");
        IResourceManager resources = Minecraft.getMinecraft().getResourceManager();
        WavefrontObject model;
        try (Reader reader = new InputStreamReader(resources.getResource(location).getInputStream(), StandardCharsets.UTF_8)) {
            // MagicaVoxel exports an unnamed object. Forge 1.7.10 requires a name on this line.
            String obj = CharStreams.toString(reader).replaceAll("(?m)^o[ \\t]*$", "o portal");
            model = new WavefrontObject(location.toString(), new ByteArrayInputStream(obj.getBytes(StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new IllegalStateException("Could not load " + location, e);
        }

        int list = GL11.glGenLists(1);
        GL11.glNewList(list, GL11.GL_COMPILE);
        try {
            Tessellator tessellator = Tessellator.instance;
            for (GroupObject group : model.groupObjects) {
                for (int firstFace = 0; firstFace < group.faces.size(); firstFace += FACES_PER_BATCH) {
                    int end = Math.min(firstFace + FACES_PER_BATCH, group.faces.size());
                    tessellator.startDrawing(group.glDrawingMode);
                    for (int face = firstFace; face < end; face++) {
                        group.faces.get(face).addFaceForRender(tessellator);
                    }
                    tessellator.draw();
                }
            }
        } finally {
            GL11.glEndList();
        }
        return list;
    }

    @Override
    public void onResourceManagerReload(IResourceManager resources) {
        for (int index = 0; index < displayLists.length; index++) {
            if (displayLists[index] != 0) {
                GL11.glDeleteLists(displayLists[index], 1);
                displayLists[index] = 0;
            }
        }
    }
}
