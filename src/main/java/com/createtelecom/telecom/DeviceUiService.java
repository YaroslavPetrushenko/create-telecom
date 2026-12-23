package com.createtelecom.telecom;

import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.blockentity.RouterBlockEntity;
import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.network.TelecomPayloads.DeviceActionPayload;
import com.createtelecom.network.TelecomPayloads.DeviceButtonLine;
import com.createtelecom.network.TelecomPayloads.DeviceScreenPayload;
import com.createtelecom.network.TelecomPayloads.UiNoticePayload;
import com.createtelecom.network.BackhaulNetwork;
import com.createtelecom.network.ServerMultiblock;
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
 * Small screens for the four equipment blocks. The server builds the lines
 * and buttons; the client only displays them and sends an action id back.
 */
public final class DeviceUiService {
    private DeviceUiService() {
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        DeviceScreenPayload payload = build(player, pos);
        if (payload == null) {
            sendNotice(player, "У блока нет интерфейса устройства.", true);
            return;
        }
        PacketDistributor.sendToPlayer(player, payload);
    }

    private static DeviceScreenPayload build(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ProviderServerBlockEntity server) {
            return buildServer(level, pos, server);
        }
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

    private static DeviceScreenPayload buildServer(ServerLevel level, BlockPos pos,
                                                    ProviderServerBlockEntity server) {
        java.util.Set<BlockPos> group = ServerMultiblock.groupPositions(level, pos);
        int blockCount = Math.max(1, group.size());
        boolean faulted = server.isFaulted();
        boolean overstressed = server.isOverStressed();
        float maxRpm = Math.abs(server.getSpeed());
        int maxLevel = server.getUpgradeLevel();
        int maxOverload = server.getOverloadTicks();
        for (BlockPos memberPos : group) {
            if (level.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member) {
                faulted |= member.isFaulted();
                overstressed |= member.isOverStressed();
                maxRpm = Math.max(maxRpm, Math.abs(member.getSpeed()));
                maxLevel = Math.max(maxLevel, member.getUpgradeLevel());
                maxOverload = Math.max(maxOverload, member.getOverloadTicks());
            }
        }
        String state = faulted
                ? "АВАРИЯ — нужен ручной перезапуск"
                : maxOverload > 0
                        ? "перегруз " + maxOverload + " / "
                                + TelecomBalance.OVERLOAD_GRACE_TICKS + " тик."
                        : "работает";
        List<String> lines = new ArrayList<>();
        lines.add("Мультиблок: " + blockCount + " блок(ов) — один сервер");
        lines.add("Уровень: " + maxLevel);
        lines.add("Скорость: " + Math.round(maxRpm) + " RPM"
                + (overstressed ? " (вал перегружен)" : ""));
        lines.add("Состояние: " + state);
        lines.add("Улучшение: ПКМ улучшением сервера (на весь мультиблок).");
        List<DeviceButtonLine> buttons = new ArrayList<>();
        buttons.add(new DeviceButtonLine("restart", "Перезапустить", faulted));
        buttons.add(new DeviceButtonLine("refresh", "Обновить", true));
        return new DeviceScreenPayload(pos, "Сервер провайдера", List.copyOf(lines), List.copyOf(buttons));
    }

    private static DeviceScreenPayload buildTower(ServerLevel level, BlockPos pos,
                                                   SignalTransceiverBlockEntity tower) {
        double range = SignalService.rangeOf(level, pos, tower);
        double height = SignalService.heightFactor(level, pos);
        List<String> lines = new ArrayList<>();
        lines.add("Уровень: " + tower.getUpgradeLevel());
        lines.add("Поколение сети: " + tower.getGeneration() + "G");
        lines.add("Антенна: уровень " + tower.getAntennaLevel());
        lines.add("Усилитель: уровень " + tower.getAmplifierLevel());
        lines.add("Скорость: " + Math.round(Math.abs(tower.getSpeed())) + " RPM"
                + (tower.isOverStressed() ? " (перегружена)" : ""));
        lines.add("Главная вышка: " + (tower.isMainTower() ? "да" : "нет"));
        lines.add("Дальность: " + String.format(Locale.ROOT, "%.1f", range)
                + " бл. | высота ×" + String.format(Locale.ROOT, "%.2f", height));
        lines.add("Улучшения: ПКМ антенной, усилителем, модулем поколения.");
        List<DeviceButtonLine> buttons = List.of(new DeviceButtonLine("refresh", "Обновить", true));
        return new DeviceScreenPayload(pos, "Излучатель-приёмник", List.copyOf(lines), buttons);
    }

