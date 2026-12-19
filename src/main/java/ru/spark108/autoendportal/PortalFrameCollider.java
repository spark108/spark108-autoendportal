package ru.spark108.autoendportal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Minecraft only asks blocks in the movement path for collision boxes. The two
 * pillars can be several blocks away from the anchor, so expose them through
 * the world's multipart entity query without putting blocks in adjacent cells.
 */
public final class PortalFrameCollider extends Entity {
    static final double RADIUS = 1.875D;
    static final double HEIGHT = 4.25D;
    static final double OFFSET_Y = 2.0D;

    // Model units (1/16 block): inner edge, bottom, outer edge, top, half depth.
    private static final double[][] SPANS = {
            {-16, 0, 16, 3, 5.5},        // Walkable sill
            {-26, 46, 26, 54, 5.6},     // Lintel
            {-3, 44.25, 3, 46, 5.3},    // Keystone
            {-8, 54, 8, 60, 4},
            {-2.5, 60, 2.5, 67, 2.5}
    };
    private static final double[][] SIDES = {
            {14, 0, 28, 2.5, 7},        // Plinth
            {15, 2.5, 26.5, 10, 6.1},
            {16, 10, 25.25, 41, 4.65},  // Pillar and jewel
            {16, 22, 25.5, 29, 6.5},
            {15, 41, 26, 46, 5.6},      // Capital
            {13.5, 43, 15, 46, 4.2},
            {12, 44.5, 13.5, 46, 4.2},
            {22.6, 54, 29, 59, 3},      // Horn and stepped crown
            {26, 59, 29, 65, 2},
            {8, 54, 16, 56, 3}
    };

    private final Part[] parts = new Part[SPANS.length + 2 * SIDES.length];
    private int axis = -1;

    public PortalFrameCollider(World world) {
        super(world);
        noClip = true;
        isImmuneToFire = true;
        setInvisible(true);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new Part(world);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        // Vanilla pushes an entity above blocks intersecting its outer box. Walls can
        // overlap this box. Keep the parts on the anchor, dropping the 1/64 teleport bias.
        setPosition(x, MathHelper.floor_double(y), z);
    }

    @Override
    public void setPosition(double x, double y, double z) {
        super.setPosition(x, y, z);
        // Entity's constructor calls this method before the parts are initialized.
        if (parts != null) {
            boundingBox.setBounds(x - RADIUS, y - OFFSET_Y, z - RADIUS,
                    x + RADIUS, y - OFFSET_Y + HEIGHT, z + RADIUS);
            axis = -1;
            updateParts();
        }
    }

    private void updateParts() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY - OFFSET_Y);
        int z = MathHelper.floor_double(posZ);
        if (!worldObj.blockExists(x, y, z)) {
            return;
        }
        int current = worldObj.getBlockMetadata(x, y, z) & 1;
        if (current == axis) {
            return;
        }
        axis = current;
        int index = 0;
        for (double[] span : SPANS) {
            positionPart(parts[index++], span, false);
        }
        for (double[] side : SIDES) {
            positionPart(parts[index++], side, false);
            positionPart(parts[index++], side, true);
        }
    }

    private void positionPart(Part part, double[] box, boolean mirror) {
        double low = (mirror ? -box[2] : box[0]) / 16;
        double high = (mirror ? -box[0] : box[2]) / 16;
        double depth = box[4] / 16;
        double bottom = posY - OFFSET_Y + box[1] / 16;
        double top = posY - OFFSET_Y + box[3] / 16;
        AxisAlignedBB bounds = part.boundingBox;
        if (axis == 0) {
            bounds.setBounds(posX + low, bottom, posZ - depth, posX + high, top, posZ + depth);
        } else {
            bounds.setBounds(posX - depth, bottom, posZ + low, posX + depth, top, posZ + high);
        }
        part.posX = (bounds.minX + bounds.maxX) / 2;
        part.posY = bottom;
        part.posZ = (bounds.minZ + bounds.maxZ) / 2;
    }

    @Override
    public Entity[] getParts() {
        return parts;
    }

    boolean intersectsOpening(AxisAlignedBB bounds) {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY - OFFSET_Y);
        int z = MathHelper.floor_double(posZ);
        return !isDead && PortalFrameBlock.opening(x, y, z, axis).intersectsWith(bounds);
    }

    @Override
    public void onUpdate() {
        updateParts();
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        // The owning tile creates one transient collider when its chunk loads.
        return false;
    }

    @Override
    protected void entityInit() {
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
    }

    private final class Part extends Entity {
        Part(World world) {
            super(world);
        }

        @Override
        public AxisAlignedBB getBoundingBox() {
            return PortalFrameCollider.this.isDead ? null : boundingBox;
        }

        @Override
        protected void entityInit() {
        }

        @Override
        protected void readEntityFromNBT(NBTTagCompound tag) {
        }

        @Override
        protected void writeEntityToNBT(NBTTagCompound tag) {
        }
    }
}
