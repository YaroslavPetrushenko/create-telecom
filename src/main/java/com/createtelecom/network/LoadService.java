package com.createtelecom.network;

import com.createtelecom.CreateTelecom;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.telecom.TelecomBalance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Advances overload timers once per second. A server which stays overloaded
 * longer than the configured grace period goes into a fault state and needs a
 * manual restart.
 */
public final class LoadService {
    private LoadService() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        if (overworld.getGameTime() % 20L != 0L) {
            return;
        }
        ProviderSavedData savedData = ProviderSavedData.get(overworld);
        for (ProviderData provider : savedData.getProviders()) {
            tickProvider(server, provider);
        }
    }

    private static void tickProvider(MinecraftServer server, ProviderData provider) {
        NetworkSnapshot snapshot = ProviderNetwork.inspect(server.overworld(), provider);

        if (snapshot.code() == NetworkSnapshot.Code.OVERLOADED && !snapshot.servers().isEmpty()) {
            GlobalPos selected = snapshot.servers().getFirst();
            for (GlobalPos ref : snapshot.servers()) {
                ServerLevel refLevel = server.getLevel(ref.dimension());
                if (refLevel == null || !refLevel.isLoaded(ref.pos())) {
                    continue;
                }
                if (ref.equals(selected)) {
                    java.util.List<ProviderServerBlockEntity> members = groupMembers(refLevel, ref.pos());
                    if (members.isEmpty()) {
                        continue;
                    }
                    int ticks = members.getFirst().getOverloadTicks() + 20;
                    if (ticks >= TelecomBalance.OVERLOAD_GRACE_TICKS) {
                        for (ProviderServerBlockEntity member : members) {
                            member.setFaulted(true);
                            member.setOverloadTicks(0);
                        }
                        CreateTelecom.LOGGER.info(
                                "Provider {}: multiblock server at {} ({} blocks) faulted after sustained overload ({}/{} load)",
                                provider.getName(), ref.pos(), members.size(), snapshot.load(), snapshot.capacity());
                    } else {
                        for (ProviderServerBlockEntity member : members) {
                            member.setOverloadTicks(ticks);
                        }
                    }
                } else {
                    for (ProviderServerBlockEntity member : groupMembers(refLevel, ref.pos())) {
                        if (member.getOverloadTicks() > 0) {
                            member.setOverloadTicks(0);
                        }
                    }
                }
            }
        } else {
            for (GlobalPos ref : provider.getServers()) {
                ServerLevel refLevel = server.getLevel(ref.dimension());
                if (refLevel != null && refLevel.isLoaded(ref.pos())) {
                    for (ProviderServerBlockEntity serverEntity : groupMembers(refLevel, ref.pos())) {
                        if (serverEntity.getOverloadTicks() > 0) {
                            serverEntity.setOverloadTicks(
                                    Math.max(0, serverEntity.getOverloadTicks() - 20));
                        }
                    }
                }
            }
        }
    }

    private static java.util.List<ProviderServerBlockEntity> groupMembers(ServerLevel level, BlockPos pos) {
        java.util.List<ProviderServerBlockEntity> result = new java.util.ArrayList<>();
        for (BlockPos memberPos : ServerMultiblock.groupPositions(level, pos)) {
            BlockEntity be = level.getBlockEntity(memberPos);
            if (be instanceof ProviderServerBlockEntity serverEntity) {
                result.add(serverEntity);
            }
        }
        return result;
    }
}
