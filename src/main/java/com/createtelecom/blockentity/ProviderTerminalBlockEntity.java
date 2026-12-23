package com.createtelecom.blockentity;

import com.createtelecom.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

/** Kinetic main terminal of a provider. Provider records live in ProviderSavedData. */
public class ProviderTerminalBlockEntity extends KineticBlockEntity {
    private UUID providerId;

    public ProviderTerminalBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.PROVIDER_TERMINAL.get(), pos, state);
    }

    public ProviderTerminalBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public UUID getProviderId() {
        return providerId;
    }

    public void setProviderId(UUID providerId) {
        this.providerId = providerId;
        notifyUpdate();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (providerId != null) {
            tag.putUUID("ProviderId", providerId);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        providerId = tag.hasUUID("ProviderId") ? tag.getUUID("ProviderId") : null;
    }
}
