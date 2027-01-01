package com.createtelecom.block;

import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.telecom.DeviceUiService;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** Home PC: Wi-Fi client, speed test terminal and traffic generator. */
public class HomeComputerBlock extends Block implements IBE<HomeComputerBlockEntity>, IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Laptop footprint and tilted screen from the supplied PC.json model. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2, 0, 3, 14, 1, 11),      // laptop base / keyboard
            // Stepped approximation of the 75-degree tilted screen slab.
            Block.box(2, 0.273, 1.857, 14, 1.071, 3.036),
            Block.box(2, 1.071, 1.643, 14, 1.870, 2.892),
            Block.box(2, 1.870, 1.429, 14, 2.668, 2.678),
            Block.box(2, 2.668, 1.215, 14, 3.467, 2.464),
            Block.box(2, 3.467, 1.001, 14, 4.266, 2.250),
            Block.box(2, 4.266, 0.787, 14, 5.064, 2.036),
            Block.box(2, 5.064, 0.573, 14, 5.863, 1.822),
            Block.box(2, 5.863, 0.359, 14, 6.662, 1.608),
            Block.box(2, 6.662, 0.145, 14, 7.460, 1.394),
            Block.box(2, 7.460, 0.000, 14, 8.259, 1.180));

    public HomeComputerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int turns = switch (state.getValue(FACING)) {
            case SOUTH -> 0;
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
        return rotateShape(SHAPE, turns);
    }

    private static VoxelShape rotateShape(VoxelShape shape, int quarterTurns) {
        VoxelShape result = Shapes.empty();
        for (AABB box : shape.toAabbs()) {
            double minX = box.minX, minZ = box.minZ, maxX = box.maxX, maxZ = box.maxZ;
            for (int i = 0; i < quarterTurns; i++) {
                double nextMinX = 1.0 - maxZ;
                double nextMaxX = 1.0 - minZ;
                minZ = minX;
                maxZ = maxX;
                minX = nextMinX;
                maxX = nextMaxX;
            }
            result = Shapes.or(result, Shapes.box(minX, box.minY, minZ, maxX, box.maxY, maxZ));
        }
        return result.optimize();
    }

    @Override
    public Class<HomeComputerBlockEntity> getBlockEntityClass() {
        return HomeComputerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HomeComputerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.HOME_COMPUTER.get();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof HomeComputerBlockEntity computer) {
            if (placer instanceof Player player && computer.getOwner() == null) {
                computer.setOwner(player.getUUID());
            }
            ProviderSavedData.get(serverLevel).registerComputer(
                    GlobalPos.of(serverLevel.dimension(), pos.immutable()));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            ProviderSavedData.get(serverLevel).unregisterComputer(
                    GlobalPos.of(serverLevel.dimension(), pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            DeviceUiService.open(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }
}
