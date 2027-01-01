package com.createtelecom.blockentity;

import com.createtelecom.block.NodeStatus;
import com.createtelecom.block.SignalTransceiverBlock;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Transmitter/receiver at the top of a provider tower. Level is numeric and
 * not limited to three; generation is a separate data-driven scale (2G..).
 */
public class SignalTransceiverBlockEntity extends KineticBlockEntity {
    public static final int MIN_LEVEL = 1;
    public static final int MIN_GENERATION = 2;
    public static final int DEFAULT_MAX_GENERATION = 6;

    private int level = MIN_LEVEL;
    private int generation = MIN_GENERATION;
    private boolean mainTower;
    private int antennaLevel;
    private int amplifierLevel;

    public SignalTransceiverBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.SIGNAL_TRANSCEIVER.get(), pos, state);
    }

    public SignalTransceiverBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getUpgradeLevel() {
        return level;
    }

    public void setUpgradeLevel(int level) {
        this.level = Math.max(MIN_LEVEL, level);
        notifyUpdate();
    }

    public int getGeneration() {
        return generation;
    }

    public void setGeneration(int generation) {
        this.generation = Math.max(MIN_GENERATION, Math.min(DEFAULT_MAX_GENERATION, generation));
        notifyUpdate();
    }

    public boolean isMainTower() {
        return mainTower;
    }

    public void setMainTower(boolean mainTower) {
        this.mainTower = mainTower;
        notifyUpdate();
    }

    public int getAntennaLevel() {
        return antennaLevel;
    }

    public void setAntennaLevel(int antennaLevel) {
        this.antennaLevel = Math.max(0, antennaLevel);
        notifyUpdate();
    }

    public int getAmplifierLevel() {
        return amplifierLevel;
    }

    public void setAmplifierLevel(int amplifierLevel) {
        this.amplifierLevel = Math.max(0, amplifierLevel);
        notifyUpdate();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void tick() {
        super.tick();
        if (getLevel() instanceof ServerLevel serverLevel) {
            ProviderSavedData data = ProviderSavedData.get(serverLevel);
            if (data.getTransceivers().add(GlobalPos.of(serverLevel.dimension(), worldPosition))) {
                data.setDirty();
            }
            BlockState state = getBlockState();
            if (state.hasProperty(SignalTransceiverBlock.STATUS)) {
                NodeStatus status = isOverStressed() ? NodeStatus.WARNING
                        : Math.abs(getSpeed()) > 1.0e-4F ? NodeStatus.ACTIVE : NodeStatus.IDLE;
                if (state.getValue(SignalTransceiverBlock.STATUS) != status) {
                    serverLevel.setBlock(worldPosition,
                            state.setValue(SignalTransceiverBlock.STATUS, status), 3);
                }
            }
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.translatable("goggle.createtelecom.title_transceiver").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("goggle.createtelecom.transceiver_line", level, generation + "G")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("goggle.createtelecom.antenna_line", antennaLevel, amplifierLevel)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("goggle.createtelecom.main_tower",
                        Component.translatable(mainTower ? "goggle.createtelecom.yes" : "goggle.createtelecom.no"))
                .withStyle(ChatFormatting.GRAY));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Level", level);
        tag.putInt("Generation", generation);
        tag.putBoolean("MainTower", mainTower);
        tag.putInt("AntennaLevel", antennaLevel);
        tag.putInt("AmplifierLevel", amplifierLevel);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        level = Math.max(MIN_LEVEL, tag.getInt("Level"));
        int savedGeneration = tag.getInt("Generation") == 0 ? MIN_GENERATION : tag.getInt("Generation");
        generation = Math.max(MIN_GENERATION, Math.min(DEFAULT_MAX_GENERATION, savedGeneration));
        mainTower = tag.getBoolean("MainTower");
        antennaLevel = tag.getInt("AntennaLevel");
        amplifierLevel = tag.getInt("AmplifierLevel");
    }
}
