package com.createtelecom.provider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent record of one player-created provider.
 */
public final class ProviderData {
    public static final int CASHBOX_SLOTS = 27;

    private final UUID id;
    private UUID owner;
    private String ownerName = "";
    private String name;
    private final Set<UUID> managers = new HashSet<>();
    private final List<TariffOffer> offers = new ArrayList<>();
    private final List<ItemStack> cashbox = new ArrayList<>();
    private GlobalPos mainTransceiver;
    /** Servers that have ever become part of this provider's wired backbone. */
    private final Set<GlobalPos> servers = new LinkedHashSet<>();

    public ProviderData(UUID id, UUID owner, String ownerName, String name) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.name = name == null || name.isBlank() ? "Provider" : name;
        for (int i = 0; i < CASHBOX_SLOTS; i++) {
            cashbox.add(ItemStack.EMPTY);
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwner() {
        return owner;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public boolean isOwner(UUID player) {
        return owner.equals(player);
    }

    public boolean canManage(UUID player) {
        return owner.equals(player) || managers.contains(player);
    }

    public Set<UUID> getManagers() {
        return managers;
    }

    public boolean addManager(UUID player) {
        return player != null && !owner.equals(player) && managers.add(player);
    }

    public boolean removeManager(UUID player) {
        return player != null && managers.remove(player);
    }

    public List<TariffOffer> getOffers() {
        return offers;
    }

    public List<ItemStack> getCashbox() {
        return cashbox;
    }

    public GlobalPos getMainTransceiver() {
        return mainTransceiver;
    }

    public void setMainTransceiver(BlockPos pos, ResourceKey<Level> dimension) {
        this.mainTransceiver = GlobalPos.of(dimension, pos.immutable());
    }

    public void clearMainTransceiver() {
        this.mainTransceiver = null;
    }

    public Set<GlobalPos> getServers() {
        return servers;
    }

    public UUID addOffer(String offerName, TariffType type, ItemStack price, int durationDays) {
        TariffOffer offer = new TariffOffer(UUID.randomUUID(), offerName, type, price, durationDays);
        offers.add(offer);
        return offer.getId();
    }

    public TariffOffer findOffer(UUID offerId) {
        if (offerId == null) {
            return null;
        }
        for (TariffOffer offer : offers) {
            if (offer.getId().equals(offerId)) {
                return offer;
            }
        }
        return null;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
        tag.putString("Name", name);
        if (mainTransceiver != null) {
            tag.put("MainTransceiver", saveGlobalPos(mainTransceiver));
        }
        ListTag serversTag = new ListTag();
        for (GlobalPos server : servers) {
            serversTag.add(saveGlobalPos(server));
        }
        tag.put("Servers", serversTag);

        ListTag managersTag = new ListTag();
        for (UUID manager : managers) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", manager);
            managersTag.add(entry);
        }
        tag.put("Managers", managersTag);

        ListTag offersTag = new ListTag();
        for (TariffOffer offer : offers) {
            offersTag.add(offer.save(registries));
        }
        tag.put("Offers", offersTag);

        ListTag cashboxTag = new ListTag();
        for (ItemStack stack : cashbox) {
            if (stack.isEmpty()) {
                cashboxTag.add(new CompoundTag());
            } else {
                cashboxTag.add(stack.save(registries));
            }
        }
        tag.put("Cashbox", cashboxTag);
        return tag;
    }

    public static ProviderData load(CompoundTag tag, HolderLookup.Provider registries) {
        UUID id = tag.getUUID("Id");
        UUID owner = tag.getUUID("Owner");
        ProviderData data = new ProviderData(id, owner, tag.getString("OwnerName"), tag.getString("Name"));
        if (tag.contains("MainTransceiver")) {
            data.mainTransceiver = loadGlobalPos(tag.getCompound("MainTransceiver"));
        }
        ListTag serversTag = tag.getList("Servers", Tag.TAG_COMPOUND);
        for (int i = 0; i < serversTag.size(); i++) {
            GlobalPos server = loadGlobalPos(serversTag.getCompound(i));
            if (server != null) {
                data.servers.add(server);
            }
        }

        ListTag managersTag = tag.getList("Managers", Tag.TAG_COMPOUND);
        for (int i = 0; i < managersTag.size(); i++) {
            CompoundTag entry = managersTag.getCompound(i);
            if (entry.hasUUID("Id")) {
                data.managers.add(entry.getUUID("Id"));
            }
        }

        ListTag offersTag = tag.getList("Offers", Tag.TAG_COMPOUND);
        for (int i = 0; i < offersTag.size(); i++) {
            data.offers.add(TariffOffer.load(offersTag.getCompound(i), registries));
        }

        ListTag cashboxTag = tag.getList("Cashbox", Tag.TAG_COMPOUND);
        for (int i = 0; i < cashboxTag.size() && i < CASHBOX_SLOTS; i++) {
            CompoundTag entry = cashboxTag.getCompound(i);
            ItemStack stack = entry.isEmpty()
                    ? ItemStack.EMPTY
                    : ItemStack.parse(registries, entry).orElse(ItemStack.EMPTY);
            data.cashbox.set(i, stack);
        }
        return data;
    }

    public static CompoundTag saveGlobalPos(GlobalPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dimension", pos.dimension().location().toString());
        tag.putInt("X", pos.pos().getX());
        tag.putInt("Y", pos.pos().getY());
        tag.putInt("Z", pos.pos().getZ());
        return tag;
    }

    public static GlobalPos loadGlobalPos(CompoundTag tag) {
        ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString("Dimension"));
        if (dimensionId == null) {
            return null;
        }
        return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimensionId),
                new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")));
    }
}