    private static DeviceScreenPayload buildRouter(ServerLevel level, BlockPos pos,
                                                    RouterBlockEntity router, ServerPlayer viewer) {
        List<String> lines = new ArrayList<>();
        lines.add("Владелец: " + playerName(level.getServer(), router.getOwner()));
        lines.add("Сеть: " + router.getNetworkName()
                + " | " + (router.getPassword().isEmpty() ? "без пароля" : "защищена паролем"));
        boolean manager = router.canManage(viewer.getUUID());
        if (manager) {
            lines.add("Пароль: " + (router.getPassword().isEmpty() ? "не задан" : router.getPassword()));
        }
        if (!router.getManagers().isEmpty()) {
            StringBuilder managers = new StringBuilder("Со-владельцы: ");
            for (UUID managerId : router.getManagers()) {
                managers.append(playerName(level.getServer(), managerId)).append(" ");
            }
            lines.add(managers.toString().trim());
        }
        ProviderData provider = router.getProviderId() == null
                ? null : ProviderSavedData.get(level).getProvider(router.getProviderId());
        lines.add("Провайдер: " + (provider == null ? "не выбран" : provider.getName()));
        boolean connectedByCable = provider != null
                && BackhaulNetwork.discover(level, provider).routerPositions().contains(pos);
        if (provider != null) {
            lines.add("Оптоволокно: " + (connectedByCable ? "подключено" : "НЕТ соединения с сетью провайдера"));
        }
        lines.add("Дальность Wi-Fi: " + router.getWifiRadius() + " бл.");
        lines.add(manager
                ? "Настройка: /createtelecom router name|password|addmanager|removemanager"
                : "Управление доступно владельцу и со-владельцам.");
        lines.add("Подключение телефона: телефон → Wi-Fi сети → пароль.");
        lines.add("Подключает роутер по кабелю сотрудник из терминала провайдера.");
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
                        "Подключить к " + candidate.getName() + (cableReady ? "" : " (нужен кабель)"),
                        cableReady));
                if (++added >= 2) {
                    break;
                }
            }
        }
        buttons.add(new DeviceButtonLine("refresh", "Обновить", true));
        return new DeviceScreenPayload(pos, "Домашний роутер", List.copyOf(lines), buttons);
    }

    private static DeviceScreenPayload buildComputer(ServerLevel level, BlockPos pos,
                                                      HomeComputerBlockEntity computer) {
        List<String> lines = new ArrayList<>();
        lines.add("Владелец: " + playerName(level.getServer(), computer.getOwner()));
        HomeInternetService.WifiInfo wifi = HomeInternetService.findWifi(level,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, computer.getOwner());
        if (wifi.connected()) {
            ProviderData provider = ProviderSavedData.get(level).getProvider(wifi.providerId());
            lines.add("Wi-Fi: подключён, " + (provider == null ? "?" : provider.getName()));
        } else {
            lines.add("Wi-Fi: нет активного домашнего роутера.");
        }
        if (computer.isDownloading()) {
            int total = Math.max(1, computer.getTotalTicks());
            int percent = Math.round(100.0F * (total - computer.getRemainingTicks()) / total);
            lines.add("Загрузка: " + computer.getProfile() + " | " + percent + "%"
                    + " | нагрузка " + String.format(Locale.ROOT, "%.1f", computer.getTrafficLoad()));
        } else {
            lines.add("Загрузка: не идёт.");
        }
        lines.add("Трафик ПК нагружает серверы провайдера.");
        List<DeviceButtonLine> buttons = new ArrayList<>();
        buttons.add(new DeviceButtonLine("download_small", "Скачать: мелкая", true));
        buttons.add(new DeviceButtonLine("download_medium", "Скачать: средняя", true));
        buttons.add(new DeviceButtonLine("download_heavy", "Скачать: тяжёлая", true));
        buttons.add(new DeviceButtonLine("stop_download", "Остановить", computer.isDownloading()));
        buttons.add(new DeviceButtonLine("refresh", "Обновить", true));
        return new DeviceScreenPayload(pos, "Домашний компьютер", List.copyOf(lines), List.copyOf(buttons));
    }

    private static String playerName(MinecraftServer server, UUID uuid) {
        if (uuid == null) {
            return "не назначен";
        }
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        return online == null ? uuid.toString() : online.getName().getString();
    }

    public static void handleAction(ServerPlayer player, DeviceActionPayload payload) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = payload.pos();
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) {
            sendNotice(player, "Устройство слишком далеко.", true);
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) {
            sendNotice(player, "Устройство не найдено.", true);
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
                notice = "Подключать роутер может только сотрудник, назначенный в терминале провайдера.";
                error = true;
            } else if (router.getProviderId() != null) {
                notice = "Роутер уже подключён к провайдеру.";
                error = true;
            } else if (!BackhaulNetwork.discover(level, provider).routerPositions().contains(pos)) {
                notice = "Нет оптоволоконного подключения от сети провайдера до этого роутера.";
                error = true;
            } else {
                router.setProviderId(providerId);
                notice = "Роутер подключён к сети «" + provider.getName() + "» по оптоволокну.";
            }
        } else if (be instanceof ProviderServerBlockEntity server && "restart".equals(action)) {
            boolean anyFaulted = server.isFaulted();
            for (BlockPos memberPos : ServerMultiblock.groupPositions(level, pos)) {
                if (level.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member
                        && member.isFaulted()) {
                    anyFaulted = true;
                    break;
                }
            }
            if (anyFaulted) {
                for (BlockPos memberPos : ServerMultiblock.groupPositions(level, pos)) {
                    if (level.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member) {
                        member.setFaulted(false);
                        member.setOverloadTicks(0);
                    }
                }
                notice = "Сервер перезапущен вручную.";
            } else {
                notice = "Сервер не в аварии.";
                error = true;
            }
        } else if (be instanceof HomeComputerBlockEntity computer
                && action.startsWith("download_")) {
            if (computer.getOwner() != null && !computer.getOwner().equals(player.getUUID())) {
                notice = "Это чужой компьютер.";
                error = true;
            } else {
                String profile = action.substring("download_".length());
                BillingService.Result result = HomeInternetService.startDownload(level, computer, profile);
                notice = result.message();
                error = !result.ok();
            }
        } else if (be instanceof HomeComputerBlockEntity computer && "stop_download".equals(action)) {
            if (computer.getOwner() != null && !computer.getOwner().equals(player.getUUID())) {
                notice = "Это чужой компьютер.";
                error = true;
            } else if (!computer.isDownloading()) {
                notice = "Загрузка уже не идёт.";
                error = true;
            } else {
                computer.stopDownload();
                notice = "Загрузка остановлена.";
            }
        } else {
            notice = "Неизвестное действие устройства.";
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
}
