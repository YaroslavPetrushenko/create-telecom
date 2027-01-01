package com.createtelecom.blockentity;

import com.createtelecom.block.NodeStatus;
import com.createtelecom.block.ProviderTerminalBlock;
import com.createtelecom.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
    public void tick() {
        super.tick();
        if (getLevel() == null || getLevel().isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(ProviderTerminalBlock.STATUS)) {
            return;
        }
        NodeStatus status = isOverStressed() ? NodeStatus.WARNING
                : Math.abs(getSpeed()) > 1.0e-4F ? NodeStatus.ACTIVE : NodeStatus.IDLE;
        if (state.getValue(ProviderTerminalBlock.STATUS) != status) {
            getLevel().setBlock(worldPosition,
                    state.setValue(ProviderTerminalBlock.STATUS, status), 3);
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.translatable("goggle.createtelecom.title_terminal").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(providerId == null
                        ? "goggle.createtelecom.provider_unlinked" : "goggle.createtelecom.provider_linked")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("goggle.createtelecom.terminal_hint").withStyle(ChatFormatting.GRAY));
        return true;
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
