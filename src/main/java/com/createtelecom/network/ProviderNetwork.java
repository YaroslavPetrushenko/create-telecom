package com.createtelecom.network;

import com.createtelecom.block.FiberPoleBlock;
import com.createtelecom.block.NetworkSwitchBlock;
import com.createtelecom.block.SignalTransceiverBlock;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.blockentity.ProviderTerminalBlockEntity;
import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.entity.CableSpanEntity;
import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.telecom.MessageRecord;
import com.createtelecom.telecom.NetworkGenerations;
import com.createtelecom.telecom.PhoneData;
import com.createtelecom.telecom.PhoneInventory;
import com.createtelecom.telecom.SignalService;
import com.createtelecom.telecom.SimData;
import com.createtelecom.telecom.TelecomBalance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Inspects the wired backbone of a provider and calculates its live capacity
 * and active-user load.
 *
 * <p>The data network is: main transceiver - data cables/switches - servers.
 * Servers must have been connected at least once to be registered in the
 * provider; after that, an unplugged/stopped server takes the whole provider
 * down, as required by the design document.</p>
 */
public final class ProviderNetwork {
    private ProviderNetwork() {
    }

    public static NetworkSnapshot inspect(ServerLevel anyLevel, ProviderData provider) {
        GlobalPos mainRef = provider.getMainTransceiver();
        boolean autoDiscover = mainRef == null;
        MinecraftServer server = anyLevel.getServer();
        ServerLevel level = mainRef == null ? null : server.getLevel(mainRef.dimension());
        SignalTransceiverBlockEntity mainTower = null;
        if (level != null && level.isLoaded(mainRef.pos())
                && level.getBlockEntity(mainRef.pos()) instanceof SignalTransceiverBlockEntity tower) {
            mainTower = tower;
        }
        if (mainTower == null) {
            if (!autoDiscover) {
                // A previously chosen main tower is unloaded or missing. Never
                // silently replace it with another transceiver; wait for its
                // chunk to load or for the owner to pick a new tower.
                return NetworkSnapshot.down(NetworkSnapshot.Code.MAIN_TOWER_UNAVAILABLE);
            }
            // No tower was ever assigned: discover the wired tower
            // automatically, so a normally built terminal + server +
            // transceiver starts working without any chat commands.
            mainRef = discoverMainTower(server, provider);
            if (mainRef == null) {
                return NetworkSnapshot.down(NetworkSnapshot.Code.NO_MAIN_TOWER);
            }
            level = server.getLevel(mainRef.dimension());
            if (level == null || !level.isLoaded(mainRef.pos())
                    || !(level.getBlockEntity(mainRef.pos()) instanceof SignalTransceiverBlockEntity tower)) {
                return NetworkSnapshot.down(NetworkSnapshot.Code.NO_MAIN_TOWER);
            }
            mainTower = tower;
        }
        ProviderSavedData mainData = ProviderSavedData.get(level);
        if (!mainTower.isMainTower()) {
            mainTower.setMainTower(true);
        }

        Set<BlockPos> reachableServers = findReachableServers(level, mainRef.pos());
        LinkedHashSet<GlobalPos> registered = new LinkedHashSet<>(provider.getServers());

        // Drop records of servers which were actually removed from the world.
        Iterator<GlobalPos> iterator = registered.iterator();
        while (iterator.hasNext()) {
            GlobalPos ref = iterator.next();
            if (!ref.dimension().equals(mainRef.dimension())) {
                continue;
            }
            if (level.isLoaded(ref.pos())
                    && !(level.getBlockEntity(ref.pos()) instanceof ProviderServerBlockEntity)) {
                iterator.remove();
            }
        }

        ProviderSavedData savedData = mainData;
        boolean changed = !registered.equals(provider.getServers());
        for (BlockPos pos : reachableServers) {
            GlobalPos ref = GlobalPos.of(mainRef.dimension(), pos);
            if (registered.add(ref)) {
                changed = true;
            }
        }
        if (changed) {
            provider.getServers().clear();
            provider.getServers().addAll(registered);
            savedData.setDirty();
        }

        if (registered.isEmpty()) {
            return NetworkSnapshot.down(NetworkSnapshot.Code.NO_SERVERS);
        }

        // Validate the whole registered backbone. A multiblock is valid only
        // when all its member blocks are loaded and reachable from the main tower.
        for (GlobalPos ref : registered) {
            if (!ref.dimension().equals(mainRef.dimension())) {
                return new NetworkSnapshot(NetworkSnapshot.Code.SERVER_DISCONNECTED,
                        List.of());
            }
            if (!level.isLoaded(ref.pos())) {
                return new NetworkSnapshot(NetworkSnapshot.Code.SERVER_UNLOADED,
                        List.of());
            }
            if (!(level.getBlockEntity(ref.pos()) instanceof ProviderServerBlockEntity serverEntity)) {
                return new NetworkSnapshot(NetworkSnapshot.Code.SERVER_DISCONNECTED,
                        List.of());
            }
            if (!reachableServers.contains(ref.pos())) {
                return new NetworkSnapshot(NetworkSnapshot.Code.SERVER_DISCONNECTED,
                        List.of());
            }
        }

        List<GlobalPos> onlineServers = new ArrayList<>();
        double totalCapacity = 0.0D;
        for (Set<BlockPos> group : ServerMultiblock.groupAll(level, reachableServers)) {
            boolean anyFaulted = false;
            boolean anyOverstressed = false;
            float maxRpm = 0.0F;
            int maxLevel = 1;
            for (BlockPos memberPos : group) {
                if (!(level.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member)) {
                    continue;
                }
                anyFaulted |= member.isFaulted();
                anyOverstressed |= member.isOverStressed();
                maxRpm = Math.max(maxRpm, Math.abs(member.getSpeed()));
                maxLevel = Math.max(maxLevel, member.getUpgradeLevel());
            }
            if (anyFaulted) {
                return new NetworkSnapshot(NetworkSnapshot.Code.SERVER_FAULTED,
                        List.copyOf(onlineServers));
            }
            // One spinning shaft anywhere in a multiblock powers the whole server.
            if (maxRpm < 1.0e-4F || anyOverstressed) {
                return new NetworkSnapshot(NetworkSnapshot.Code.SERVER_OFFLINE,
                        List.copyOf(onlineServers));
            }
            totalCapacity += groupCapacity(group.size(), maxLevel, maxRpm, mainTower.getGeneration());
            onlineServers.add(GlobalPos.of(mainRef.dimension(),
                    ServerMultiblock.representative(group)));
        }

        if (Math.abs(mainTower.getSpeed()) < 1.0e-4F || mainTower.isOverStressed()) {
            return new NetworkSnapshot(NetworkSnapshot.Code.MAIN_TOWER_STOPPED,
                    List.copyOf(onlineServers));
        }

        double load = activeLoad(level, server, provider);
        if (load > totalCapacity) {
            return new NetworkSnapshot(NetworkSnapshot.Code.OVERLOADED,
                    List.copyOf(onlineServers), load, totalCapacity);
        }
        return new NetworkSnapshot(NetworkSnapshot.Code.ONLINE,
                List.copyOf(onlineServers), load, totalCapacity);
    }

