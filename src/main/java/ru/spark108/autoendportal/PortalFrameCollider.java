package ru.spark108.autoendportal;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * The frame extends beyond the anchor block and its neighbours. Multipart
 * collision boxes let the jambs block movement without replacing nearby blocks.
 */
public final class PortalFrameCollider extends Entity {
    public static final double RADIUS = 1.875D;
    public static final double HEIGHT = 4.25D;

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
    private AABB opening;
    private boolean alongX;

    public PortalFrameCollider(EntityType<? extends PortalFrameCollider> type, Level level) {
        super(type, level);
        noPhysics = true;
        setInvisible(true);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new Part(this);
        }
        // Like EnderDragon, reserve consecutive ids so client and server agree on part ids.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.length; i++) {
            parts[i].setId(id + i + 1);
        }
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        // Also called during the Entity constructor, before parts have been created.
        if (parts != null) {
            opening = null;
            updateParts();
        }
    }

    @Override
    public void tick() {
        updateParts();
    }

    private void updateParts() {
        if (!level().isLoaded(blockPosition())) {
            opening = null;
            return;
        }
        BlockState state = level().getBlockState(blockPosition());
        if (!state.is(AutoEndPortalMod.FRAME.get())) {
            opening = null;
            return;
        }
        boolean current = PortalFrameBlock.alongX(state);
        if (opening != null && alongX == current) {
            return;
        }
        alongX = current;
        opening = PortalFrameBlock.opening(blockPosition(), current);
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
        double bottom = getY() + box[1] / 16;
        double top = getY() + box[3] / 16;
        AABB bounds = alongX
                ? new AABB(getX() + low, bottom, getZ() - depth, getX() + high, top, getZ() + depth)
                : new AABB(getX() - depth, bottom, getZ() + low, getX() + depth, top, getZ() + high);
        part.setPos((bounds.minX + bounds.maxX) / 2, bottom, (bounds.minZ + bounds.maxZ) / 2);
        part.setBoundingBox(bounds);
    }

    boolean intersectsOpening(AABB bounds) {
        return isAlive() && opening != null && opening.intersects(bounds);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    private static final class Part extends PartEntity<PortalFrameCollider> {
        Part(PortalFrameCollider parent) {
            super(parent);
            noPhysics = true;
        }

        @Override
        public boolean canBeCollidedWith() {
            return getParent().isAlive() && getParent().opening != null;
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {
        }
    }
}
