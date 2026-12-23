package com.createtelecom.provider;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * One named offer in the provider's public price list.
 *
 * <p>Price is one vanilla item stack; duration is measured in in-game days
 * (Minecraft day = 24000 ticks).</p>
 */
public final class TariffOffer {
    private final UUID id;
    private String name;
    private TariffType type;
    private ItemStack price;
    private int durationDays;

    public TariffOffer(UUID id, String name, TariffType type, ItemStack price, int durationDays) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.type = type == null ? TariffType.MOBILE : type;
        this.price = price == null ? ItemStack.EMPTY : price.copy();
        this.durationDays = Math.max(1, durationDays);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? "" : name;
    }

    public TariffType getType() {
        return type;
    }

    public void setType(TariffType type) {
        this.type = type == null ? TariffType.MOBILE : type;
    }

    public ItemStack getPrice() {
        return price;
    }

    public void setPrice(ItemStack price) {
        this.price = price == null ? ItemStack.EMPTY : price.copy();
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        this.durationDays = Math.max(1, durationDays);
    }

    public long durationTicks() {
        return (long) durationDays * 24000L;
    }

    public TariffOffer copy() {
        return new TariffOffer(id, name, type, price.copy(), durationDays);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Name", name);
        tag.putString("Type", type.name());
        tag.putInt("DurationDays", durationDays);
        if (!price.isEmpty()) {
            tag.put("Price", price.save(registries));
        }
        return tag;
    }

    public static TariffOffer load(CompoundTag tag, HolderLookup.Provider registries) {
        UUID id = tag.hasUUID("Id") ? tag.getUUID("Id") : UUID.randomUUID();
        String name = tag.getString("Name");
        TariffType type;
        try {
            type = TariffType.valueOf(tag.getString("Type"));
        } catch (IllegalArgumentException ignored) {
            type = TariffType.MOBILE;
        }
        ItemStack price = tag.contains("Price")
                ? ItemStack.parse(registries, tag.getCompound("Price")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        int days = Math.max(1, tag.getInt("DurationDays"));
        return new TariffOffer(id, name, type, price, days);
    }
}
