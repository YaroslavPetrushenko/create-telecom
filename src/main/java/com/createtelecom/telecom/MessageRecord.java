package com.createtelecom.telecom;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/**
 * A phone message stored centrally. Delivered messages stay in the history.
 */
public final class MessageRecord {
    private final long id;
    private final UUID providerId;
    private final String fromNumber;
    private final String toNumber;
    private final String text;
    private final long createdAt;
    private final long deliverAt;
    private long deliveredAt;

    public MessageRecord(long id, UUID providerId, String fromNumber, String toNumber, String text,
                         long createdAt, long deliverAt, long deliveredAt) {
        this.id = id;
        this.providerId = providerId;
        this.fromNumber = fromNumber;
        this.toNumber = toNumber;
        this.text = text;
        this.createdAt = createdAt;
        this.deliverAt = deliverAt;
        this.deliveredAt = deliveredAt;
    }

    public long getId() {
        return id;
    }

    public UUID getProviderId() {
        return providerId;
    }

    public String getFromNumber() {
        return fromNumber;
    }

    public String getToNumber() {
        return toNumber;
    }

    public String getText() {
        return text;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getDeliverAt() {
        return deliverAt;
    }

    public long getDeliveredAt() {
        return deliveredAt;
    }

    public boolean isDelivered() {
        return deliveredAt >= 0L;
    }

    public void markDelivered(long gameTime) {
        this.deliveredAt = gameTime;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Id", id);
        if (providerId != null) {
            tag.putUUID("ProviderId", providerId);
        }
        tag.putString("From", fromNumber);
        tag.putString("To", toNumber);
        tag.putString("Text", text);
        tag.putLong("CreatedAt", createdAt);
        tag.putLong("DeliverAt", deliverAt);
        tag.putLong("DeliveredAt", deliveredAt);
        return tag;
    }

    public static MessageRecord load(CompoundTag tag) {
        return new MessageRecord(
                tag.getLong("Id"),
                tag.hasUUID("ProviderId") ? tag.getUUID("ProviderId") : null,
                tag.getString("From"),
                tag.getString("To"),
                tag.getString("Text"),
                tag.getLong("CreatedAt"),
                tag.getLong("DeliverAt"),
                tag.contains("DeliveredAt") ? tag.getLong("DeliveredAt") : -1L);
    }
}
