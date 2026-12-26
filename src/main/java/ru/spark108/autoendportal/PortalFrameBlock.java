package ru.spark108.autoendportal;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PortalFrameBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final MapCodec<PortalFrameBlock> CODEC = simpleCodec(PortalFrameBlock::new);
    private static final VoxelShape X_SHAPE = box(1.6, 0, 6.4, 14.4, 16, 9.6);
    private static final VoxelShape Z_SHAPE = box(6.4, 0, 1.6, 9.6, 16, 14.4);

    public PortalFrameBlock() {
        this(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0F)
                .noCollission().pushReaction(PushReaction.BLOCK));
    }

    private PortalFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(ACTIVE, false));
    }

    @Override
    public MapCodec<PortalFrameBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean active = context.getLevel() instanceof ServerLevel level
                && PortalData.get(level.getServer()).isDragonDefeated();
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection()).setValue(ACTIVE, active);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public PortalFrameTile newBlockEntity(BlockPos pos, BlockState state) {
        return new PortalFrameTile(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, AutoEndPortalMod.FRAME_TILE.get(), PortalFrameTile::tick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return alongX(state) ? X_SHAPE : Z_SHAPE;
    }

    static boolean alongX(BlockState state) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z;
    }

    static boolean intersectsPortal(Level level, AABB bounds) {
        return !level.getPartEntities().isEmpty() && !level.getEntitiesOfClass(PortalFrameCollider.class, bounds,
                collider -> collider.intersectsOpening(bounds)).isEmpty();
    }

    static AABB opening(BlockPos pos, boolean alongX) {
        double dx = alongX ? 1.0D : 0.09D;
        double dz = alongX ? 0.09D : 1.0D;
        return new AABB(0.5D - dx, 3.0D / 16, 0.5D - dz, 0.5D + dx, 46.0D / 16, 0.5D + dz).move(pos);
    }
}
