package ru.spark108.autoendportal;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

public class PortalFrameTile extends TileEntity {
    public static final float WORLD_MODEL_SCALE = 0.375F;
    private static final double MODEL_HEIGHT = 8.0D;
    private static final double MODEL_HORIZONTAL_RADIUS = 3.3D;

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        double radius = MODEL_HORIZONTAL_RADIUS * WORLD_MODEL_SCALE;
        double centerX = xCoord + 0.5D;
        double centerZ = zCoord + 0.5D;
        return AxisAlignedBB.getBoundingBox(centerX - radius, yCoord, centerZ - radius,
                centerX + radius, yCoord + MODEL_HEIGHT * WORLD_MODEL_SCALE, centerZ + radius);
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            return;
        }

        int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        if ((metadata & PortalFrameBlock.ACTIVE) == 0 && PortalData.get().isDragonDefeated()) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, metadata | PortalFrameBlock.ACTIVE, 2);
        }
    }
}
