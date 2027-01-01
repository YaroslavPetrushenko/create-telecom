package com.createtelecom.telecom;

import com.createtelecom.blockentity.ProviderTerminalBlockEntity;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.network.BackhaulNetwork;
import com.createtelecom.network.NetworkSnapshot;
import com.createtelecom.network.ProviderNetwork;
import com.createtelecom.network.TelecomPayloads.MessageLine;
import com.createtelecom.network.TelecomPayloads.OfferLine;
import com.createtelecom.network.TelecomPayloads.PhoneActionPayload;
import com.createtelecom.network.TelecomPayloads.PhoneScreenPayload;
import com.createtelecom.network.TelecomPayloads.TerminalActionPayload;
import com.createtelecom.network.TelecomPayloads.TerminalScreenPayload;
import com.createtelecom.network.TelecomPayloads.TowerLine;
import com.createtelecom.network.TelecomPayloads.TowerListPayload;
import com.createtelecom.network.TelecomPayloads.TariffEditorOpenPayload;
import com.createtelecom.network.TelecomPayloads.UiNoticePayload;
import com.createtelecom.network.TelecomPayloads.WifiActionPayload;
import com.createtelecom.network.TelecomPayloads.WifiNetworkLine;
import com.createtelecom.network.TelecomPayloads.WifiScanPayload;
import com.createtelecom.network.TelecomPayloads.TariffEditorSavePayload;
import com.createtelecom.network.TelecomPayloads.ProviderStaffActionPayload;
import com.createtelecom.network.TelecomPayloads.ProviderStaffPayload;
import com.createtelecom.network.TelecomPayloads.ProviderRenamePayload;
import com.createtelecom.network.TelecomPayloads.StaffLine;
import com.createtelecom.blockentity.RouterBlockEntity;
import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.network.ServerMultiblock;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.provider.TariffOffer;
import com.createtelecom.provider.TariffType;
import com.createtelecom.registry.ModDataComponents;
import com.createtelecom.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Server-side UI service. Builds snapshots for screens and performs all
 * actions after re-validating every value.
 */
public final class TelecomUiService {
    private TelecomUiService() {
    }

    public static void openPhone(ServerPlayer player, ItemStack phoneStack) {
        if (!(phoneStack.getItem() instanceof com.createtelecom.item.PhoneItem)) {
            phoneStack = PhoneInventory.findPhone(player);
        }
        if (phoneStack.isEmpty()) {
            sendNotice(player, "The phone was not found in inventory.", true);
            return;
        }
        PacketDistributor.sendToPlayer(player, buildPhoneScreen(player, phoneStack));
    }

    public static PhoneScreenPayload buildPhoneScreen(ServerPlayer player, ItemStack phoneStack) {
        PhoneData phoneData = PhoneInventory.phoneData(phoneStack);
        SimData sim = PhoneInventory.simData(phoneStack);
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        boolean hasSim = sim != null;
        String number = hasSim ? sim.phoneNumber() : "";
        String providerName = "";
        String tariffName = "";
        boolean tariffActive = hasSim && sim.hasActiveTariff(now);
        long remainingTicks = hasSim ? sim.remainingTicks(now) : 0L;
        if (hasSim) {
            ProviderData provider = ProviderSavedData.get(level).getProvider(sim.providerId());
            providerName = provider == null ? "?" : provider.getName();
            if (tariffActive) {
                tariffName = sim.tariffName();
            }
        }

        SignalService.SignalInfo signal = SignalService.signalFor(level, player, phoneData);
        HomeInternetService.WifiInfo wifi = HomeInternetService.findConnectedWifi(level, player, phoneData);
        String wifiProviderName = "";
        if (wifi.connected()) {
            ProviderData wifiProvider = ProviderSavedData.get(level).getProvider(wifi.providerId());
            wifiProviderName = wifiProvider == null ? "?" : wifiProvider.getName();
        }
        String wifiSsid = wifi.connected() ? wifi.ssid() : "";

        List<MessageLine> messages = new ArrayList<>();
        if (hasSim) {
            for (MessageRecord message : ProviderSavedData.get(level).getMessages()) {
                boolean outgoing = message.getFromNumber().equals(number);
                if (!outgoing && !message.getToNumber().equals(number)) {
                    continue;
                }
                messages.add(new MessageLine(
                        outgoing ? message.getToNumber() : message.getFromNumber(),
                        message.getText(),
                        outgoing,
                        message.isDelivered()));
            }
            if (messages.size() > 16) {
                messages = new ArrayList<>(messages.subList(messages.size() - 16, messages.size()));
            }
        }

        return new PhoneScreenPayload(hasSim, number, providerName, tariffName,
                tariffActive, remainingTicks, phoneData.maxGeneration(),
                wifi.connected(), wifiProviderName, wifiSsid, signal.connected(),
                signal.effectiveGeneration(), signal.strength(), List.copyOf(messages));
    }

