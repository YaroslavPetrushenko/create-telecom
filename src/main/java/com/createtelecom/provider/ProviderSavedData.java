package com.createtelecom.provider;

import com.createtelecom.telecom.MessageRecord;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * All providers are stored once for the whole server in the overworld's
 * SavedData. Block entities only hold references (provider id), so unloading
 * chunks or restarting the server never loses provider data.
 */
public final class ProviderSavedData extends SavedData {
    private static final String DATA_NAME = "createtelecom_providers";
    private static final SavedData.Factory<ProviderSavedData> FACTORY =
            new SavedData.Factory<>(ProviderSavedData::new, ProviderSavedData::load);

    private final Map<UUID, ProviderData> providers = new LinkedHashMap<>();
    private long nextPhoneNumber = 100000L;
    private final List<MessageRecord> messages = new ArrayList<>();
    private long nextMessageId = 1L;
    private final Set<GlobalPos> routers = new java.util.LinkedHashSet<>();
    private final Set<GlobalPos> computers = new java.util.LinkedHashSet<>();
    private final Set<GlobalPos> switches = new java.util.LinkedHashSet<>();
    private final Set<GlobalPos> poles = new java.util.LinkedHashSet<>();
    /** All placed transceivers are candidates for wireless backhaul discovery. */
    private final Set<GlobalPos> transceivers = new java.util.LinkedHashSet<>();

    public ProviderSavedData() {
    }

    public static ProviderSavedData get(ServerLevel level) {
        MinecraftServer server = level.getServer();
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    @Nullable
    public static ProviderSavedData getNullable(net.minecraft.world.level.Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return get(serverLevel);
        }
        return null;
    }

    public ProviderData createProvider(UUID owner, String ownerName, String name) {
        ProviderData data = new ProviderData(UUID.randomUUID(), owner, ownerName, name);
        providers.put(data.getId(), data);
        setDirty();
        return data;
    }

    @Nullable
    public ProviderData getProvider(UUID id) {
        return id == null ? null : providers.get(id);
    }

    public Collection<ProviderData> getProviders() {
        return providers.values();
    }

    public List<ProviderData> getProvidersOwnedBy(UUID player) {
        List<ProviderData> result = new ArrayList<>();
        for (ProviderData provider : providers.values()) {
            if (provider.isOwner(player)) {
                result.add(provider);
            }
        }
        return result;
    }

    public List<ProviderData> getProvidersManagedBy(UUID player) {
        List<ProviderData> result = new ArrayList<>();
        for (ProviderData provider : providers.values()) {
            if (provider.canManage(player)) {
                result.add(provider);
            }
        }
        return result;
    }

    public String allocatePhoneNumber() {
        String number = Long.toString(nextPhoneNumber++);
        setDirty();
        return number;
    }

    public boolean removeProvider(UUID id) {
        boolean removed = providers.remove(id) != null;
        if (removed) {
            setDirty();
        }
        return removed;
    }

    public List<MessageRecord> getMessages() {
        return messages;
    }

    public long allocateMessageId() {
        long id = nextMessageId++;
        setDirty();
        return id;
    }

    public Set<GlobalPos> getRouters() {
        return routers;
    }

    public Set<GlobalPos> getComputers() {
        return computers;
    }

    public Set<GlobalPos> getSwitches() {
        return switches;
    }

    public Set<GlobalPos> getPoles() {
        return poles;
    }

    public Set<GlobalPos> getTransceivers() {
        return transceivers;
    }

    public void registerRouter(GlobalPos pos) {
        if (routers.add(pos)) {
            setDirty();
        }
    }

    public void unregisterRouter(GlobalPos pos) {
        if (routers.remove(pos)) {
            setDirty();
        }
    }

    public void registerComputer(GlobalPos pos) {
        if (computers.add(pos)) {
            setDirty();
        }
    }

    public void unregisterComputer(GlobalPos pos) {
        if (computers.remove(pos)) {
            setDirty();
        }
    }

    public void registerSwitch(GlobalPos pos) {
        if (switches.add(pos)) {
            setDirty();
        }
    }

    public void unregisterSwitch(GlobalPos pos) {
        if (switches.remove(pos)) {
            setDirty();
        }
    }

    public void registerPole(GlobalPos pos) {
        if (poles.add(pos)) {
            setDirty();
        }
    }

    public void unregisterPole(GlobalPos pos) {
        if (poles.remove(pos)) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("NextPhoneNumber", nextPhoneNumber);
        tag.putLong("NextMessageId", nextMessageId);
        ListTag list = new ListTag();
        for (ProviderData provider : providers.values()) {
            list.add(provider.save(registries));
        }
        tag.put("Providers", list);
        ListTag messageList = new ListTag();
        for (MessageRecord message : messages) {
            messageList.add(message.save());
        }
        tag.put("Messages", messageList);
        tag.put("Routers", savePositions(routers));
        tag.put("Computers", savePositions(computers));
        tag.put("Switches", savePositions(switches));
        tag.put("Poles", savePositions(poles));
        tag.put("Transceivers", savePositions(transceivers));
        return tag;
    }

    public static ProviderSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ProviderSavedData data = new ProviderSavedData();
        data.nextPhoneNumber = Math.max(100000L, tag.getLong("NextPhoneNumber"));
        data.nextMessageId = Math.max(1L, tag.getLong("NextMessageId"));
        ListTag list = tag.getList("Providers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ProviderData provider = ProviderData.load(list.getCompound(i), registries);
            data.providers.put(provider.getId(), provider);
        }
        ListTag messageList = tag.getList("Messages", Tag.TAG_COMPOUND);
        for (int i = 0; i < messageList.size(); i++) {
            data.messages.add(MessageRecord.load(messageList.getCompound(i)));
        }
        for (var entry : tag.getList("Routers", Tag.TAG_COMPOUND)) {
            GlobalPos pos = ProviderData.loadGlobalPos((CompoundTag) entry);
            if (pos != null) {
                data.routers.add(pos);
            }
        }
        for (var entry : tag.getList("Computers", Tag.TAG_COMPOUND)) {
            GlobalPos pos = ProviderData.loadGlobalPos((CompoundTag) entry);
            if (pos != null) {
                data.computers.add(pos);
            }
        }
        for (var entry : tag.getList("Switches", Tag.TAG_COMPOUND)) {
            GlobalPos pos = ProviderData.loadGlobalPos((CompoundTag) entry);
            if (pos != null) {
                data.switches.add(pos);
            }
        }
        for (var entry : tag.getList("Poles", Tag.TAG_COMPOUND)) {
            GlobalPos pos = ProviderData.loadGlobalPos((CompoundTag) entry);
            if (pos != null) {
                data.poles.add(pos);
            }
        }
        for (var entry : tag.getList("Transceivers", Tag.TAG_COMPOUND)) {
            GlobalPos pos = ProviderData.loadGlobalPos((CompoundTag) entry);
            if (pos != null) {
                data.transceivers.add(pos);
            }
        }
        return data;
    }

    private static ListTag savePositions(Set<GlobalPos> positions) {
        ListTag list = new ListTag();
        for (GlobalPos pos : positions) {
            list.add(ProviderData.saveGlobalPos(pos));
        }
        return list;
    }
}
