package com.createtelecom.block;

import com.createtelecom.blockentity.TowerMastBlockEntity;
import com.createtelecom.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kinetic supporting column for a transmitter. Rotation goes in through the
 * bottom and is relayed to the transmitter through the top.
 */
public class TowerMastBlock extends KineticBlock implements IBE<TowerMastBlockEntity> {
    public TowerMastBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.UP || face == Direction.DOWN;
    }

    @Override
    public Class<TowerMastBlockEntity> getBlockEntityClass() {
        return TowerMastBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TowerMastBlockEntity> getBlockEntityType() {
        return ModBlockEntities.TOWER_MAST.get();
    }
}