    public static void handlePhoneAction(ServerPlayer player, PhoneActionPayload payload) {
        ItemStack phoneStack = PhoneInventory.findPhone(player);
        if (phoneStack.isEmpty()) {
            sendNotice(player, "The phone was not found in inventory.", true);
            return;
        }
        if ("wifi_scan".equals(payload.action())) {
            if (!PhoneInventory.phoneData(phoneStack).hasSim()) {
                sendNotice(player, "Without a SIM, the phone does not work.", true);
                return;
            }
            sendWifiScan(player, phoneStack);
            return;
        }

        String notice = "";
        boolean error = false;
        switch (payload.action()) {
            case "send" -> {
                MessageService.SendResult result = MessageService.trySendFromPhone(
                        player, payload.recipient().trim(), payload.text());
                notice = result.message();
                error = !result.ok();
            }
            case "insert" -> {
                PhoneData data = PhoneInventory.phoneData(phoneStack);
                if (data.hasSim()) {
                    notice = "The phone already has a SIM.";
                    error = true;
                } else {
                    ItemStack simStack = takeSimFromInventory(player);
                    if (simStack.isEmpty()) {
                        notice = "There is no SIM card in inventory.";
                        error = true;
                    } else {
                        phoneStack.set(ModDataComponents.PHONE_DATA.get(), data.withSim(simStack));
                        notice = "SIM is installed in the phone.";
                    }
                }
            }
            case "eject" -> {
                PhoneData data = PhoneInventory.phoneData(phoneStack);
                if (!data.hasSim()) {
                    notice = "The phone does not have a SIM.";
                    error = true;
                } else {
                    ItemStack simStack = data.sim().copy();
                    phoneStack.set(ModDataComponents.PHONE_DATA.get(), data.withSim(ItemStack.EMPTY));
                    if (!player.addItem(simStack)) {
                        player.drop(simStack, false);
                    }
                    notice = "SIM removed.";
                }
            }
            case "upgrade" -> {
                PhoneData data = PhoneInventory.phoneData(phoneStack);
                int bestGeneration = data.maxGeneration();
                int bestModuleIndex = -1;
                for (int i = ModItems.PHONE_MODULES.size() - 1; i >= 0; i--) {
                    int generation = i + 2;
                    if (generation > data.maxGeneration()
                            && player.getInventory().contains(new ItemStack(ModItems.PHONE_MODULES.get(i).get()))) {
                        bestGeneration = generation;
                        bestModuleIndex = i;
                        break;
                    }
                }
                if (bestModuleIndex < 0) {
                    notice = "There is no suitable generation module in the inventory.";
                    error = true;
                } else {
                    Item module = ModItems.PHONE_MODULES.get(bestModuleIndex).get();
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        ItemStack slot = player.getInventory().getItem(i);
                        if (slot.is(module)) {
                            slot.shrink(1);
                            break;
                        }
                    }
                    phoneStack.set(ModDataComponents.PHONE_DATA.get(),
                            data.withMaxGeneration(bestGeneration));
                    notice = "Phone upgraded to " + bestGeneration + "G.";
                }
            }
            case "refresh" -> {
            }
            default -> {
                notice = "Unknown phone activity.";
                error = true;
            }
        }

