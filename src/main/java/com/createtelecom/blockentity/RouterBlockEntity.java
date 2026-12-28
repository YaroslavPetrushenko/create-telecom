package com.createtelecom.blockentity;

import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.provider.ProviderSavedData;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** Home router. Fields are kept here so the home-internet stage can build on them. */
public class RouterBlockEntity extends SmartBlockEntity {
    private UUID owner;
    private UUID providerId;
    private String tariffName = "";
    private long expiresAt;
    private final Set<UUID> managers = new LinkedHashSet<>();
    private String networkName = "";
    private String password = "";
    /** Per-router Wi-Fi radius in blocks; 0 keeps the server config default. */
    private int wifiRadius;

    public RouterBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.ROUTER.get(), pos, state);
    }

    public RouterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        notifyUpdate();
    }

    public UUID getProviderId() {
        return providerId;
    }

    public void setProviderId(UUID providerId) {
        this.providerId = providerId;
        notifyUpdate();
    }

    public String getTariffName() {
        return tariffName;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public boolean hasActiveTariff(long gameTime) {
        return providerId != null && expiresAt > gameTime;
    }

    public void activateTariff(UUID providerId, String tariffName, long expiresAt) {
        this.providerId = providerId;
        this.tariffName = tariffName == null ? "" : tariffName;
        this.expiresAt = expiresAt;
        notifyUpdate();
    }

    public boolean canManage(UUID player) {
        return player != null && (player.equals(owner) || managers.contains(player));
    }

    public Set<UUID> getManagers() {
        return managers;
    }

    public boolean addManager(UUID player) {
        if (player == null || player.equals(owner)) {
            return false;
        }
        boolean changed = managers.add(player);
        if (changed) {
            notifyUpdate();
        }
        return changed;
    }

    public boolean removeManager(UUID player) {
        boolean changed = managers.remove(player);
        if (changed) {
            notifyUpdate();
        }
        return changed;
    }

    public String getNetworkName() {
        return networkName == null || networkName.isBlank() ? "Telecom Wi-Fi" : networkName;
    }

    public void setNetworkName(String networkName) {
        String cleaned = networkName == null ? "" : networkName.trim();
        this.networkName = cleaned.length() > 32 ? cleaned.substring(0, 32) : cleaned;
        notifyUpdate();
    }

    public String getPassword() {
        return password == null ? "" : password;
    }

    public void setPassword(String password) {
        String cleaned = password == null ? "" : password.trim();
        this.password = cleaned.length() > 32 ? cleaned.substring(0, 32) : cleaned;
        notifyUpdate();
    }

    public int getWifiRadius() {
        if (wifiRadius > 0) {
            return Math.min(256, wifiRadius);
        }
        return Math.max(1, (int) Math.round(com.createtelecom.telecom.TelecomBalance.WIFI_RADIUS));
    }

    public void setWifiRadius(int radius) {
        this.wifiRadius = Math.max(0, Math.min(256, radius));
        notifyUpdate();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel serverLevel) {
            // Self-heal the registration for towns loaded from older saves.
            ProviderSavedData.get(serverLevel).registerRouter(
                    GlobalPos.of(serverLevel.dimension(), worldPosition));
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        if (providerId != null) {
            tag.putUUID("ProviderId", providerId);
        }
        tag.putString("TariffName", tariffName);
        tag.putLong("ExpiresAt", expiresAt);
        tag.putString("NetworkName", networkName);
        tag.putString("Password", password);
        tag.putInt("WifiRadius", wifiRadius);
        ListTag managerList = new ListTag();
        for (UUID manager : managers) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", manager);
            managerList.add(entry);
        }
        tag.put("Managers", managerList);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        providerId = tag.hasUUID("ProviderId") ? tag.getUUID("ProviderId") : null;
        tariffName = tag.getString("TariffName");
        expiresAt = tag.getLong("ExpiresAt");
        networkName = tag.getString("NetworkName");
        password = tag.getString("Password");
        wifiRadius = tag.getInt("WifiRadius");
        managers.clear();
        ListTag managerList = tag.getList("Managers", Tag.TAG_COMPOUND);
        for (int i = 0; i < managerList.size(); i++) {
            CompoundTag entry = managerList.getCompound(i);
            if (entry.hasUUID("Id")) {
                managers.add(entry.getUUID("Id"));
            }
        }
    }
}