    /**
     * Finds a loaded transceiver whose data-cable network reaches a server
     * touched by one of this provider's terminals. Used only when no main
     * tower has been assigned yet.
     */
    private static GlobalPos discoverMainTower(MinecraftServer server, ProviderData provider) {
        ProviderSavedData savedData = ProviderSavedData.get(server.overworld());
        for (GlobalPos ref : savedData.getTransceivers()) {
            ServerLevel refLevel = server.getLevel(ref.dimension());
            if (refLevel == null || !refLevel.isLoaded(ref.pos())) {
                continue;
            }
            if (isWiredTowerForProvider(refLevel, provider, ref.pos())) {
                provider.setMainTransceiver(ref.pos(), ref.dimension());
                savedData.setDirty();
                return ref;
            }
        }
        return null;
    }

    /**
     * All loaded transceivers in {@code level} whose data-cable network reaches
     * a provider server (or a server next to one of this provider's terminals).
     * These are valid main-tower choices even when the old main tower is gone.
     */
    public static Set<BlockPos> wiredTowerCandidates(ServerLevel level, ProviderData provider) {
        LinkedHashSet<BlockPos> result = new LinkedHashSet<>();
        for (GlobalPos ref : ProviderSavedData.get(level).getTransceivers()) {
            if (ref.dimension().equals(level.dimension()) && level.isLoaded(ref.pos())
                    && isWiredTowerForProvider(level, provider, ref.pos())) {
                result.add(ref.pos());
            }
        }
        return result;
    }

