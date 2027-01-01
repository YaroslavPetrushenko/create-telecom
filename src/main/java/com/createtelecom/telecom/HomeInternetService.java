package com.createtelecom.telecom;

import com.createtelecom.block.FiberPoleBlock;
import com.createtelecom.block.NetworkSwitchBlock;
import com.createtelecom.block.RouterBlock;
import com.createtelecom.registry.ModDataComponents;
import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.blockentity.RouterBlockEntity;
import com.createtelecom.entity.CableSpanEntity;
import com.createtelecom.network.BackhaulNetwork;
import com.createtelecom.network.NetworkSnapshot;
import com.createtelecom.network.ProviderNetwork;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.provider.TariffOffer;
import com.createtelecom.provider.TariffType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Home Internet: optical fibre reaches a router, the router offers Wi-Fi in a
 * radius and a home tariff is attached to it. A PC inside that Wi-Fi can run
 * downloads which add traffic load to the provider's servers.
 *
 * <p>Routers broadcast a visible network name, may have a password and allow
 * phones to select a network from a scan list and save that connection.</p>
 */
public final class HomeInternetService {
    public record WifiInfo(boolean connected, BlockPos routerPos, UUID providerId, String ssid) {
        public static final WifiInfo NONE = new WifiInfo(false, null, null, "");
    }

    /** One visible Wi-Fi network in the phone's scan result. */
    public record WifiEntry(BlockPos routerPos, String ssid, int signalPercent,
                            boolean locked, boolean connected, UUID providerId) {
    }

    public record TrafficProfile(String key, String displayName, int durationTicks, double load) {
    }

    public static final Map<String, TrafficProfile> PROFILES = new LinkedHashMap<>();

    static {
        PROFILES.put("small", new TrafficProfile("small", "Small", 200, 1.0D));
        PROFILES.put("medium", new TrafficProfile("medium", "Average", 600, 3.0D));
        PROFILES.put("heavy", new TrafficProfile("heavy", "Heavy", 1200, 6.0D));
    }

    private HomeInternetService() {
    }

    public static String routerKey(ServerLevel level, BlockPos pos) {
        return level.dimension().location() + "@" + pos.asLong();
    }

