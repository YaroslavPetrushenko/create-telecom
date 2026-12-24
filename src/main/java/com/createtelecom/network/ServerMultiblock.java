package com.createtelecom.network;

import com.createtelecom.blockentity.ProviderServerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Read access to the rectilinear server multiblocks managed by Create's
 * {@code ConnectivityHandler}. The controller is the minimum corner and owns
 * the square footprint ({@code width x width x height}).
 */
public final class ServerMultiblock {
    private ServerMultiblock() {
    }

    /**
     * Returns the whole formed cuboid touching {@code start}, or just the start
     * block when the group is not initialized yet.
     */
    public static Set<BlockPos> groupPositions(ServerLevel level, BlockPos start) {
        LinkedHashSet<BlockPos> group = new LinkedHashSet<>();
        if (!(level.getBlockEntity(start) instanceof ProviderServerBlockEntity server)) {
            return group;
        }
        BlockPos controllerPos = server.getController();
        if (controllerPos == null || !level.isLoaded(controllerPos)
                || !(level.getBlockEntity(controllerPos) instanceof ProviderServerBlockEntity controller)) {
            group.add(start);
            return group;
        }
        int width = Math.max(1, Math.min(ProviderServerBlockEntity.MAX_WIDTH, controller.getWidth()));
        int height = Math.max(1, Math.min(ProviderServerBlockEntity.MAX_HEIGHT, controller.getHeight()));
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < width; z++) {
                for (int x = 0; x < width; x++) {
                    BlockPos pos = controllerPos.offset(x, y, z);
                    if (!level.isLoaded(pos)
                            || !(level.getBlockEntity(pos) instanceof ProviderServerBlockEntity member)
                            || !controllerPos.equals(member.getController())) {
                        // Never expose a half-formed group to the network/load code.
                        group.clear();
                        group.add(start);
                        return group;
                    }
                    group.add(pos);
                }
            }
        }
        return group;
    }

    /** Groups arbitrary server positions by their actual controller. */
    public static List<Set<BlockPos>> groupAll(ServerLevel level, Collection<BlockPos> positions) {
        Set<BlockPos> remaining = new HashSet<>(positions);
        List<Set<BlockPos>> groups = new ArrayList<>();
        while (!remaining.isEmpty()) {
            BlockPos seed = remaining.iterator().next();
            Set<BlockPos> group = groupPositions(level, seed);
            if (group.isEmpty()) {
                group = Set.of(seed);
            }
            remaining.removeAll(group);
            groups.add(group);
        }
        return groups;
    }

    /** The controller is the minimum-X/Z/Y corner of a Create-formed group. */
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