    private static boolean isWiredTowerForProvider(ServerLevel level, ProviderData provider,
                                                   BlockPos towerPos) {
        if (!level.isLoaded(towerPos)
                || !(level.getBlockEntity(towerPos) instanceof SignalTransceiverBlockEntity)) {
            return false;
        }
        Set<BlockPos> servers = findReachableServers(level, towerPos);
        if (servers.isEmpty()) {
            return false;
        }
        for (BlockPos serverPos : servers) {
            if (!level.isLoaded(serverPos)) {
                continue;
            }
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                if (level.getBlockEntity(serverPos.relative(direction))
                        instanceof ProviderTerminalBlockEntity terminal
                        && provider.getId().equals(terminal.getProviderId())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Selects the main transceiver and keeps the "Main tower" flag in sync on
     * every loaded transceiver. Used by commands, the terminal GUI and automatic
     * discovery.
     */
    public static void setMainTower(ServerLevel anyLevel, ProviderData provider, GlobalPos ref) {
        GlobalPos old = provider.getMainTransceiver();
        provider.setMainTransceiver(ref.pos(), ref.dimension());
        ProviderSavedData data = ProviderSavedData.get(anyLevel);
        data.setDirty();
        if (old != null && !old.equals(ref)) {
            setTowerFlag(anyLevel.getServer(), old, false);
        }
        setTowerFlag(anyLevel.getServer(), ref, true);
    }

    private static void setTowerFlag(MinecraftServer server, GlobalPos ref, boolean main) {
        ServerLevel level = server.getLevel(ref.dimension());
        if (level == null || !level.isLoaded(ref.pos())) {
            return;
        }
        if (level.getBlockEntity(ref.pos()) instanceof SignalTransceiverBlockEntity tower
                && tower.isMainTower() != main) {
            tower.setMainTower(main);
        }
    }

    /**
     * Capacity of one server. Hard rotation (RPM) and network generation scale
     * its rated capacity; the server's numeric level is unbounded.
     */
    public static double capacityOf(ProviderServerBlockEntity server, int generation) {
        float rpm = Math.abs(server.getSpeed());
        double rpmFactor = Math.min(1.0D, rpm / TelecomBalance.TOWER_FULL_RPM);
        double rated = TelecomBalance.SERVER_BASE_CAPACITY
                + TelecomBalance.SERVER_CAPACITY_PER_LEVEL * Math.max(0, server.getUpgradeLevel() - 1);
        NetworkGenerations.Spec spec = NetworkGenerations.get(generation);
        return rated * rpmFactor * spec.capacityMultiplier();
    }

    /**
     * Capacity of one logical server. Its multiblock volume (number of blocks)
     * multiplies the rated capacity; RPM and generation scale the whole group.
     */
    public static double groupCapacity(int blockCount, int level, float rpm, int generation) {
        double rpmFactor = Math.min(1.0D, Math.abs(rpm) / TelecomBalance.TOWER_FULL_RPM);
        double rated = TelecomBalance.SERVER_BASE_CAPACITY
                + TelecomBalance.SERVER_CAPACITY_PER_LEVEL * Math.max(0, level - 1);
        NetworkGenerations.Spec spec = NetworkGenerations.get(generation);
        return rated * Math.max(1, blockCount) * rpmFactor * spec.capacityMultiplier();
    }

    /**
     * Active load: only online players with a working phone in coverage count,
     * plus pending messages sent through this provider. Sold-but-unused SIMs
     * are not counted.
     */
    private static double activeLoad(ServerLevel level, MinecraftServer server, ProviderData provider) {
        double load = 0.0D;
        long now = level.getGameTime();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemStack phoneStack = PhoneInventory.findPhone(player);
            if (phoneStack.isEmpty()) {
                continue;
            }
            PhoneData phoneData = PhoneInventory.phoneData(phoneStack);
            SimData sim = PhoneInventory.simData(phoneStack);
            if (sim == null || !sim.providerId().equals(provider.getId())
                    || !sim.hasActiveTariff(now)) {
                continue;
            }
            if (SignalService.coverageOnly(level, player, phoneData, provider, false).connected()) {
                load += TelecomBalance.ONLINE_USER_LOAD;
            }
        }

        ProviderSavedData savedData = ProviderSavedData.get(level);
        for (MessageRecord message : savedData.getMessages()) {
            if (!message.isDelivered() && provider.getId().equals(message.getProviderId())) {
                load += TelecomBalance.PENDING_MESSAGE_LOAD;
            }
        }
        for (GlobalPos ref : savedData.getComputers()) {
            ServerLevel deviceLevel = server.getLevel(ref.dimension());
            if (deviceLevel == null || !deviceLevel.isLoaded(ref.pos())) {
                continue;
            }
            if (deviceLevel.getBlockEntity(ref.pos()) instanceof HomeComputerBlockEntity computer
                    && computer.isDownloading()
                    && provider.getId().equals(computer.getTrafficProviderId())) {
                load += computer.getTrafficLoad();
            }
        }
        return load;
    }

    /**
     * Floods the data cable graph starting at the main transceiver. Servers are
     * endpoints: we collect them but do not route through them.
     */
    private static Set<BlockPos> findReachableServers(ServerLevel level, BlockPos start) {
        Set<BlockPos> visited = new HashSet<>();
        Set<BlockPos> servers = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            // Only actual Data Cable spans are data edges. Adjacent blocks do
            // not connect on their own; switches are the only data relays.
            for (CableSpanEntity span : CableSpanEntity.attachedTo(level, current, CableSpanEntity.Kind.DATA)) {
                BlockPos other = span.otherBlock(current);
                if (other != null) {
                    addDataNeighbour(level, other, visited, queue, servers);
                }
            }
        }
        return servers;
    }

    private static void addDataNeighbour(ServerLevel level, BlockPos next, Set<BlockPos> visited,
                                         ArrayDeque<BlockPos> queue, Set<BlockPos> servers) {
        if (visited.contains(next) || !level.isLoaded(next)) {
            return;
        }
        visited.add(next);
        BlockState state = level.getBlockState(next);
        if (state.getBlock() instanceof NetworkSwitchBlock
                || state.getBlock() instanceof FiberPoleBlock) {
            queue.add(next);
        } else if (state.getBlock() instanceof SignalTransceiverBlock) {
            // Another transceiver terminates the wire; it is not a cable relay.
        } else if (level.getBlockEntity(next) instanceof ProviderServerBlockEntity) {
            // A server is a multiblock: a cable can touch any of its blocks.
            servers.addAll(ServerMultiblock.groupPositions(level, next));
        }
    }

    public static boolean isMainTransceiver(ServerLevel level, ProviderData provider, BlockPos pos) {
        GlobalPos ref = provider.getMainTransceiver();
        return ref != null && ref.dimension().equals(level.dimension()) && ref.pos().equals(pos);
    }
}
