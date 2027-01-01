package com.createtelecom.block;

import com.createtelecom.provider.ProviderSavedData;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** Support and routing block for overhead optical fibre. */
public class FiberPoleBlock extends Block implements IWrenchable {
    /** Approximate shape of the pole model: base, shaft, relay box and cross arm. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(5.5, 0, 5.5, 10.5, 2.6, 10.5),
            Block.box(6.0, 2.4, 6.0, 10.0, 16, 10.0),
            Block.box(2.0, 13.5, 7.0, 14.0, 14.8, 9.0),
            Block.box(1.8, 14.8, 7.3, 3.2, 16.0, 8.7),
            Block.box(12.8, 14.8, 7.3, 14.2, 16.0, 8.7),
            Block.box(6.1, 9.2, 9.2, 9.9, 12.4, 11.3));

    public FiberPoleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel) {
            ProviderSavedData.get(serverLevel).registerPole(
                    GlobalPos.of(serverLevel.dimension(), pos.immutable()));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            ProviderSavedData.get(serverLevel).unregisterPole(
                    GlobalPos.of(serverLevel.dimension(), pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
