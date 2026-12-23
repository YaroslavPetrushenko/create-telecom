package com.createtelecom.telecom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Persistent data of a phone item: installed SIM and the highest mobile
 * generation the phone can receive.
 */
public record PhoneData(int maxGeneration, ItemStack sim, String wifiRouter) {
    public static final int BASE_GENERATION = 2;
    public static final PhoneData EMPTY = new PhoneData(BASE_GENERATION, ItemStack.EMPTY, "");

    public PhoneData {
        maxGeneration = Math.max(BASE_GENERATION, maxGeneration);
        sim = sim == null ? ItemStack.EMPTY : sim.copy();
        wifiRouter = wifiRouter == null ? "" : wifiRouter;
    }

    public PhoneData(int maxGeneration, ItemStack sim) {
        this(maxGeneration, sim, "");
    }

    public static final Codec<PhoneData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("max_generation", BASE_GENERATION).forGetter(PhoneData::maxGeneration),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("sim", ItemStack.EMPTY).forGetter(PhoneData::sim),
            Codec.STRING.optionalFieldOf("wifi_router", "").forGetter(PhoneData::wifiRouter)
    ).apply(instance, PhoneData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PhoneData> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf buf, PhoneData data) -> {
                buf.writeVarInt(data.maxGeneration());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, data.sim());
                buf.writeUtf(data.wifiRouter(), 160);
            },
            buf -> new PhoneData(buf.readVarInt(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readUtf(160)));

    public boolean hasSim() {
        return !sim.isEmpty();
    }

    public PhoneData withSim(ItemStack newSim) {
        return new PhoneData(maxGeneration, newSim, wifiRouter);
    }

    public PhoneData withMaxGeneration(int newGeneration) {
        return new PhoneData(newGeneration, sim, wifiRouter);
    }

    public PhoneData withWifiRouter(String newWifiRouter) {
        return new PhoneData(maxGeneration, sim, newWifiRouter);
    }
}
