package com.createtelecom.network;

import com.createtelecom.CreateTelecom;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * All custom payloads of the phone and terminal interfaces. Payloads only
 * carry plain values; every action is validated again on the server.
 */
public final class TelecomPayloads {
    private TelecomPayloads() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateTelecom.MODID, path);
    }

    public record MessageLine(String otherNumber, String text, boolean outgoing, boolean delivered) {
    }

    public record OfferLine(String id, String name, String type, int days, String priceText) {
    }

    public record PhoneScreenPayload(
            boolean hasSim,
            String number,
            String providerName,
            String tariffName,
            boolean tariffActive,
            long remainingTicks,
            int maxGeneration,
            boolean wifiConnected,
            String wifiProviderName,
            String wifiSsid,
            boolean mobileConnected,
            int mobileGeneration,
            float signalStrength,
            List<MessageLine> messages
    ) implements CustomPacketPayload {
        public static final Type<PhoneScreenPayload> TYPE = new Type<>(id("phone_screen"));

        public static final StreamCodec<RegistryFriendlyByteBuf, PhoneScreenPayload> CODEC = StreamCodec.of(
                (RegistryFriendlyByteBuf buf, PhoneScreenPayload p) -> {
                    buf.writeBoolean(p.hasSim());
                    buf.writeUtf(p.number());
                    buf.writeUtf(p.providerName());
                    buf.writeUtf(p.tariffName());
                    buf.writeBoolean(p.tariffActive());
                    buf.writeVarLong(p.remainingTicks());
                    buf.writeVarInt(p.maxGeneration());
                    buf.writeBoolean(p.wifiConnected());
                    buf.writeUtf(p.wifiProviderName());
                    buf.writeUtf(p.wifiSsid());
                    buf.writeBoolean(p.mobileConnected());
                    buf.writeVarInt(p.mobileGeneration());
                    buf.writeFloat(p.signalStrength());
                    buf.writeVarInt(p.messages().size());
                    for (MessageLine line : p.messages()) {
                        buf.writeUtf(line.otherNumber());
                        buf.writeUtf(line.text());
                        buf.writeBoolean(line.outgoing());
                        buf.writeBoolean(line.delivered());
                    }
                },
                (RegistryFriendlyByteBuf buf) -> {
                    boolean hasSim = buf.readBoolean();
                    String number = buf.readUtf();
                    String providerName = buf.readUtf();
                    String tariffName = buf.readUtf();
                    boolean tariffActive = buf.readBoolean();
                    long remainingTicks = buf.readVarLong();
                    int maxGeneration = buf.readVarInt();
                    boolean wifiConnected = buf.readBoolean();
                    String wifiProviderName = buf.readUtf();
                    String wifiSsid = buf.readUtf();
                    boolean mobileConnected = buf.readBoolean();
                    int mobileGeneration = buf.readVarInt();
                    float signalStrength = buf.readFloat();
                    int count = Math.min(buf.readVarInt(), 64);
                    List<MessageLine> messages = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        messages.add(new MessageLine(buf.readUtf(), buf.readUtf(),
                                buf.readBoolean(), buf.readBoolean()));
                    }
                    return new PhoneScreenPayload(hasSim, number, providerName, tariffName,
                            tariffActive, remainingTicks, maxGeneration, wifiConnected,
                            wifiProviderName, wifiSsid, mobileConnected, mobileGeneration, signalStrength,
                            List.copyOf(messages));
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record PhoneActionPayload(String action, String recipient, String text)
            implements CustomPacketPayload {
        public static final Type<PhoneActionPayload> TYPE = new Type<>(id("phone_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PhoneActionPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, PhoneActionPayload p) -> {
                            buf.writeUtf(p.action(), 32);
                            buf.writeUtf(p.recipient(), 64);
                            buf.writeUtf(p.text(), 512);
                        },
                        buf -> new PhoneActionPayload(buf.readUtf(32), buf.readUtf(64), buf.readUtf(512)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TerminalScreenPayload(
            BlockPos pos,
            boolean hasProvider,
            String providerName,
            boolean canManage,
            boolean isOwner,
            String networkStatusKey,
            double load,
            double capacity,
            int registeredServers,
            int onlineServers,
            int cashboxItems,
            int activeUsers,
            int pendingMessages,
            double trafficLoad,
            int faultyServers,
            int terminalRpm,
            List<OfferLine> offers
    ) implements CustomPacketPayload {
        public static final Type<TerminalScreenPayload> TYPE = new Type<>(id("terminal_screen"));

        public static final StreamCodec<RegistryFriendlyByteBuf, TerminalScreenPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, TerminalScreenPayload p) -> {
                            buf.writeBlockPos(p.pos());
                            buf.writeBoolean(p.hasProvider());
                            buf.writeUtf(p.providerName());
                            buf.writeBoolean(p.canManage());
                            buf.writeBoolean(p.isOwner());
                            buf.writeUtf(p.networkStatusKey());
                            buf.writeDouble(p.load());
                            buf.writeDouble(p.capacity());
                            buf.writeVarInt(p.registeredServers());
                            buf.writeVarInt(p.onlineServers());
                            buf.writeVarInt(p.cashboxItems());
                            buf.writeVarInt(p.activeUsers());
                            buf.writeVarInt(p.pendingMessages());
                            buf.writeDouble(p.trafficLoad());
                            buf.writeVarInt(p.faultyServers());
                            buf.writeVarInt(p.terminalRpm());
                            buf.writeVarInt(p.offers().size());
                            for (OfferLine line : p.offers()) {
                                buf.writeUtf(line.id());
                                buf.writeUtf(line.name());
                                buf.writeUtf(line.type());
                                buf.writeVarInt(line.days());
                                buf.writeUtf(line.priceText());
                            }
                        },
                        (RegistryFriendlyByteBuf buf) -> {
                            BlockPos pos = buf.readBlockPos();
                            boolean hasProvider = buf.readBoolean();
                            String providerName = buf.readUtf();
                            boolean canManage = buf.readBoolean();
                            boolean isOwner = buf.readBoolean();
                            String networkKey = buf.readUtf();
                            double load = buf.readDouble();
                            double capacity = buf.readDouble();
                            int registeredServers = buf.readVarInt();
                            int onlineServers = buf.readVarInt();
                            int cashboxItems = buf.readVarInt();
                            int activeUsers = buf.readVarInt();
                            int pendingMessages = buf.readVarInt();
                            double trafficLoad = buf.readDouble();
                            int faultyServers = buf.readVarInt();
                            int terminalRpm = buf.readVarInt();
                            int count = Math.min(buf.readVarInt(), 64);
                            List<OfferLine> offers = new ArrayList<>(count);
                            for (int i = 0; i < count; i++) {
                                offers.add(new OfferLine(buf.readUtf(), buf.readUtf(), buf.readUtf(),
                                        buf.readVarInt(), buf.readUtf()));
                            }
                            return new TerminalScreenPayload(pos, hasProvider, providerName,
                                    canManage, isOwner, networkKey, load, capacity,
                                    registeredServers, onlineServers, cashboxItems,
                                    activeUsers, pendingMessages, trafficLoad, faultyServers, terminalRpm,
                                    List.copyOf(offers));
                        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TerminalActionPayload(BlockPos pos, String action, String offerId)
            implements CustomPacketPayload {
        public static final Type<TerminalActionPayload> TYPE = new Type<>(id("terminal_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TerminalActionPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, TerminalActionPayload p) -> {
                            buf.writeBlockPos(p.pos());
                            buf.writeUtf(p.action(), 32);
                            buf.writeUtf(p.offerId(), 64);
                        },
                        buf -> new TerminalActionPayload(buf.readBlockPos(), buf.readUtf(32), buf.readUtf(64)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TowerLine(String key, String label, boolean selected) {
    }

    /** Manager/owner renames their provider from the terminal screen. */
    public record ProviderRenamePayload(BlockPos pos, String name) implements CustomPacketPayload {
        public static final Type<ProviderRenamePayload> TYPE = new Type<>(id("provider_rename"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ProviderRenamePayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, ProviderRenamePayload p) -> {
                            buf.writeBlockPos(p.pos());
                            buf.writeUtf(p.name(), 64);
                        },
                        buf -> new ProviderRenamePayload(buf.readBlockPos(), buf.readUtf(64)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Connected transceivers the manager can pick as the provider's main tower. */
    public record TowerListPayload(BlockPos terminalPos, List<TowerLine> towers)
            implements CustomPacketPayload {
        public static final Type<TowerListPayload> TYPE = new Type<>(id("tower_list"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TowerListPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, TowerListPayload p) -> {
                            buf.writeBlockPos(p.terminalPos());
                            buf.writeVarInt(p.towers().size());
                            for (TowerLine line : p.towers()) {
                                buf.writeUtf(line.key(), 96);
                                buf.writeUtf(line.label(), 128);
                                buf.writeBoolean(line.selected());
                            }
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            int count = Math.min(buf.readVarInt(), 32);
                            List<TowerLine> towers = new ArrayList<>(count);
                            for (int i = 0; i < count; i++) {
                                towers.add(new TowerLine(buf.readUtf(96), buf.readUtf(128), buf.readBoolean()));
                            }
                            return new TowerListPayload(pos, List.copyOf(towers));
                        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record UiNoticePayload(String message, boolean error) implements CustomPacketPayload {
        public static final Type<UiNoticePayload> TYPE = new Type<>(id("ui_notice"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UiNoticePayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, UiNoticePayload p) -> {
                            buf.writeUtf(p.message(), 1024);
                            buf.writeBoolean(p.error());
                        },
                        buf -> new UiNoticePayload(buf.readUtf(1024), buf.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DeviceButtonLine(String id, String label, boolean enabled) {
    }

    /** Editable Wi-Fi settings shown in the router screen for owners and co-owners. */
    public record RouterForm(String ssid, String password, int radius) {
    }

    /**
     * Generic snapshot for the server, transceiver, router and PC screens.
     * The server builds all lines and buttons, the client only displays them.
     */
    public record DeviceScreenPayload(BlockPos pos, String title, List<String> lines,
                                      List<DeviceButtonLine> buttons,
                                      RouterForm routerForm, String kind) implements CustomPacketPayload {
        public DeviceScreenPayload(BlockPos pos, String title, List<String> lines,
                                   List<DeviceButtonLine> buttons) {
            this(pos, title, lines, buttons, null, "generic");
        }

        public DeviceScreenPayload(BlockPos pos, String title, List<String> lines,
                                   List<DeviceButtonLine> buttons, RouterForm routerForm) {
            this(pos, title, lines, buttons, routerForm, "generic");
        }

        public static final Type<DeviceScreenPayload> TYPE = new Type<>(id("device_screen"));

        public static final StreamCodec<RegistryFriendlyByteBuf, DeviceScreenPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, DeviceScreenPayload p) -> {
                            buf.writeBlockPos(p.pos());
                            buf.writeUtf(p.title());
                            buf.writeVarInt(p.lines().size());
                            for (String line : p.lines()) {
                                buf.writeUtf(line, 512);
                            }
                            buf.writeVarInt(p.buttons().size());
                            for (DeviceButtonLine button : p.buttons()) {
                                buf.writeUtf(button.id(), 64);
                                buf.writeUtf(button.label(), 256);
                                buf.writeBoolean(button.enabled());
                            }
                            buf.writeBoolean(p.routerForm() != null);
                            if (p.routerForm() != null) {
                                buf.writeUtf(p.routerForm().ssid(), 64);
                                buf.writeUtf(p.routerForm().password(), 64);
                                buf.writeVarInt(p.routerForm().radius());
                            }
                            buf.writeUtf(p.kind() == null ? "generic" : p.kind(), 24);
                        },
                        (RegistryFriendlyByteBuf buf) -> {
                            BlockPos pos = buf.readBlockPos();
                            String title = buf.readUtf();
                            int lineCount = Math.min(buf.readVarInt(), 32);
                            List<String> lines = new ArrayList<>(lineCount);
                            for (int i = 0; i < lineCount; i++) {
                                lines.add(buf.readUtf(512));
                            }
                            int buttonCount = Math.min(buf.readVarInt(), 16);
                            List<DeviceButtonLine> buttons = new ArrayList<>(buttonCount);
                            for (int i = 0; i < buttonCount; i++) {
                                buttons.add(new DeviceButtonLine(buf.readUtf(64),
                                        buf.readUtf(256), buf.readBoolean()));
                            }
                            RouterForm form = null;
                            if (buf.readBoolean()) {
                                form = new RouterForm(buf.readUtf(64), buf.readUtf(64), buf.readVarInt());
                            }
                            String kind = buf.readUtf(24);
                            return new DeviceScreenPayload(pos, title,
                                    List.copyOf(lines), List.copyOf(buttons), form, kind);
                        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DeviceActionPayload(BlockPos pos, String action) implements CustomPacketPayload {
        public static final Type<DeviceActionPayload> TYPE = new Type<>(id("device_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DeviceActionPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, DeviceActionPayload p) -> {
                            buf.writeBlockPos(p.pos());
                            buf.writeUtf(p.action(), 64);
                        },
                        buf -> new DeviceActionPayload(buf.readBlockPos(), buf.readUtf(64)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Saves the Wi-Fi name, password and radius from the router screen. */
    public record RouterSettingsSavePayload(BlockPos pos, String ssid, String password, int radius)
            implements CustomPacketPayload {
        public static final Type<RouterSettingsSavePayload> TYPE = new Type<>(id("router_settings_save"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RouterSettingsSavePayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, RouterSettingsSavePayload p) -> {
                            buf.writeBlockPos(p.pos());
                            buf.writeUtf(p.ssid(), 64);
                            buf.writeUtf(p.password(), 64);
                            buf.writeVarInt(p.radius());
                        },
                        buf -> new RouterSettingsSavePayload(buf.readBlockPos(),
                                buf.readUtf(64), buf.readUtf(64), buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WifiNetworkLine(String ssid, BlockPos routerPos, int signalPercent,
                                  boolean locked, boolean connected, String providerName) {
    }

    public record WifiScanPayload(List<WifiNetworkLine> networks) implements CustomPacketPayload {
        public static final Type<WifiScanPayload> TYPE = new Type<>(id("wifi_scan"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WifiScanPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, WifiScanPayload p) -> {
                            buf.writeVarInt(p.networks().size());
                            for (WifiNetworkLine line : p.networks()) {
                                buf.writeUtf(line.ssid(), 64);
                                buf.writeBlockPos(line.routerPos());
                                buf.writeVarInt(line.signalPercent());
                                buf.writeBoolean(line.locked());
                                buf.writeBoolean(line.connected());
                                buf.writeUtf(line.providerName(), 128);
                            }
                        },
                        (RegistryFriendlyByteBuf buf) -> {
                            int count = Math.min(buf.readVarInt(), 32);
                            List<WifiNetworkLine> networks = new ArrayList<>(count);
                            for (int i = 0; i < count; i++) {
                                networks.add(new WifiNetworkLine(buf.readUtf(64), buf.readBlockPos(),
                                        buf.readVarInt(), buf.readBoolean(), buf.readBoolean(),
                                        buf.readUtf(128)));
                            }
                            return new WifiScanPayload(List.copyOf(networks));
                        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WifiActionPayload(String action, BlockPos routerPos, String password)
            implements CustomPacketPayload {
        public static final Type<WifiActionPayload> TYPE = new Type<>(id("wifi_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WifiActionPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, WifiActionPayload p) -> {
                            buf.writeUtf(p.action(), 32);
                            buf.writeBlockPos(p.routerPos());
                            buf.writeUtf(p.password(), 64);
                        },
                        buf -> new WifiActionPayload(buf.readUtf(32), buf.readBlockPos(),
                                buf.readUtf(64)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TariffEditorSavePayload(BlockPos terminalPos, int inventorySlot, String name,
                                          String tariffType, int days, int count, String offerId)
            implements CustomPacketPayload {
        public static final Type<TariffEditorSavePayload> TYPE = new Type<>(id("tariff_editor_save"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TariffEditorSavePayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, TariffEditorSavePayload p) -> {
                            buf.writeBlockPos(p.terminalPos());
                            buf.writeVarInt(p.inventorySlot());
                            buf.writeUtf(p.name(), 64);
                            buf.writeUtf(p.tariffType(), 16);
                            buf.writeVarInt(p.days());
                            buf.writeVarInt(p.count());
                            buf.writeUtf(p.offerId() == null ? "" : p.offerId(), 48);
                        },
                        buf -> new TariffEditorSavePayload(buf.readBlockPos(), buf.readVarInt(),
                                buf.readUtf(64), buf.readUtf(16), buf.readVarInt(), buf.readVarInt(),
                                buf.readUtf(48)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Opens the client tariff editor prefilled for renaming/repricing an existing offer. */
    public record TariffEditorOpenPayload(BlockPos terminalPos, String providerName, String offerId,
                                          String name, int days, int priceCount, String priceLabel)
            implements CustomPacketPayload {
        public static final Type<TariffEditorOpenPayload> TYPE = new Type<>(id("tariff_editor_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TariffEditorOpenPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, TariffEditorOpenPayload p) -> {
                            buf.writeBlockPos(p.terminalPos());
                            buf.writeUtf(p.providerName(), 128);
                            buf.writeUtf(p.offerId(), 48);
                            buf.writeUtf(p.name(), 64);
                            buf.writeVarInt(p.days());
                            buf.writeVarInt(p.priceCount());
                            buf.writeUtf(p.priceLabel(), 128);
                        },
                        buf -> new TariffEditorOpenPayload(buf.readBlockPos(), buf.readUtf(128),
                                buf.readUtf(48), buf.readUtf(64), buf.readVarInt(), buf.readVarInt(),
                                buf.readUtf(128)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record StaffLine(String id, String name, boolean owner) {
    }

    public record ProviderStaffPayload(BlockPos terminalPos, String providerName,
                                       List<StaffLine> staff, List<StaffLine> candidates)
            implements CustomPacketPayload {
        public static final Type<ProviderStaffPayload> TYPE = new Type<>(id("provider_staff"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ProviderStaffPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, ProviderStaffPayload p) -> {
                            buf.writeBlockPos(p.terminalPos());
                            buf.writeUtf(p.providerName());
                            writeStaffList(buf, p.staff());
                            writeStaffList(buf, p.candidates());
                        },
                        (RegistryFriendlyByteBuf buf) -> new ProviderStaffPayload(
                                buf.readBlockPos(), buf.readUtf(),
                                readStaffList(buf), readStaffList(buf)));

        private static void writeStaffList(RegistryFriendlyByteBuf buf, List<StaffLine> list) {
            buf.writeVarInt(list.size());
            for (StaffLine line : list) {
                buf.writeUtf(line.id(), 40);
                buf.writeUtf(line.name(), 64);
                buf.writeBoolean(line.owner());
            }
        }

        private static List<StaffLine> readStaffList(RegistryFriendlyByteBuf buf) {
            int count = Math.min(buf.readVarInt(), 64);
            List<StaffLine> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(new StaffLine(buf.readUtf(40), buf.readUtf(64), buf.readBoolean()));
            }
            return List.copyOf(list);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ProviderStaffActionPayload(BlockPos terminalPos, String action, String targetId)
            implements CustomPacketPayload {
        public static final Type<ProviderStaffActionPayload> TYPE = new Type<>(id("provider_staff_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ProviderStaffActionPayload> CODEC =
                StreamCodec.of(
                        (RegistryFriendlyByteBuf buf, ProviderStaffActionPayload p) -> {
                            buf.writeBlockPos(p.terminalPos());
                            buf.writeUtf(p.action(), 32);
                            buf.writeUtf(p.targetId(), 48);
                        },
                        buf -> new ProviderStaffActionPayload(buf.readBlockPos(),
                                buf.readUtf(32), buf.readUtf(48)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
