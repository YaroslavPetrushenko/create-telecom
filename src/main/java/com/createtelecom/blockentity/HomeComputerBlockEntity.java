package com.createtelecom.blockentity;

import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.registry.ModBlockEntities;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;

/** Home PC. Wi-Fi connection and traffic jobs will be added in the home-internet stage. */
public class HomeComputerBlockEntity extends SmartBlockEntity {
    private UUID owner;
    private boolean downloading;
    private int totalTicks;
    private int remainingTicks;
    private double trafficLoad;
    private UUID trafficProviderId;
    private String profile = "";

    public HomeComputerBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.HOME_COMPUTER.get(), pos, state);
    }

    public HomeComputerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel serverLevel) {
            // Self-heal the registration for computers loaded from older saves.
            ProviderSavedData.get(serverLevel).registerComputer(
                    GlobalPos.of(serverLevel.dimension(), worldPosition));
        }
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        if (getLevel() != null) {
            setChanged();
        }
    }

    public boolean isDownloading() {
        return downloading && remainingTicks > 0;
    }

    public int getTotalTicks() {
        return totalTicks;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public double getTrafficLoad() {
        return isDownloading() ? trafficLoad : 0.0D;
    }

    public UUID getTrafficProviderId() {
        return trafficProviderId;
    }

    public String getProfile() {
        return profile;
    }

    public void startDownload(String profile, int totalTicks, double trafficLoad, UUID providerId) {
        this.profile = profile;
        this.totalTicks = Math.max(1, totalTicks);
        this.remainingTicks = this.totalTicks;
        this.trafficLoad = Math.max(0.0D, trafficLoad);
        this.trafficProviderId = providerId;
        this.downloading = true;
        notifyUpdate();
    }

    public void setDownloadActive(boolean active) {
        if (this.downloading != active) {
            this.downloading = active;
            if (!active) {
                this.remainingTicks = 0;
            }
            notifyUpdate();
        }
    }

    public void advanceDownload(int ticks) {
        if (downloading && remainingTicks > 0) {
            remainingTicks = Math.max(0, remainingTicks - ticks);
            if (remainingTicks == 0) {
                downloading = false;
                notifyUpdate();
            } else if (getLevel() != null) {
                setChanged();
            }
        }
    }

    public void stopDownload() {
        downloading = false;
        remainingTicks = 0;
        trafficLoad = 0.0D;
        trafficProviderId = null;
        profile = "";
        notifyUpdate();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putBoolean("Downloading", downloading);
        tag.putInt("RemainingTicks", remainingTicks);
        tag.putInt("TotalTicks", totalTicks);
        if (trafficProviderId != null) {
            tag.putUUID("TrafficProvider", trafficProviderId);
        }
        if (!clientPacket) {
            tag.putDouble("TrafficLoad", trafficLoad);
            tag.putString("Profile", profile);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        downloading = tag.getBoolean("Downloading");
        remainingTicks = tag.getInt("RemainingTicks");
        totalTicks = tag.getInt("TotalTicks");
        trafficProviderId = tag.hasUUID("TrafficProvider") ? tag.getUUID("TrafficProvider") : null;
        trafficLoad = tag.getDouble("TrafficLoad");
        profile = tag.getString("Profile");
    }
}
