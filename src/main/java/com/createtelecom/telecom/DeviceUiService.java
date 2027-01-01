package com.createtelecom.telecom;

import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.blockentity.RouterBlockEntity;
import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.network.TelecomPayloads.DeviceActionPayload;
import com.createtelecom.network.TelecomPayloads.DeviceButtonLine;
import com.createtelecom.network.TelecomPayloads.DeviceScreenPayload;
import com.createtelecom.network.TelecomPayloads.RouterForm;
import com.createtelecom.network.TelecomPayloads.RouterSettingsSavePayload;
import com.createtelecom.network.TelecomPayloads.UiNoticePayload;
import com.createtelecom.network.BackhaulNetwork;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Small screens for the transceiver, router and home computer. The server builds the lines
 * and buttons; the client only displays them and sends an action id back.
 */
public final class DeviceUiService {
    private DeviceUiService() {
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        DeviceScreenPayload payload = build(player, pos);
        if (payload == null) {
            sendNotice(player, "The block does not have a device interface.", true);
            return;
        }
        PacketDistributor.sendToPlayer(player, payload);
    }

    private static DeviceScreenPayload build(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof SignalTransceiverBlockEntity tower) {
            return buildTower(level, pos, tower);
        }
        if (be instanceof RouterBlockEntity router) {
            return buildRouter(level, pos, router, player);
        }
        if (be instanceof HomeComputerBlockEntity computer) {
            return buildComputer(level, pos, computer);
        }
        return null;
    }

    private static DeviceScreenPayload buildTower(ServerLevel level, BlockPos pos,
                                                   SignalTransceiverBlockEntity tower) {
        double range = SignalService.rangeOf(level, pos, tower);
        double height = SignalService.heightFactor(level, pos);
        List<String> lines = new ArrayList<>();
        lines.add("Level: " + tower.getUpgradeLevel());
        lines.add("Network generation: " + tower.getGeneration() + "G");
        lines.add("Antenna: level " + tower.getAntennaLevel());
        lines.add("Amplifier: level " + tower.getAmplifierLevel());
        lines.add("Speed: " + Math.round(Math.abs(tower.getSpeed())) + " RPM"
                + (tower.isOverStressed() ? " (overloaded)" : ""));
        lines.add("Main tower: " + (tower.isMainTower() ? "Yes" : "No"));
        lines.add("Range: " + String.format(Locale.ROOT, "%.1f", range)
                + " bl. | height ×" + String.format(Locale.ROOT, "%.2f", height));
        lines.add("Improvements: RMB antenna, amplifier, generation module.");
        List<DeviceButtonLine> buttons = List.of(new DeviceButtonLine("refresh", "Update", true));
        return new DeviceScreenPayload(pos, "Signal Transceiver", List.copyOf(lines), buttons,
                null, "tower");
    }

    private static DeviceScreenPayload buildRouter(ServerLevel level, BlockPos pos,
                                                    RouterBlockEntity router, ServerPlayer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add("Owner: " + playerName(level.getServer(), router.getOwner()));
        lines.add("Net: " + router.getNetworkName()
                + " | " + (router.getPassword().isEmpty() ? "without password" : "password protected"));
        boolean manager = router.canManage(viewer.getUUID());
        if (manager) {
            lines.add("Password: " + (router.getPassword().isEmpty() ? "not specified" : router.getPassword()));
        }
        if (!router.getManagers().isEmpty()) {
            StringBuilder managers = new StringBuilder("Co-owners: ");
            for (UUID managerId : router.getManagers()) {
                managers.append(playerName(level.getServer(), managerId)).append(" ");
            }
            lines.add(managers.toString().trim());
        }
        ProviderData provider = HomeInternetService.resolveRouterProvider(level, pos, router);
        lines.add("Provider: " + (provider == null ? "not selected" : provider.getName()));
        boolean connectedByCable = provider != null
                && BackhaulNetwork.discover(level, provider).routerPositions().contains(pos);
        if (provider != null) {
            lines.add("Optical fiber: " + (connectedByCable ? "connected" : "NO connection to the provider's network"));
        }
        lines.add("Wi-Fi range: " + router.getWifiRadius() + " bl.");
        lines.add(manager
                ? "Wi-Fi settings: edit the name, password and radius below."
                : "Wi-Fi settings are available to the owner and co-owners.");
        lines.add("Connecting a phone: phone → Wi-Fi network → password.");
        lines.add("An employee connects the router via cable from the provider's terminal.");
        List<DeviceButtonLine> buttons = new ArrayList<>();
        if (router.getProviderId() == null) {
            int added = 0;
            for (ProviderData candidate : ProviderSavedData.get(level).getProvidersManagedBy(viewer.getUUID())) {
                if (candidate.getMainTransceiver() == null) {
                    continue;
                }
                boolean cableReady = BackhaulNetwork.discover(level, candidate)
                        .routerPositions().contains(pos);
                buttons.add(new DeviceButtonLine("link_router:" + candidate.getId(),
                        "Connect to " + candidate.getName() + (cableReady ? "" : " (need cable)"),
                        cableReady));
                if (++added >= 2) {
                    break;
                }
            }
        }
        if (router.getOwner() != null && router.getOwner().equals(viewer.getUUID())) {
            int listed = 0;
            for (UUID managerId : router.getManagers()) {
                if (listed++ >= 2) {
                    break;
                }
                buttons.add(new DeviceButtonLine("unmanager:" + managerId,
                        "Remove co-owner: " + playerName(level.getServer(), managerId), true));
            }
            int candidates = 0;
            for (ServerPlayer online : level.getServer().getPlayerList().getPlayers()) {
                if (online.getUUID().equals(router.getOwner())
                        || router.getManagers().contains(online.getUUID())) {
                    continue;
                }
                buttons.add(new DeviceButtonLine("manager:" + online.getUUID(),
                        "Make co-owner: " + online.getName().getString(), true));
                if (++candidates >= 2) {
                    break;
                }
            }
        }
        buttons.add(new DeviceButtonLine("refresh", "Update", true));
        RouterForm form = manager
                ? new RouterForm(router.getNetworkName(), router.getPassword(), router.getWifiRadius())
                : null;
        return new DeviceScreenPayload(pos, "Home Router", List.copyOf(lines),
                List.copyOf(buttons), form, "router");
    }

    private static DeviceScreenPayload buildComputer(ServerLevel level, BlockPos pos,
                                                      HomeComputerBlockEntity computer) {
        List<String> lines = new ArrayList<>();
        lines.add("Owner: " + playerName(level.getServer(), computer.getOwner()));
        HomeInternetService.WifiInfo wired = HomeInternetService.findWired(level, pos, computer.getOwner());
        HomeInternetService.WifiInfo wifi = wired.connected() ? wired
                : HomeInternetService.findWifi(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                        pos.getZ() + 0.5D, computer.getOwner());
        if (wired.connected()) {
            ProviderData provider = ProviderSavedData.get(level).getProvider(wired.providerId());
            lines.add("Ethernet: connected by cable, "
                    + (provider == null ? "?" : provider.getName()) + " (" + wired.ssid() + ")");
        } else if (wifi.connected()) {
            ProviderData provider = ProviderSavedData.get(level).getProvider(wifi.providerId());
            lines.add("Wi-Fi: connected, " + (provider == null ? "?" : provider.getName()));
        } else {
            lines.add("Network: no cable to your router and no Wi-Fi signal.");
            lines.add("Connect a cable to your router or move into Wi-Fi range.");
        }
        if (computer.isDownloading()) {
            int total = Math.max(1, computer.getTotalTicks());
            int percent = Math.round(100.0F * (total - computer.getRemainingTicks()) / total);
            lines.add("Loading: " + computer.getProfile() + " | " + percent + "%"
                    + " | load " + String.format(Locale.ROOT, "%.1f", computer.getTrafficLoad()));
        } else {
            lines.add("Loading: not working.");
        }
        lines.add("PC traffic loads the provider's servers.");
        List<DeviceButtonLine> buttons = new ArrayList<>();
        buttons.add(new DeviceButtonLine("download_small", "Download: small", true));
        buttons.add(new DeviceButtonLine("download_medium", "Download: medium", true));
        buttons.add(new DeviceButtonLine("download_heavy", "Download: heavy", true));
        buttons.add(new DeviceButtonLine("stop_download", "Stop", computer.isDownloading()));
        buttons.add(new DeviceButtonLine("refresh", "Update", true));
        return new DeviceScreenPayload(pos, "Home Computer", List.copyOf(lines), List.copyOf(buttons),
                null, "computer");
    }

    private static String playerName(MinecraftServer server, UUID uuid) {
        if (uuid == null) {
            return "not assigned";
        }
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        return online == null ? uuid.toString() : online.getName().getString();
    }

    public static void handleAction(ServerPlayer player, DeviceActionPayload payload) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = payload.pos();
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) {
            sendNotice(player, "The device is too far away.", true);
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) {
            sendNotice(player, "Device not found.", true);
            return;
        }
        String notice = "";
        boolean error = false;
        String action = payload.action();

        if ("refresh".equals(action)) {
            // nothing to do, the snapshot below refreshes the screen
        } else if (be instanceof RouterBlockEntity router && action.startsWith("link_router:")) {
            UUID providerId;
            try {
                providerId = UUID.fromString(action.substring("link_router:".length()));
            } catch (IllegalArgumentException e) {
                providerId = null;
            }
            ProviderData provider = providerId == null ? null
                    : ProviderSavedData.get(level).getProvider(providerId);
            if (provider == null || !provider.canManage(player.getUUID())) {
                notice = "Only the employee assigned to the provider’s terminal can connect the router.";
                error = true;
            } else if (router.getProviderId() != null) {
                notice = "The router is already connected to the provider.";
                error = true;
            } else if (!BackhaulNetwork.discover(level, provider).routerPositions().contains(pos)) {
                notice = "There is no fiber optic connection from the provider's network to this router.";
                error = true;
            } else {
                router.setProviderId(providerId);
                notice = "The router is connected to the network \"" + provider.getName() + "» via fiber optic.";
            }
        } else if (be instanceof RouterBlockEntity router
                && (action.startsWith("manager:") || action.startsWith("unmanager:"))) {
            boolean add = action.startsWith("manager:");
            UUID target;
            try {
                target = UUID.fromString(action.substring(action.indexOf(':') + 1));
            } catch (IllegalArgumentException e) {
                target = null;
            }
            if (!player.getUUID().equals(router.getOwner())) {
                notice = "Only the router owner can add or remove co-owners.";
                error = true;
            } else if (target == null) {
                notice = "Invalid player reference.";
                error = true;
            } else if (add) {
                if (target.equals(router.getOwner())) {
                    notice = "The router owner is already the owner.";
                    error = true;
                } else if (router.addManager(target)) {
                    notice = "Co-owner added: " + playerName(level.getServer(), target);
                } else {
                    notice = "This player is already a co-owner.";
                    error = true;
                }
            } else if (router.removeManager(target)) {
                notice = "Co-owner removed: " + playerName(level.getServer(), target);
            } else {
                notice = "This player is not a co-owner.";
                error = true;
            }
        } else if (be instanceof HomeComputerBlockEntity computer
                && action.startsWith("download_")) {
            if (computer.getOwner() != null && !computer.getOwner().equals(player.getUUID())) {
                notice = "This is someone else's computer.";
                error = true;
            } else {
                String profile = action.substring("download_".length());
                BillingService.Result result = HomeInternetService.startDownload(level, computer, profile);
                notice = result.message();
                error = !result.ok();
            }
        } else if (be instanceof HomeComputerBlockEntity computer && "stop_download".equals(action)) {
            if (computer.getOwner() != null && !computer.getOwner().equals(player.getUUID())) {
                notice = "This is someone else's computer.";
                error = true;
            } else if (!computer.isDownloading()) {
                notice = "The download is no longer happening.";
                error = true;
            } else {
                computer.stopDownload();
                notice = "The download has stopped.";
            }
        } else {
            notice = "Unknown device action.";
            error = true;
        }

        DeviceScreenPayload refreshed = build(player, pos);
        if (refreshed != null) {
            PacketDistributor.sendToPlayer(player, refreshed);
        }
        if (!notice.isEmpty()) {
            sendNotice(player, notice, error);
        }
    }

    private static void sendNotice(ServerPlayer player, String message, boolean error) {
        PacketDistributor.sendToPlayer(player, new UiNoticePayload(message, error));
    }

    /** Saves the Wi-Fi form from the router screen (owner and co-owners only). */
    public static void handleRouterSettings(ServerPlayer player, RouterSettingsSavePayload payload) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = payload.pos();
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) {
            sendNotice(player, "The router is too far away.", true);
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof RouterBlockEntity router)) {
            sendNotice(player, "Router not found.", true);
            return;
        }
        String notice;
        boolean error = false;
        if (!router.canManage(player.getUUID())) {
            notice = "Only the owner and co-owners can change the Wi-Fi settings.";
            error = true;
        } else if (payload.ssid().trim().isEmpty()) {
            notice = "The Wi-Fi network name cannot be empty.";
            error = true;
        } else {
            String oldName = router.getNetworkName();
            String oldPassword = router.getPassword();
            router.setNetworkName(payload.ssid().trim());
            router.setPassword(payload.password().trim());
            router.setWifiRadius(Math.max(1, Math.min(256, payload.radius())));
            if (!oldName.equals(router.getNetworkName()) || !oldPassword.equals(router.getPassword())) {
                HomeInternetService.disconnectPhones(player.server, HomeInternetService.routerKey(level, pos));
            }
            notice = "Wi-Fi saved: \"" + router.getNetworkName() + "\", radius "
                    + router.getWifiRadius() + " blocks, "
                    + (router.getPassword().isEmpty() ? "open network." : "password protected.");
        }
        DeviceScreenPayload refreshed = build(player, pos);
        if (refreshed != null) {
            PacketDistributor.sendToPlayer(player, refreshed);
        }
        sendNotice(player, notice, error);
    }

}
