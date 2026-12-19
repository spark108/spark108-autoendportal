package ru.spark108.autoendportal;

import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

public class PortalFrameTile extends TileEntity {
    private PortalFrameCollider collider;

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        double radius = PortalFrameCollider.RADIUS;
        double centerX = xCoord + 0.5D;
        double centerZ = zCoord + 0.5D;
        return AxisAlignedBB.getBoundingBox(centerX - radius, yCoord, centerZ - radius,
                centerX + radius, yCoord + PortalFrameCollider.HEIGHT, centerZ + radius);
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            return;
        }

        if (collider == null || collider.isDead) {
            PortalFrameCollider created = new PortalFrameCollider(worldObj);
            created.setPosition(xCoord + 0.5D, yCoord + PortalFrameCollider.OFFSET_Y, zCoord + 0.5D);
            if (worldObj.spawnEntityInWorld(created)) {
                collider = created;
            }
        }

        int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int active = PortalData.get().isDragonDefeated() ? PortalFrameBlock.ACTIVE : 0;
        int updated = (metadata & ~PortalFrameBlock.ACTIVE) | active;
        if (metadata != updated) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, updated, 2);
        }
        if (active != 0) {
            checkOpening(updated);
        }
    }

    private void checkOpening(int metadata) {
        AxisAlignedBB opening = PortalFrameBlock.opening(xCoord, yCoord, zCoord, metadata);
        for (Object candidate : worldObj.getEntitiesWithinAABB(Entity.class, opening)) {
            Entity entity = (Entity) candidate;
            if (entity.isDead || entity instanceof PortalFrameCollider) {
                continue;
            }
            // Entities overlapping the anchor already receive the vanilla block callback.
            AxisAlignedBB box = entity.boundingBox;
            if (box.minY >= yCoord + 1 || box.maxX <= xCoord || box.minX >= xCoord + 1
                    || box.maxZ <= zCoord || box.minZ >= zCoord + 1) {
                AutoEndPortalMod.FRAME.onEntityCollidedWithBlock(worldObj, xCoord, yCoord, zCoord, entity);
            }
        }
    }

    @Override
    public void invalidate() {
        removeCollider();
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        removeCollider();
        super.onChunkUnload();
    }

    private void removeCollider() {
        if (collider != null) {
            collider.setDead();
            collider = null;
        }
    }
}
