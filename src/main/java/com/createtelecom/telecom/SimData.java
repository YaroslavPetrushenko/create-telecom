package com.createtelecom.telecom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/**
 * Data stored on a SIM card item: owning provider, phone number and the
 * currently active mobile tariff subscription.
 */
public record SimData(UUID providerId, String phoneNumber, String tariffName, long expiresAt) {
    public static final Codec<SimData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("provider").forGetter(SimData::providerId),
            Codec.STRING.fieldOf("number").forGetter(SimData::phoneNumber),
            Codec.STRING.optionalFieldOf("tariff", "").forGetter(SimData::tariffName),
            Codec.LONG.optionalFieldOf("expires_at", 0L).forGetter(SimData::expiresAt)
    ).apply(instance, SimData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SimData> STREAM_CODEC =
            StreamCodec.of(
                    (RegistryFriendlyByteBuf buf, SimData data) -> {
                        buf.writeUUID(data.providerId());
                        buf.writeUtf(data.phoneNumber());
                        buf.writeUtf(data.tariffName());
                        buf.writeLong(data.expiresAt());
                    },
                    buf -> new SimData(buf.readUUID(), buf.readUtf(), buf.readUtf(), buf.readLong()));

    public boolean hasActiveTariff(long gameTime) {
        return expiresAt > gameTime;
    }

    public long remainingTicks(long gameTime) {
        return Math.max(0L, expiresAt - gameTime);
    }

    public SimData withSubscription(String newTariffName, long newExpiresAt) {
        return new SimData(providerId, phoneNumber, newTariffName, newExpiresAt);
    }
}
