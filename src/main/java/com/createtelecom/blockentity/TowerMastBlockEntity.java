package com.createtelecom.blockentity;

import com.createtelecom.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Rotation relay from the base of the tower to the transmitter above. */
public class TowerMastBlockEntity extends KineticBlockEntity {
    public TowerMastBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.TOWER_MAST.get(), pos, state);
    }

    public TowerMastBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }
}
