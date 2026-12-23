package com.createtelecom.blockentity;

import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.network.ServerMultiblock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * Provider server. The numeric level is unbounded; actual capacity and load
 * handling are implemented in the server subsystem.
 */
public class ProviderServerBlockEntity extends KineticBlockEntity {
    public static final int MIN_LEVEL = 1;

    private int level = MIN_LEVEL;
    private int overloadTicks;
    private boolean faulted;

    public ProviderServerBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.PROVIDER_SERVER.get(), pos, state);
    }

    public ProviderServerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getUpgradeLevel() {
        return level;
    }

    public void setUpgradeLevel(int level) {
        this.level = Math.max(MIN_LEVEL, level);
        notifyUpdate();
    }

    public boolean isFaulted() {
        return faulted;
    }

    public void setFaulted(boolean faulted) {
        this.faulted = faulted;
        notifyUpdate();
    }

    public int getOverloadTicks() {
        return overloadTicks;
    }

    public void setOverloadTicks(int overloadTicks) {
        int clamped = Math.max(0, overloadTicks);
        if (this.overloadTicks != clamped) {
            this.overloadTicks = clamped;
            if (getLevel() != null) {
                setChanged();
            }
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public float calculateStressApplied() {
        float impact = super.calculateStressApplied();
        if (getLevel() instanceof ServerLevel serverLevel) {
            int size = ServerMultiblock.groupPositions(serverLevel, getBlockPos()).size();
            if (size > 1) {
                impact *= size;
                lastStressApplied = impact;
            }
        }
        return impact;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Level", level);
        tag.putBoolean("Faulted", faulted);
        if (!clientPacket) {
            tag.putInt("OverloadTicks", overloadTicks);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        level = Math.max(MIN_LEVEL, tag.getInt("Level"));
        faulted = tag.getBoolean("Faulted");
        if (!clientPacket) {
            overloadTicks = tag.getInt("OverloadTicks");
        }
    }
}
