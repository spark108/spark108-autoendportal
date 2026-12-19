package ru.spark108.autoendportal;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class PortalFrameBlock extends BlockContainer {
    public static final int ROTATION_MASK = 3;
    public static final int ACTIVE = 4;

    public PortalFrameBlock() {
        super(Material.rock);
        setBlockName(AutoEndPortalMod.ID + ".end_portal_frame");
        setBlockTextureName("obsidian");
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(3.0F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new PortalFrameTile();
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        if (!world.isRemote && PortalData.get().isDragonDefeated()) {
            int metadata = world.getBlockMetadata(x, y, z);
            world.setBlockMetadataWithNotify(x, y, z, metadata | ACTIVE, 2);
        }
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int rotation = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & ROTATION_MASK;
        int state = world.getBlockMetadata(x, y, z) & ACTIVE;
        world.setBlockMetadataWithNotify(x, y, z, state | rotation, 2);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if ((world.getBlockMetadata(x, y, z) & 1) == 0) {
            setBlockBounds(0.1F, 0.0F, 0.4F, 0.9F, 1.0F, 0.6F);
        } else {
            setBlockBounds(0.4F, 0.0F, 0.1F, 0.6F, 1.0F, 0.9F);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (!world.isRemote && !(entity instanceof PortalFrameCollider) && PortalData.get().isDragonDefeated()
                && intersectsPortal(world, x, y, z, entity.boundingBox)) {
            Blocks.end_portal.onEntityCollidedWithBlock(world, x, y, z, entity);
        }
    }

    boolean intersectsPortal(World world, int x, int y, int z, AxisAlignedBB bounds) {
        return opening(x, y, z, world.getBlockMetadata(x, y, z)).intersectsWith(bounds);
    }

    static AxisAlignedBB opening(int x, int y, int z, int metadata) {
        boolean alongX = (metadata & 1) == 0;
        double dx = alongX ? 1.0D : 0.09D;
        double dz = alongX ? 0.09D : 1.0D;
        return AxisAlignedBB.getBoundingBox(x + 0.5D - dx, y + 3.0D / 16, z + 0.5D - dz,
                x + 0.5D + dx, y + 46.0D / 16, z + 0.5D + dz);
    }
}