        if (player.getInventory() != null) {
            player.getInventory().setChanged();
        }
        PacketDistributor.sendToPlayer(player, buildPhoneScreen(player, phoneStack));
        if (!notice.isEmpty()) {
            sendNotice(player, notice, error);
        }
    }

    private static void sendWifiScan(ServerPlayer player, ItemStack phoneStack) {
        PhoneData phoneData = PhoneInventory.phoneData(phoneStack);
        List<WifiNetworkLine> lines = new ArrayList<>();
        ProviderSavedData savedData = ProviderSavedData.get(player.serverLevel());
        for (HomeInternetService.WifiEntry entry
                : HomeInternetService.scanAvailableWifi(player.serverLevel(), player, phoneData)) {
            ProviderData provider = savedData.getProvider(entry.providerId());
            lines.add(new WifiNetworkLine(entry.ssid(), entry.routerPos(), entry.signalPercent(),
                    entry.locked(), entry.connected(), provider == null ? "?" : provider.getName()));
        }
        PacketDistributor.sendToPlayer(player, new WifiScanPayload(List.copyOf(lines)));
    }

    public static void handleWifiAction(ServerPlayer player, WifiActionPayload payload) {
        ItemStack phoneStack = PhoneInventory.findPhone(player);
        if (phoneStack.isEmpty()) {
            sendNotice(player, "The phone was not found in inventory.", true);
            return;
        }
        PhoneData phoneData = PhoneInventory.phoneData(phoneStack);
        if (!phoneData.hasSim()) {
            sendNotice(player, "Without a SIM, the phone does not work.", true);
            return;
        }
        String notice = "";
        boolean error = false;
        switch (payload.action()) {
            case "connect" -> {
                ProviderSavedData savedData = ProviderSavedData.get(player.serverLevel());
                HomeInternetService.WifiEntry found = HomeInternetService.scanAvailableWifi(
                                player.serverLevel(), player, phoneData).stream()
                        .filter(entry -> entry.routerPos().equals(payload.routerPos()))
                        .findFirst().orElse(null);
                if (found == null) {
                    notice = "The network is unavailable: it is far away, there is no tariff, or the provider’s network does not work.";
                    error = true;
                } else if (!(player.level().getBlockEntity(payload.routerPos())
                        instanceof RouterBlockEntity router)) {
                    notice = "Router not found.";
                    error = true;
                } else if (!router.getPassword().isEmpty()
                        && !router.getPassword().equals(payload.password())) {
                    notice = "Incorrect Wi-Fi password.";
                    error = true;
                } else {
                    phoneStack.set(ModDataComponents.PHONE_DATA.get(), phoneData.withWifiRouter(
                            HomeInternetService.routerKey(player.serverLevel(), payload.routerPos())));
                    phoneData = PhoneInventory.phoneData(phoneStack);
                    notice = "Connected to the network \"" + found.ssid() + "».";
                }
            }
            case "disconnect" -> {
                phoneStack.set(ModDataComponents.PHONE_DATA.get(), phoneData.withWifiRouter(""));
                phoneData = PhoneInventory.phoneData(phoneStack);
                notice = "Wi-Fi is disabled.";
            }
            case "refresh" -> {
            }
            default -> {
                notice = "Unknown Wi-Fi activity.";
                error = true;
            }
        }
        if (player.getInventory() != null) {
            player.getInventory().setChanged();
        }
        sendWifiScan(player, phoneStack);
        if (!notice.isEmpty()) {
            sendNotice(player, notice, error);
        }
    }

    private static ItemStack takeSimFromInventory(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == ModItems.SIM_CARD.get() && stack.has(ModDataComponents.SIM_DATA.get())) {
                ItemStack result = stack.copyWithCount(1);
                stack.shrink(1);
                return result;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() == ModItems.SIM_CARD.get() && offhand.has(ModDataComponents.SIM_DATA.get())) {
            ItemStack result = offhand.copyWithCount(1);
            offhand.shrink(1);
            return result;
        }
        return ItemStack.EMPTY;
    }

    public static void openTerminal(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof ProviderTerminalBlockEntity terminal)) {
            sendNotice(player, "Terminal not found.", true);
            return;
        }
        if (!hasAttachedProviderServer(player.serverLevel(), pos)) {
            sendNotice(player, "The terminal does not work: move it close to the provider's server.", true);
            return;
        }
        if (!isTerminalSpinning(terminal)) {
            sendNotice(player, "Terminal does not work: Apply Create rotation to the lower terminal shaft.", true);
            return;
        }
        PacketDistributor.sendToPlayer(player, buildTerminalScreen(player, pos, terminal));
    }

    public static boolean isTerminalSpinning(ProviderTerminalBlockEntity terminal) {
        return Math.abs(terminal.getSpeed()) > 1.0e-4F && !terminal.isOverStressed();
    }

    public static boolean hasAttachedProviderServer(ServerLevel level, BlockPos terminalPos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(terminalPos.relative(direction)) instanceof ProviderServerBlockEntity) {
                return true;
            }
        }
        return false;
    }

    public static TerminalScreenPayload buildTerminalScreen(ServerPlayer player, BlockPos pos,
                                                             ProviderTerminalBlockEntity terminal) {
        ProviderData provider = ProviderSavedData.get(player.serverLevel()).getProvider(terminal.getProviderId());
        if (provider == null) {
            return new TerminalScreenPayload(pos, false, "", false, false,
                    "", 0.0D, 0.0D, 0, 0, 0, 0, 0, 0.0D, 0, 0, List.of());
        }
        NetworkSnapshot snapshot = ProviderNetwork.inspect(player.serverLevel(), provider);
        List<OfferLine> offers = new ArrayList<>();
        for (TariffOffer offer : provider.getOffers()) {
            if (offer.getType() != TariffType.MOBILE) {
                continue;
            }
            offers.add(new OfferLine(offer.getId().toString(), offer.getName(),
                    offer.getType().name(), offer.getDurationDays(),
                    offer.getPrice().getCount() + " × " + offer.getPrice().getHoverName().getString()));
        }
        int cashboxItems = 0;
        for (ItemStack stack : provider.getCashbox()) {
            cashboxItems += stack.getCount();
        }
        long now = player.serverLevel().getGameTime();
        int activeUsers = 0;
        for (ServerPlayer online : player.server.getPlayerList().getPlayers()) {
            ItemStack phone = PhoneInventory.findPhone(online);
            if (phone.isEmpty()) {
                continue;
            }
            SimData onlineSim = PhoneInventory.simData(phone);
            if (onlineSim != null && provider.getId().equals(onlineSim.providerId())
                    && onlineSim.hasActiveTariff(now)) {
                activeUsers++;
            }
        }
        int pendingMessages = 0;
        for (MessageRecord message : ProviderSavedData.get(player.serverLevel()).getMessages()) {
            if (!message.isDelivered() && provider.getId().equals(message.getProviderId())) {
                pendingMessages++;
            }
        }
        double trafficLoad = 0.0D;
        for (var ref : ProviderSavedData.get(player.serverLevel()).getComputers()) {
            ServerLevel refLevel = player.server.getLevel(ref.dimension());
            if (refLevel != null && refLevel.isLoaded(ref.pos())
                    && refLevel.getBlockEntity(ref.pos()) instanceof HomeComputerBlockEntity computer
                    && computer.isDownloading()
                    && provider.getId().equals(computer.getTrafficProviderId())) {
                trafficLoad += computer.getTrafficLoad();
            }
        }
        int faultyServers = 0;
        for (var ref : provider.getServers()) {
            ServerLevel refLevel = player.server.getLevel(ref.dimension());
            if (refLevel != null && refLevel.isLoaded(ref.pos())
                    && refLevel.getBlockEntity(ref.pos()) instanceof ProviderServerBlockEntity server
                    && server.isFaulted()) {
                faultyServers++;
            }
        }
        int terminalRpm = Math.round(Math.abs(terminal.getSpeed()));
        var positionsByDimension = new java.util.HashMap<
                net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>,
                java.util.Set<BlockPos>>();
        for (GlobalPos ref : provider.getServers()) {
            positionsByDimension.computeIfAbsent(ref.dimension(),
                    ignored -> new java.util.HashSet<>()).add(ref.pos());
        }
        int registeredServerGroups = 0;
        for (var positionsByDim : positionsByDimension.entrySet()) {
            ServerLevel refLevel = player.server.getLevel(positionsByDim.getKey());
            if (refLevel != null) {
                registeredServerGroups += ServerMultiblock.groupAll(refLevel, positionsByDim.getValue()).size();
            }
        }
        return new TerminalScreenPayload(pos, true, provider.getName(),
                provider.canManage(player.getUUID()), provider.isOwner(player.getUUID()),
                snapshot.code().translationKey(), snapshot.load(), snapshot.capacity(),
                registeredServerGroups, snapshot.servers().size(), cashboxItems,
                activeUsers, pendingMessages, trafficLoad, faultyServers, terminalRpm,
                List.copyOf(offers));
    }

    public static void handleTerminalAction(ServerPlayer player, TerminalActionPayload payload) {
        ServerLevel level = player.serverLevel();
        if (player.distanceToSqr(payload.pos().getX() + 0.5D, payload.pos().getY() + 0.5D,
                payload.pos().getZ() + 0.5D) > 144.0D) {
            sendNotice(player, "The terminal is too far.", true);
            return;
        }
        if (!(level.getBlockEntity(payload.pos()) instanceof ProviderTerminalBlockEntity terminal)) {
            sendNotice(player, "Terminal not found.", true);
            return;
        }
        if (!hasAttachedProviderServer(level, payload.pos())) {
            sendNotice(player, "The terminal does not work: there is no provider server nearby.", true);
            return;
        }
        if (!isTerminalSpinning(terminal)) {
            sendNotice(player, "The terminal does not work: Apply Create rotation to its lower shaft.", true);
            return;
        }
        ProviderData provider = ProviderSavedData.get(level).getProvider(terminal.getProviderId());
        if (provider == null) {
            sendNotice(player, "The terminal is not tied to a provider.", true);
            return;
        }
        if ("staff".equals(payload.action())) {
            if (!provider.isOwner(player.getUUID())) {
                sendNotice(player, "Only the owner of the provider can appoint employees.", true);
                return;
            }
            sendStaffScreen(player, payload.pos(), provider);
            return;
        }
        if ("towers".equals(payload.action())) {
            if (!provider.canManage(player.getUUID())) {
                sendNotice(player, "Only the owner or manager can choose the main tower.", true);
                return;
            }
            sendTowerList(player, payload.pos(), provider);
            return;
        }
        if ("edit_tariff".equals(payload.action())) {
            if (!provider.canManage(player.getUUID())) {
                sendNotice(player, "Only the owner or manager can edit tariffs.", true);
                return;
            }
            TariffOffer offer = provider.findOffer(parseUuid(payload.offerId()));
            if (offer == null) {
                sendNotice(player, "Tariff not found.", true);
                return;
            }
            ItemStack price = offer.getPrice();
            PacketDistributor.sendToPlayer(player, new TariffEditorOpenPayload(
                    payload.pos(), provider.getName(), offer.getId().toString(), offer.getName(),
                    offer.getDurationDays(), price.getCount(),
                    price.getCount() + " × " + price.getHoverName().getString()));
            return;
        }

        String notice = "";
        boolean error = false;
        switch (payload.action()) {
            case "refresh" -> {
            }
            case "cash" -> {
                if (!provider.isOwner(player.getUUID())) {
                    notice = "Only the owner can pick up the cash register.";
                    error = true;
                } else {
                    int count = BillingService.withdrawCash(player, provider);
                    notice = count == 0 ? "The cash register is empty." : "Items taken from the cash register: " + count;
                }
            }
            case "buy" -> {
                UUID offerId = parseUuid(payload.offerId());
                TariffOffer offer = provider.findOffer(offerId);
                if (offer == null) {
                    notice = "Tariff not found.";
                    error = true;
                } else if (offer.getType() == TariffType.HOME) {
                    notice = "There are no more home tariffs: the router is connected via fiber optic by an employee of the provider.";
                    error = true;
                } else {
                    BillingService.Result result = BillingService.buyMobile(player, provider, offer);
                    notice = result.message();
                    error = !result.ok();
                }
            }
            case "delete_tariff" -> {
                if (!provider.canManage(player.getUUID())) {
                    notice = "Only the owner or manager can delete tariffs.";
                    error = true;
                } else {
                    UUID offerId = parseUuid(payload.offerId());
                    TariffOffer offer = provider.findOffer(offerId);
                    if (offer == null) {
                        notice = "Tariff not found.";
                        error = true;
                    } else {
                        provider.getOffers().remove(offer);
                        ProviderSavedData.get(level).setDirty();
                        notice = "Tariff \"" + offer.getName() + "» deleted.";
                    }
                }
            }
            case "set_tower" -> {
                if (!provider.canManage(player.getUUID())) {
                    notice = "Only the owner or manager can choose the main tower.";
                    error = true;
                } else {
                    GlobalPos ref = HomeInternetService.parseRouterKey(payload.offerId());
                    if (ref == null || !ref.dimension().equals(level.dimension())) {
                        notice = "Invalid tower reference.";
                        error = true;
                    } else if (!level.isLoaded(ref.pos())
                            || !(level.getBlockEntity(ref.pos()) instanceof SignalTransceiverBlockEntity)) {
                        notice = "Transceiver not found.";
                        error = true;
                    } else if (!isSelectableTower(level, provider, ref.pos())) {
                        notice = "This transceiver is not connected to the provider network.";
                        error = true;
                    } else {
                        ProviderNetwork.setMainTower(level, provider,
                                GlobalPos.of(level.dimension(), ref.pos()));
                        ProviderNetwork.inspect(level, provider);
                        notice = "Main tower selected: " + ref.pos().getX() + ", "
                                + ref.pos().getY() + ", " + ref.pos().getZ() + ".";
                    }
                }
            }
            case "add_mobile", "add_home" -> {
                if ("add_home".equals(payload.action())) {
                    notice = "Home tariffs have been removed: the router is connected via cable.";
                    error = true;
                } else if (!provider.canManage(player.getUUID())) {
                    notice = "Only the owner or manager can create tariffs.";
                    error = true;
                } else {
                    ItemStack price = player.getMainHandItem();
                    if (price.isEmpty()) {
                        notice = "Take the price item in your main hand and press again.";
                        error = true;
                    } else {
                        String name = "Mobile tariff " + (provider.getOffers().size() + 1);
                        provider.addOffer(name, TariffType.MOBILE, price.copy(), 30);
                        ProviderSavedData.get(level).setDirty();
                        notice = "Tariff created \"" + name + "»: " + price.getCount()
                                + " × " + price.getHoverName().getString() + " in 30 days.";
                    }
                }
            }
            default -> {
                notice = "Unknown terminal action.";
                error = true;
            }
        }

        if (player.getInventory() != null) {
            player.getInventory().setChanged();
        }
        PacketDistributor.sendToPlayer(player, buildTerminalScreen(player, payload.pos(), terminal));
        if (!notice.isEmpty()) {
            sendNotice(player, notice, error);
        }
    }

    private static void sendStaffScreen(ServerPlayer player, BlockPos terminalPos, ProviderData provider) {
        List<StaffLine> staff = new ArrayList<>();
        staff.add(new StaffLine(provider.getOwner().toString(),
                playerName(player, provider.getOwner(), provider.getOwnerName()), true));
        for (UUID manager : provider.getManagers()) {
            staff.add(new StaffLine(manager.toString(), playerName(player, manager, null), false));
        }
        List<StaffLine> candidates = new ArrayList<>();
        for (ServerPlayer online : player.server.getPlayerList().getPlayers()) {
            if (provider.getOwner().equals(online.getUUID())
                    || provider.getManagers().contains(online.getUUID())) {
                continue;
            }
            candidates.add(new StaffLine(online.getUUID().toString(),
                    online.getName().getString(), false));
        }
        candidates.sort(java.util.Comparator.comparing(StaffLine::name));
        PacketDistributor.sendToPlayer(player,
                new ProviderStaffPayload(terminalPos, provider.getName(),
                        List.copyOf(staff), List.copyOf(candidates)));
    }

    private static String playerName(ServerPlayer context, UUID uuid, String fallback) {
        ServerPlayer online = context.server.getPlayerList().getPlayer(uuid);
        if (online != null) {
            return online.getName().getString();
        }
        return fallback == null || fallback.isBlank() ? uuid.toString() : fallback;
    }

    public static void handleStaffAction(ServerPlayer player, ProviderStaffActionPayload payload) {
        ServerLevel level = player.serverLevel();
        if (player.distanceToSqr(payload.terminalPos().getX() + 0.5D,
                payload.terminalPos().getY() + 0.5D,
                payload.terminalPos().getZ() + 0.5D) > 144.0D) {
            sendNotice(player, "The terminal is too far.", true);
            return;
        }
        if (!(level.getBlockEntity(payload.terminalPos()) instanceof ProviderTerminalBlockEntity terminal)) {
            sendNotice(player, "Terminal not found.", true);
            return;
        }
        if (!hasAttachedProviderServer(level, payload.terminalPos())
                || !isTerminalSpinning(terminal)) {
            sendNotice(player, "The terminal does not work: you need a server nearby and the shaft rotation.", true);
            return;
        }
        ProviderData provider = ProviderSavedData.get(level).getProvider(terminal.getProviderId());
        if (provider == null) {
            sendNotice(player, "The terminal is not tied to a provider.", true);
            return;
        }
        if (!provider.isOwner(player.getUUID())) {
            sendNotice(player, "Only the owner of the provider can appoint employees.", true);
            return;
        }
        UUID target = parseUuid(payload.targetId());
        if (target == null) {
            sendNotice(player, "Incorrect player.", true);
            return;
        }

        String notice = "";
        boolean error = false;
        switch (payload.action()) {
            case "add" -> {
                ServerPlayer targetPlayer = player.server.getPlayerList().getPlayer(target);
                if (targetPlayer == null) {
                    notice = "The player is offline.";
                    error = true;
                } else if (provider.addManager(target)) {
                    ProviderSavedData.get(level).setDirty();
                    notice = targetPlayer.getName().getString() + " appointed as an employee of the provider.";
                } else {
                    notice = "This player is already an employee.";
                    error = true;
                }
            }
            case "remove" -> {
                if (provider.removeManager(target)) {
                    ProviderSavedData.get(level).setDirty();
                    notice = "The employee has been removed.";
                } else {
                    notice = "The player is not an employee.";
                    error = true;
                }
            }
            case "refresh" -> {
            }
            default -> {
                notice = "Unknown employee action.";
                error = true;
            }
        }
        sendStaffScreen(player, payload.terminalPos(), provider);
        if (!notice.isEmpty()) {
            sendNotice(player, notice, error);
        }
    }

    public static void handleTariffEditorSave(ServerPlayer player, TariffEditorSavePayload payload) {
        ServerLevel level = player.serverLevel();
        if (player.distanceToSqr(payload.terminalPos().getX() + 0.5D,
                payload.terminalPos().getY() + 0.5D,
                payload.terminalPos().getZ() + 0.5D) > 144.0D) {
            sendNotice(player, "The terminal is too far.", true);
            return;
        }
        if (!(level.getBlockEntity(payload.terminalPos()) instanceof ProviderTerminalBlockEntity terminal)) {
            sendNotice(player, "Terminal not found.", true);
            return;
        }
        if (!hasAttachedProviderServer(level, payload.terminalPos())) {
            sendNotice(player, "The terminal does not work: there is no provider server nearby.", true);
            return;
        }
        if (!isTerminalSpinning(terminal)) {
            sendNotice(player, "The terminal does not work: Apply Create rotation to its lower shaft.", true);
            return;
        }
        ProviderData provider = ProviderSavedData.get(level).getProvider(terminal.getProviderId());
        if (provider == null) {
            sendNotice(player, "The terminal is not tied to a provider.", true);
            return;
        }
        if (!provider.canManage(player.getUUID())) {
            sendNotice(player, "Only the owner or manager can create tariffs.", true);
            return;
        }

        String name = payload.name() == null ? "" : payload.name().trim();
        if (name.isEmpty() || name.length() > 40) {
            sendNotice(player, "Tariff name: from 1 to 40 characters.", true);
            return;
        }
        if (payload.days() < 1 || payload.days() > 3650) {
            sendNotice(player, "Tariff period: from 1 to 3650 days.", true);
            return;
        }
        String offerId = payload.offerId() == null ? "" : payload.offerId().trim();
        boolean editing = !offerId.isEmpty();
        TariffOffer existing = null;
        if (editing) {
            existing = provider.findOffer(parseUuid(offerId));
            if (existing == null) {
                sendNotice(player, "Tariff not found.", true);
                return;
            }
            if (existing.getType() != TariffType.MOBILE) {
                sendNotice(player, "Only mobile tariffs can be edited.", true);
                return;
            }
        }
        ItemStack price;
        int count = payload.count();
        if (editing && payload.inventorySlot() < 0) {
            price = existing.getPrice();
            if (price.isEmpty()) {
                sendNotice(player, "The tariff has no price item; choose a new price item.", true);
                return;
            }
        } else {
            if (payload.inventorySlot() < 0
                    || payload.inventorySlot() >= player.getInventory().items.size()) {
                sendNotice(player, "Incorrect item-price slot.", true);
                return;
            }
            ItemStack source = player.getInventory().items.get(payload.inventorySlot());
            if (source.isEmpty()) {
                sendNotice(player, "There is no item in the selected slot.", true);
                return;
            }
            if (payload.count() < 1 || payload.count() > source.getMaxStackSize()) {
                sendNotice(player, "The quantity must be from 1 to " + source.getMaxStackSize() + ".", true);
                return;
            }
            price = source.copyWithCount(payload.count());
        }
        TariffType type;
        try {
            type = TariffType.valueOf(payload.tariffType());
        } catch (IllegalArgumentException e) {
            sendNotice(player, "Unknown fare type.", true);
            return;
        }
        if (type != TariffType.MOBILE) {
            sendNotice(player, "There are no home tariffs: the router is connected via cable by an employee of the provider.", true);
            return;
        }

        if (editing) {
            existing.setName(name);
            existing.setDurationDays(payload.days());
            existing.setPrice(price);
        } else {
            provider.addOffer(name, type, price, payload.days());
        }
        ProviderSavedData.get(level).setDirty();
        PacketDistributor.sendToPlayer(player, buildTerminalScreen(player, payload.terminalPos(), terminal));
        sendNotice(player, editing
                ? "Tariff \"" + name + "» updated: " + price.getCount() + " × "
                + price.getHoverName().getString() + " / " + payload.days() + " days"
                : "Tariff \"" + name + "» created: " + price.getCount()
                + " × " + price.getHoverName().getString() + " / " + payload.days() + " days", false);
    }

    private static void sendTowerList(ServerPlayer player, BlockPos terminalPos, ProviderData provider) {
        ServerLevel level = player.serverLevel();
        GlobalPos main = provider.getMainTransceiver();
        java.util.Set<BlockPos> candidates = new java.util.LinkedHashSet<>(
                BackhaulNetwork.discover(level, provider).towerPositions());
        candidates.addAll(ProviderNetwork.wiredTowerCandidates(level, provider));
        List<BlockPos> towers = new ArrayList<>(candidates);
        towers.sort(Comparator
                .comparingInt((BlockPos p) -> main != null && main.dimension().equals(level.dimension())
                        && main.pos().equals(p) ? 0 : 1)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getZ));
        List<TowerLine> lines = new ArrayList<>();
        for (int i = 0; i < towers.size() && i < 16; i++) {
            BlockPos pos = towers.get(i);
            boolean selected = main != null && main.dimension().equals(level.dimension())
                    && main.pos().equals(pos);
            lines.add(new TowerLine(HomeInternetService.routerKey(level, pos),
                    pos.getX() + ", " + pos.getY() + ", " + pos.getZ()
                            + (selected ? "   [main tower]" : ""), selected));
        }
        PacketDistributor.sendToPlayer(player, new TowerListPayload(terminalPos, List.copyOf(lines)));
    }

    /** Backhaul towers plus any transceiver wired to this provider's servers. */
    private static boolean isSelectableTower(ServerLevel level, ProviderData provider, BlockPos pos) {
        return BackhaulNetwork.discover(level, provider).towerPositions().contains(pos)
                || ProviderNetwork.wiredTowerCandidates(level, provider).contains(pos);
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Renames the provider from the terminal. Owner and managers may do it. */
    public static void handleProviderRename(ServerPlayer player, ProviderRenamePayload payload) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = payload.pos();
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) {
            sendNotice(player, "The terminal is too far.", true);
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof ProviderTerminalBlockEntity terminal)) {
            sendNotice(player, "Terminal not found.", true);
            return;
        }
        if (!hasAttachedProviderServer(level, pos)) {
            sendNotice(player, "The terminal does not work: there is no provider server nearby.", true);
            return;
        }
        if (!isTerminalSpinning(terminal)) {
            sendNotice(player, "The terminal does not work: Apply Create rotation to its lower shaft.", true);
            return;
        }
        ProviderData provider = ProviderSavedData.get(level).getProvider(terminal.getProviderId());
        if (provider == null) {
            sendNotice(player, "The terminal is not tied to a provider.", true);
            return;
        }
        if (!provider.canManage(player.getUUID())) {
            sendNotice(player, "Only the owner or a manager can rename this provider.", true);
            return;
        }
        String cleaned = payload.name() == null ? "" : payload.name().replaceAll("[\\p{Cntrl}]", " ").trim();
        if (cleaned.isEmpty() || cleaned.length() > 32) {
            sendNotice(player, "Provider name must be 1 to 32 characters.", true);
            return;
        }
        provider.setName(cleaned);
        ProviderSavedData.get(level).setDirty();
        PacketDistributor.sendToPlayer(player, buildTerminalScreen(player, pos, terminal));
        sendNotice(player, "Provider renamed: " + provider.getName(), false);
    }

    private static void sendNotice(ServerPlayer player, String message, boolean error) {
        PacketDistributor.sendToPlayer(player, new UiNoticePayload(message, error));
    }
}