    /**
     * Forgets a router on every online player's phone. Called when the Wi-Fi
     * name/password changes or the router is removed, so the phone must
     * authenticate again instead of silently reconnecting.
     */
    public static void disconnectPhones(MinecraftServer server, String routerKey) {
        if (server == null || routerKey == null || routerKey.isBlank()) {
            return;
        }
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            java.util.List<net.minecraft.world.item.ItemStack> stacks =
                    new ArrayList<>(online.getInventory().items);
            stacks.add(online.getOffhandItem());
            boolean changed = false;
            for (net.minecraft.world.item.ItemStack stack : stacks) {
                if (!(stack.getItem() instanceof com.createtelecom.item.PhoneItem)) {
                    continue;
                }
                PhoneData data = PhoneInventory.phoneData(stack);
                if (routerKey.equals(data.wifiRouter())) {
                    stack.set(ModDataComponents.PHONE_DATA.get(), data.withWifiRouter(""));
                    changed = true;
                }
            }
            if (changed) {
                online.getInventory().setChanged();
            }
        }
    }

    public static GlobalPos parseRouterKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        int at = key.lastIndexOf('@');
        if (at <= 0) {
            return null;
        }
        try {
            ResourceLocation dimension = ResourceLocation.tryParse(key.substring(0, at));
            long packed = Long.parseLong(key.substring(at + 1));
            if (dimension == null) {
                return null;
            }
            return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(packed));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * Checks tariff, provider network and fibre reachability of a router.
     * Does not check the listener's distance.
     */
    private static boolean isRouterUsable(ServerLevel level, GlobalPos ref,
                                          RouterBlockEntity router, long now) {
        if (resolveRouterProvider(level, ref.pos(), router) == null) {
            return false;
        }
        ProviderData provider = ProviderSavedData.get(level).getProvider(router.getProviderId());
        if (provider == null || !ProviderNetwork.inspect(level, provider).isOnline()) {
            return false;
        }
        GlobalPos main = provider.getMainTransceiver();
        if (main == null || !main.dimension().equals(level.dimension())
                || !level.isLoaded(main.pos())) {
            return false;
        }
        return BackhaulNetwork.discover(level, provider).routerPositions().contains(ref.pos());
    }

    /**
     * Returns the linked provider and, for a router that is still unlinked,
     * tries to link it automatically when its owner can manage a provider
     * whose fibre reaches this router. Staff can still use the explicit
     * buttons in the router screen for any other linking case.
     */
    public static ProviderData resolveRouterProvider(ServerLevel level, BlockPos pos,
                                                     RouterBlockEntity router) {
        ProviderSavedData data = ProviderSavedData.get(level);
        if (router.getProviderId() != null) {
            return data.getProvider(router.getProviderId());
        }
        if (router.getOwner() == null) {
            return null;
        }
        for (ProviderData provider : data.getProviders()) {
            if (!provider.canManage(router.getOwner())) {
                continue;
            }
            // Also runs main-tower discovery for an existing wired setup.
            ProviderNetwork.inspect(level, provider);
            if (provider.getMainTransceiver() == null) {
                continue;
            }
            if (BackhaulNetwork.discover(level, provider).routerPositions().contains(pos)) {
                router.setProviderId(provider.getId());
                data.setDirty();
                return provider;
            }
        }
        return null;
    }

    /**
     * Owner-based automatic Wi-Fi lookup used by a home PC. Phones use their
     * explicitly selected connection via {@link #findConnectedWifi}.
     */
    public static WifiInfo findWifi(ServerLevel level, double x, double y, double z, UUID owner) {
        if (owner == null) {
            return WifiInfo.NONE;
        }
        ProviderSavedData data = ProviderSavedData.get(level);
        long now = level.getGameTime();
        for (GlobalPos ref : data.getRouters()) {
            if (!ref.dimension().equals(level.dimension()) || !level.isLoaded(ref.pos())) {
                continue;
            }
            BlockPos pos = ref.pos();
            if (!(level.getBlockEntity(pos) instanceof RouterBlockEntity router)) {
                continue;
            }
            if (router.getOwner() == null || !router.getOwner().equals(owner)) {
                continue;
            }
            resolveRouterProvider(level, pos, router);
            double radius = router.getWifiRadius();
            double dx = pos.getX() + 0.5D - x;
            double dy = pos.getY() + 0.5D - y;
            double dz = pos.getZ() + 0.5D - z;
            if (dx * dx + dy * dy + dz * dz > radius * radius) {
                continue;
            }
            if (!isRouterUsable(level, ref, router, now)) {
                continue;
            }
            return new WifiInfo(true, pos, router.getProviderId(), router.getNetworkName());
        }
        return WifiInfo.NONE;
    }

    /**
     * Wired Ethernet connection of a home computer: follow cable spans (through
     * switches and poles) to a usable router owned by the computer's owner.
     */
    public static WifiInfo findWired(ServerLevel level, BlockPos computerPos, UUID owner) {
        if (owner == null) {
            return WifiInfo.NONE;
        }
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(computerPos);
        visited.add(computerPos);
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (CableSpanEntity span : CableSpanEntity.attachedTo(level, current)) {
                BlockPos other = span.otherBlock(current);
                if (other == null || !level.isLoaded(other) || !visited.add(other)) {
                    continue;
                }
                BlockState state = level.getBlockState(other);
                if (state.getBlock() instanceof NetworkSwitchBlock
                        || state.getBlock() instanceof FiberPoleBlock) {
                    queue.add(other);
                } else if (state.getBlock() instanceof RouterBlock
                        && level.getBlockEntity(other) instanceof RouterBlockEntity router
                        && owner.equals(router.getOwner())) {
                    resolveRouterProvider(level, other, router);
                    if (isRouterUsable(level, GlobalPos.of(level.dimension(), other), router,
                            level.getGameTime())) {
                        return new WifiInfo(true, other, router.getProviderId(), router.getNetworkName());
                    }
                }
            }
        }
        return WifiInfo.NONE;
    }

    /** Cable first, then Wi-Fi: how a home computer reaches its router. */
    public static WifiInfo findComputerConnection(ServerLevel level, BlockPos computerPos, UUID owner) {
        WifiInfo wired = findWired(level, computerPos, owner);
        if (wired.connected()) {
            return wired;
        }
        return findWifi(level, computerPos.getX() + 0.5D, computerPos.getY() + 0.5D,
                computerPos.getZ() + 0.5D, owner);
    }

    /**
     * The Wi-Fi network a phone is explicitly connected to (chosen by the
     * player from the scan list and saved in phone data).
     */
    public static WifiInfo findConnectedWifi(ServerLevel level, Player player, PhoneData phoneData) {
        GlobalPos ref = parseRouterKey(phoneData.wifiRouter());
        if (ref == null || !ref.dimension().equals(level.dimension()) || !level.isLoaded(ref.pos())) {
            return WifiInfo.NONE;
        }
        if (!(level.getBlockEntity(ref.pos()) instanceof RouterBlockEntity router)) {
            return WifiInfo.NONE;
        }
        resolveRouterProvider(level, ref.pos(), router);
        double radius = router.getWifiRadius();
        if (player.distanceToSqr(ref.pos().getX() + 0.5D, ref.pos().getY() + 0.5D,
                ref.pos().getZ() + 0.5D) > radius * radius) {
            return WifiInfo.NONE;
        }
        if (!isRouterUsable(level, ref, router, level.getGameTime())) {
            return WifiInfo.NONE;
        }
        return new WifiInfo(true, ref.pos(), router.getProviderId(), router.getNetworkName());
    }

    /**
     * All active networks whose signal reaches the phone.
     */
    public static List<WifiEntry> scanAvailableWifi(ServerLevel level, Player player, PhoneData phoneData) {
        ProviderSavedData data = ProviderSavedData.get(level);
        long now = level.getGameTime();
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();
        Map<UUID, NetworkSnapshot> snapshots = new HashMap<>();
        Map<UUID, Set<BlockPos>> reachableRouters = new HashMap<>();
        List<WifiEntry> result = new ArrayList<>();
        String currentKey = phoneData.wifiRouter();

        for (GlobalPos ref : data.getRouters()) {
            if (!ref.dimension().equals(level.dimension()) || !level.isLoaded(ref.pos())) {
                continue;
            }
            BlockPos pos = ref.pos();
            if (!(level.getBlockEntity(pos) instanceof RouterBlockEntity router)) {
                continue;
            }
            ProviderData provider = resolveRouterProvider(level, pos, router);
            if (provider == null) {
                continue;
            }
            UUID providerId = provider.getId();
            NetworkSnapshot snapshot = snapshots.computeIfAbsent(providerId,
                    ignored -> ProviderNetwork.inspect(level, provider));
            if (!snapshot.isOnline()) {
                continue;
            }
            Set<BlockPos> routers = reachableRouters.computeIfAbsent(providerId,
                    ignored -> BackhaulNetwork.discover(level, provider).routerPositions());
            if (!routers.contains(pos)) {
                continue;
            }
            double radius = router.getWifiRadius();
            double dx = pos.getX() + 0.5D - px;
            double dy = pos.getY() + 0.5D - py;
            double dz = pos.getZ() + 0.5D - pz;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > radius * radius) {
                continue;
            }
            int signal = (int) Math.round(100.0D * (1.0D - Math.sqrt(distSq) / radius));
            signal = Math.max(0, Math.min(100, signal));
            boolean connected = currentKey.equals(routerKey(level, pos));
            result.add(new WifiEntry(pos, router.getNetworkName(), signal,
                    !router.getPassword().isEmpty(), connected, providerId));
        }
        result.sort(Comparator.comparingInt(WifiEntry::signalPercent).reversed()
                .thenComparing(entry -> !entry.connected()));
        return result;
    }

    public static BillingService.Result buyHome(ServerPlayer buyer, ProviderData provider,
                                                TariffOffer offer, RouterBlockEntity router) {
        return BillingService.Result.fail(
                "The router has no tariffs. It is connected via fiber optic by an employee of the provider.");
    }

    public static BillingService.Result startDownload(ServerLevel level, HomeComputerBlockEntity computer,
                                                       String profileKey) {
        TrafficProfile profile = PROFILES.get(profileKey);
        if (profile == null) {
            return BillingService.Result.fail("Load profile: small, medium or heavy.");
        }
        WifiInfo wifi = findComputerConnection(level, computer.getBlockPos(), computer.getOwner());
        if (!wifi.connected()) {
            return BillingService.Result.fail("No Wi-Fi: requires an active home router and fiber optics.");
        }
        computer.startDownload(profile.key(), profile.durationTicks(), profile.load(), wifi.providerId());
        return BillingService.Result.success("Loading \"" + profile.displayName() + "\"began: "
                + profile.durationTicks() / 20 + " s, load " + profile.load());
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        if (overworld.getGameTime() % 20L != 0L) {
            return;
        }
        ProviderSavedData data = ProviderSavedData.get(overworld);
        for (GlobalPos ref : data.getComputers()) {
            ServerLevel level = server.getLevel(ref.dimension());
            if (level == null || !level.isLoaded(ref.pos())) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(ref.pos());
            if (!(be instanceof HomeComputerBlockEntity computer) || !computer.isDownloading()) {
                continue;
            }
            WifiInfo wifi = findComputerConnection(level, ref.pos(), computer.getOwner());
            if (!wifi.connected() || !wifi.providerId().equals(computer.getTrafficProviderId())) {
                computer.stopDownload();
                continue;
            }
            computer.advanceDownload(20);
            if (!computer.isDownloading()) {
                ServerPlayer owner = server.getPlayerList().getPlayer(computer.getOwner());
                if (owner != null) {
                    owner.displayClientMessage(Component.translatable(
                            "message.createtelecom.download_finished").withStyle(ChatFormatting.GREEN), false);
                }
            }
        }
    }
}
