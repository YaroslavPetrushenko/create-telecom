package com.createtelecom.network;

import com.createtelecom.block.FiberCableBlock;
import com.createtelecom.block.FiberPoleBlock;
import com.createtelecom.block.OpticalSplitterBlock;
import com.createtelecom.block.RouterBlock;
import com.createtelecom.block.SignalTransceiverBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Floods the optical fibre graph from the main transceiver.
 *
 * <p>Fibre cables, splitters and fibre poles are pass-through routing nodes.
 * Transceivers reached through fibre become secondary towers of the provider;
 * routers are fibre endpoints for homes.</p>
 */
public final class FiberNetwork {
    private static final int MAX_NODES = 4096;

    public record Discovery(Set<BlockPos> towerPositions, Set<BlockPos> routerPositions) {
    }

    private FiberNetwork() {
    }

    public static Discovery discover(ServerLevel level, BlockPos mainTowerPos) {
        Set<BlockPos> visited = new LinkedHashSet<>();
        Set<BlockPos> towers = new LinkedHashSet<>();
        Set<BlockPos> routers = new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        queue.add(mainTowerPos);
        visited.add(mainTowerPos);
        towers.add(mainTowerPos);

        while (!queue.isEmpty() && visited.size() < MAX_NODES) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (visited.contains(next) || !level.isLoaded(next)) {
                    continue;
                }
                BlockState state = level.getBlockState(next);
                if (state.getBlock() instanceof FiberCableBlock
                        || state.getBlock() instanceof OpticalSplitterBlock
                        || state.getBlock() instanceof FiberPoleBlock) {
                    visited.add(next);
                    queue.add(next);
                } else if (state.getBlock() instanceof SignalTransceiverBlock) {
                    visited.add(next);
                    towers.add(next);
                    // Fiber can continue from a connected secondary tower.
                    queue.add(next);
                } else if (state.getBlock() instanceof RouterBlock) {
                    routers.add(next);
                }
            }
        }
        return new Discovery(towers, routers);
    }
}
