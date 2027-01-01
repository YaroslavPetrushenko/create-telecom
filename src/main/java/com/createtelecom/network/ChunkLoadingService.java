package com.createtelecom.network;

import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Keeps chunks of provider infrastructure loaded while the owner is offline.
 * Uses a private TicketType so vanilla /forceload chunks are never touched.
 */
public final class ChunkLoadingService {
    private static final TicketType<ChunkPos> PROVIDER_TICKET =
            TicketType.create("createtelecom_provider", Comparator.comparingLong(ChunkPos::toLong));
    private static final int REGION_RADIUS = 1;
    private static final Map<ResourceKey<Level>, Set<ChunkPos>> ACTIVE = new HashMap<>();

    private ChunkLoadingService() {
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        // Tickets live in the server instance; the next server must add them again.
        ACTIVE.clear();
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.overworld().getGameTime() % 40L != 0L) {
            return;
        }
        ProviderSavedData savedData = ProviderSavedData.get(server.overworld());
        Map<ResourceKey<Level>, Set<ChunkPos>> desired = new HashMap<>();

        Set<ResourceKey<Level>> activeDimensions = new HashSet<>();
        for (ProviderData provider : savedData.getProviders()) {
            if (provider.getMainTransceiver() == null) {
                continue;
            }
            GlobalPos main = provider.getMainTransceiver();
            activeDimensions.add(main.dimension());
            addDesired(desired, main);
            for (GlobalPos serverPos : provider.getServers()) {
                addDesired(desired, serverPos);
            }
        }
        // Provider networks are dimension-local. Only infrastructure in a
        // dimension which actually hosts a provider's main tower can be part
        // of its data or fibre topology.
        for (GlobalPos ref : savedData.getRouters()) {
            addRelevant(desired, activeDimensions, ref);
        }
        for (GlobalPos ref : savedData.getComputers()) {
            addRelevant(desired, activeDimensions, ref);
        }
        for (GlobalPos ref : savedData.getSwitches()) {
            addRelevant(desired, activeDimensions, ref);
        }
        for (GlobalPos ref : savedData.getPoles()) {
            addRelevant(desired, activeDimensions, ref);
        }
        // Every placed transceiver can become a wireless hop for a provider.
        for (GlobalPos ref : savedData.getTransceivers()) {
            addRelevant(desired, activeDimensions, ref);
        }

        for (ResourceKey<Level> dimension : union(ACTIVE.keySet(), desired.keySet())) {
            ServerLevel level = server.getLevel(dimension);
            if (level == null) {
                continue;
            }
            Set<ChunkPos> old = ACTIVE.getOrDefault(dimension, Set.of());
            Set<ChunkPos> now = desired.getOrDefault(dimension, Set.of());
            ServerChunkCache chunkSource = level.getChunkSource();
            for (ChunkPos pos : now) {
                if (!old.contains(pos)) {
                    chunkSource.addRegionTicket(PROVIDER_TICKET, pos, REGION_RADIUS, pos, true);
                }
            }
            for (ChunkPos pos : old) {
                if (!now.contains(pos)) {
                    chunkSource.removeRegionTicket(PROVIDER_TICKET, pos, REGION_RADIUS, pos, true);
                }
            }
        }
        ACTIVE.clear();
        for (var entry : desired.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                ACTIVE.put(entry.getKey(), entry.getValue());
            }
        }
    }

    private static void addDesired(Map<ResourceKey<Level>, Set<ChunkPos>> desired, GlobalPos ref) {
        if (ref == null) {
            return;
        }
        BlockPos pos = ref.pos();
        desired.computeIfAbsent(ref.dimension(), ignored -> new HashSet<>())
                .add(new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4));
    }

    private static void addRelevant(Map<ResourceKey<Level>, Set<ChunkPos>> desired,
                                    Set<ResourceKey<Level>> activeDimensions, GlobalPos ref) {
        if (ref != null && activeDimensions.contains(ref.dimension())) {
            addDesired(desired, ref);
        }
    }

    private static Set<ResourceKey<Level>> union(Set<ResourceKey<Level>> a, Set<ResourceKey<Level>> b) {
        Set<ResourceKey<Level>> result = new HashSet<>(a);
        result.addAll(b);
        return result;
    }
}
