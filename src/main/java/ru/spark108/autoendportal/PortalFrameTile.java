package ru.spark108.autoendportal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;

public final class PortalFrameTile extends BlockEntity {
    private PortalFrameCollider collider;

    public PortalFrameTile(BlockPos pos, BlockState state) {
        super(AutoEndPortalMod.FRAME_TILE.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, PortalFrameTile tile) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (tile.collider == null || tile.collider.isRemoved()) {
            PortalFrameCollider created = new PortalFrameCollider(AutoEndPortalMod.COLLIDER.get(), level);
            created.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            if (level.addFreshEntity(created)) {
                tile.collider = created;
            }
        }

        boolean active = PortalData.get(serverLevel.getServer()).isDragonDefeated();
        if (state.getValue(PortalFrameBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(PortalFrameBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
        if (active) {
            checkOpening(serverLevel, pos, state);
        }
    }

    private static void checkOpening(ServerLevel level, BlockPos pos, BlockState state) {
        AABB opening = PortalFrameBlock.opening(pos, PortalFrameBlock.alongX(state));
        for (Entity entity : level.getEntities((Entity) null, opening, candidate ->
                !(candidate instanceof PortalFrameCollider) && !(candidate instanceof PartEntity<?>)
                        && candidate.canUsePortal(false))) {
            // Vanilla's block callback only tests the thin horizontal End portal shape.
            // Use its transition and credit sequence over the whole vertical opening.
            if (level.dimension() == Level.END && entity instanceof ServerPlayer player && !player.seenCredits) {
                player.showEndCredits();
            } else {
                entity.setAsInsidePortal((Portal) Blocks.END_PORTAL, pos);
            }
        }
    }

    @Override
    public void setRemoved() {
        removeCollider();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        removeCollider();
        super.onChunkUnloaded();
    }

    private void removeCollider() {
        if (collider != null) {
            collider.discard();
            collider = null;
        }
    }
}
