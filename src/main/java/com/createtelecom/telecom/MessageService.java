package com.createtelecom.telecom;

import com.createtelecom.provider.ProviderSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.UUID;

/**
 * Server-authoritative message broker. Messages are stored centrally, get a
 * signal-dependent delay and are only delivered while the recipient has a
 * working phone, an active tariff and radio coverage.
 */
public final class MessageService {
    public static final int MAX_TEXT_LENGTH = 256;
    /** Undeliverable messages expire so they stop counting as pending load. */
    public static final long PENDING_TTL_TICKS = 72_000L;
    /** Bounded central history; delivered messages beyond this are dropped oldest-first. */
    public static final int MAX_STORED_MESSAGES = 512;

    private MessageService() {
    }

    public record SendResult(boolean ok, String message) {
    }

    public static int deliveryDelayTicks(float signalStrength) {
        return deliveryDelayTicks(signalStrength, false);
    }

    public static int deliveryDelayTicks(float signalStrength, boolean overloaded) {
        return MessageDelay.ticks(signalStrength, overloaded);
    }

    /**
     * Queues a message. The caller must already have checked SIM, tariff, radio
     * coverage and that the sender's provider network is online.
     */
    public static MessageRecord queue(ServerLevel level, SimData sender, String recipient,
                                      String text, float signalStrength, boolean overloaded) {
        return queue(level, sender.providerId(), sender.phoneNumber(),
                recipient, text, signalStrength, overloaded);
    }

    /**
     * Queues a message through an explicit sending provider (for example a
     * home Wi-Fi provider which is different from the SIM provider).
     */
    public static MessageRecord queue(ServerLevel level, UUID sendingProviderId, String fromNumber,
                                      String recipient, String text, float signalStrength,
                                      boolean overloaded) {
        ProviderSavedData data = ProviderSavedData.get(level);
        long now = level.getGameTime();
        MessageRecord record = new MessageRecord(
                data.allocateMessageId(),
                sendingProviderId,
                fromNumber,
                recipient,
                text,
                now,
                now + deliveryDelayTicks(signalStrength, overloaded),
                -1L);
        data.getMessages().add(record);
        data.setDirty();
        return record;
    }

    /**
     * Full validation of a message sent from a phone item in the player's
     * inventory. Works both for the phone screen and for the debug command.
     */
    public static SendResult trySendFromPhone(ServerPlayer player, String number, String text) {
        ItemStack phone = PhoneInventory.findPhone(player);
        if (phone.isEmpty()) {
            return new SendResult(false, "The phone was not found in inventory.");
        }
        PhoneData phoneData = PhoneInventory.phoneData(phone);
        SimData sim = PhoneInventory.simData(phone);
        if (sim == null) {
            return new SendResult(false, "The phone does not have a SIM.");
        }
        if (!number.matches("[0-9]{4,20}")) {
            return new SendResult(false, "The number must consist of 4–20 digits.");
        }
        if (text.isEmpty()) {
            return new SendResult(false, "The message is empty.");
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            return new SendResult(false, "Message is longer " + MAX_TEXT_LENGTH + " characters.");
        }

        ServerLevel level = player.serverLevel();
        SignalService.SignalInfo signal = SignalService.signalFor(level, player, phoneData);
        boolean mobileOk = sim.hasActiveTariff(level.getGameTime()) && signal.connected();
        HomeInternetService.WifiInfo wifi = HomeInternetService.findConnectedWifi(level, player, phoneData);

        MessageRecord record;
        String mode;
        if (wifi.connected()) {
            var homeProvider = ProviderSavedData.get(level).getProvider(wifi.providerId());
            boolean slow = homeProvider != null
                    && com.createtelecom.network.ProviderNetwork.inspect(level, homeProvider).isOverloaded();
            record = queue(level, wifi.providerId(), sim.phoneNumber(), number, text, 0.8F, slow);
            mode = "Wi-Fi";
        } else if (mobileOk) {
            record = queue(level, sim, number, text, signal.strength(), signal.slow());
            mode = "mobile network " + signal.effectiveGeneration() + "G";
        } else {
            return new SendResult(false,
                    "No connection: you need Wi-Fi or a working mobile network with an active tariff.");
        }
        return new SendResult(true, "The message was accepted by the network (" + mode + "), delivery via "
                + (record.getDeliverAt() - level.getGameTime()) + " ticks.");
    }

    /** Called at the end of every server tick. */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ProviderSavedData data = ProviderSavedData.get(server.overworld());
        List<MessageRecord> messages = data.getMessages();
        boolean hasPending = false;
        for (MessageRecord message : messages) {
            if (!message.isDelivered()) {
                hasPending = true;
                break;
            }
        }
        if (!hasPending) {
            return;
        }

        long now = server.overworld().getGameTime();
        boolean expired = messages.removeIf(message ->
                !message.isDelivered() && now - message.getCreatedAt() >= PENDING_TTL_TICKS);
        while (messages.size() > MAX_STORED_MESSAGES) {
            MessageRecord oldestDelivered = null;
            for (MessageRecord message : messages) {
                if (message.isDelivered()
                        && (oldestDelivered == null || message.getDeliveredAt() < oldestDelivered.getDeliveredAt())) {
                    oldestDelivered = message;
                }
            }
            if (oldestDelivered == null) {
                break;
            }
            messages.remove(oldestDelivered);
            expired = true;
        }
        if (expired) {
            data.setDirty();
        }
        for (MessageRecord message : messages) {
            if (message.isDelivered() || message.getDeliverAt() > now) {
                continue;
            }
            ServerPlayer recipient = PhoneInventory.findPlayerByNumber(server, message.getToNumber());
            if (recipient == null) {
                continue;
            }
            ItemStack phoneStack = PhoneInventory.findPhoneByNumber(recipient, message.getToNumber());
            if (phoneStack.isEmpty()) {
                continue;
            }
            PhoneData phoneData = PhoneInventory.phoneData(phoneStack);
            SimData sim = PhoneInventory.simData(phoneStack);
            if (sim == null) {
                continue;
            }
            SignalService.SignalInfo signal = SignalService.signalFor(
                    recipient.serverLevel(), recipient, phoneData);
            boolean reachable = signal.connected() && sim.hasActiveTariff(now);
            if (!reachable) {
                reachable = HomeInternetService.findConnectedWifi(recipient.serverLevel(),
                        recipient, phoneData).connected();
            }
            if (!reachable) {
                continue;
            }
            message.markDelivered(now);
            data.setDirty();
            recipient.displayClientMessage(Component.translatable(
                            "message.createtelecom.new_message",
                            message.getFromNumber(), message.getText())
                    .withStyle(ChatFormatting.AQUA), false);
        }
    }
}
