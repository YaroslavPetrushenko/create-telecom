package com.createtelecom.network;

import com.createtelecom.blockentity.ProviderServerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Groups face-connected provider server blocks into one multiblock server.
 * A 3x3x1 slab is one server; adding another layer makes the same server
 * taller, just like a Create fluid tank.
 */
public final class ServerMultiblock {
    private ServerMultiblock() {
    }

    public static Set<BlockPos> groupPositions(ServerLevel level, BlockPos start) {
        LinkedHashSet<BlockPos> group = new LinkedHashSet<>();
        if (!(level.getBlockEntity(start) instanceof ProviderServerBlockEntity)) {
            return group;
        }
        group.add(start);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (group.contains(next) || !level.isLoaded(next)) {
                    continue;
                }
                if (level.getBlockEntity(next) instanceof ProviderServerBlockEntity) {
                    group.add(next);
                    queue.add(next);
                }
            }
        }
        return group;
    }

    /** Splits arbitrary positions into face-connected server groups. */
    public static List<Set<BlockPos>> groupAll(Collection<BlockPos> positions) {
        Set<BlockPos> remaining = new HashSet<>(positions);
        List<Set<BlockPos>> groups = new ArrayList<>();
        while (!remaining.isEmpty()) {
            BlockPos seed = remaining.iterator().next();
            remaining.remove(seed);
            LinkedHashSet<BlockPos> group = new LinkedHashSet<>();
            group.add(seed);
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(seed);
            while (!queue.isEmpty()) {
                BlockPos current = queue.poll();
                for (Direction direction : Direction.values()) {
                    BlockPos next = current.relative(direction);
                    if (remaining.remove(next)) {
                        group.add(next);
                        queue.add(next);
                    }
                }
            }
            groups.add(group);
        }
        return groups;
    }

    public static BlockPos representative(Set<BlockPos> group) {
        BlockPos result = null;
        for (BlockPos pos : group) {
            if (result == null || pos.asLong() < result.asLong()) {
                result = pos;
            }
        }
        return result;
    }
}
