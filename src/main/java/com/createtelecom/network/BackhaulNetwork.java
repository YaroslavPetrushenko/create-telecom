package com.createtelecom.network;

import com.createtelecom.block.FiberPoleBlock;
import com.createtelecom.block.NetworkSwitchBlock;
import com.createtelecom.block.RouterBlock;
import com.createtelecom.block.SignalTransceiverBlock;
import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.entity.CableSpanEntity;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.telecom.SignalService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Combined provider backhaul:
 * <ul>
 *     <li>optical fibre from the main transceiver (preferred);</li>
 *     <li>wireless hops to other transceivers which are inside the coverage
 *     radius of an already connected tower;</li>
 *     <li>fibre from wireless-connected towers continues normally.</li>
 * </ul>
 * Routers are fibre endpoints for homes.
 */
public final class BackhaulNetwork {
    public record Discovery(Set<BlockPos> towerPositions, Set<BlockPos> routerPositions) {
    }

    private BackhaulNetwork() {
    }

    public static Discovery discover(ServerLevel level, ProviderData provider) {
        GlobalPos main = provider.getMainTransceiver();
        if (main == null || !main.dimension().equals(level.dimension())
                || !level.isLoaded(main.pos())) {
            return new Discovery(Set.of(), Set.of());
        }

        ProviderSavedData data = ProviderSavedData.get(level);
        LinkedHashSet<BlockPos> towers = new LinkedHashSet<>();
        LinkedHashSet<BlockPos> routers = new LinkedHashSet<>();
        HashSet<BlockPos> visitedPassive = new HashSet<>();
        ArrayDeque<BlockPos> pendingTowers = new ArrayDeque<>();

        towers.add(main.pos());
        pendingTowers.add(main.pos());

        while (true) {
            // Expand fibre from every newly connected tower (main, fibre or wireless).
            while (!pendingTowers.isEmpty()) {
                BlockPos start = pendingTowers.poll();
                ArrayDeque<BlockPos> queue = new ArrayDeque<>();
                queue.add(start);
                while (!queue.isEmpty()) {
                    BlockPos current = queue.poll();
                    for (Direction direction : Direction.values()) {
                        BlockPos next = current.relative(direction);
                        if (!level.isLoaded(next) || visitedPassive.contains(next)) {
                            continue;
                        }
                        BlockState state = level.getBlockState(next);
                        if (state.getBlock() instanceof FiberPoleBlock
                                || state.getBlock() instanceof NetworkSwitchBlock) {
                            visitedPassive.add(next);
                            queue.add(next);
                        } else if (state.getBlock() instanceof SignalTransceiverBlock) {
                            if (towers.add(next)) {
                                pendingTowers.add(next);
                            }
                        } else if (state.getBlock() instanceof RouterBlock) {
                            routers.add(next);
                        }
                    }
                    for (CableSpanEntity span : CableSpanEntity.attachedTo(level, current)) {
                        BlockPos other = span.otherBlock(current);
                        if (other == null || !level.isLoaded(other) || visitedPassive.contains(other)) {
                            continue;
                        }
                        BlockState state = level.getBlockState(other);
                        if (state.getBlock() instanceof FiberPoleBlock
                                || state.getBlock() instanceof NetworkSwitchBlock) {
                            visitedPassive.add(other);
                            queue.add(other);
                        } else if (state.getBlock() instanceof SignalTransceiverBlock) {
                            if (towers.add(other)) {
                                pendingTowers.add(other);
                            }
                        } else if (state.getBlock() instanceof RouterBlock) {
                            routers.add(other);
                        }
                    }
                }
            }

            // Add wireless hops: candidate transceivers inside range of a connected tower.
            boolean addedWireless = false;
            for (GlobalPos ref : data.getTransceivers()) {
                if (!ref.dimension().equals(level.dimension())
                        || !level.isLoaded(ref.pos()) || towers.contains(ref.pos())) {
                    continue;
                }
                if (!(level.getBlockEntity(ref.pos()) instanceof SignalTransceiverBlockEntity candidate)) {
                    continue;
                }
                if (Math.abs(candidate.getSpeed()) < 1.0e-4F || candidate.isOverStressed()) {
                    // A stopped or overloaded candidate cannot relay fibre or wireless backhaul.
                    continue;
                }
                for (BlockPos servedPos : towers) {
                    if (!(level.getBlockEntity(servedPos) instanceof SignalTransceiverBlockEntity servedTower)) {
                        continue;
                    }
                    double range = SignalService.rangeOf(level, servedPos, servedTower);
                    if (range <= 0.0D) {
                        continue;
                    }
                    double dx = candidate.getBlockPos().getX() + 0.5D
                            - (servedPos.getX() + 0.5D);
                    double dy = candidate.getBlockPos().getY() + 0.5D
                            - (servedPos.getY() + 0.5D);
                    double dz = candidate.getBlockPos().getZ() + 0.5D
                            - (servedPos.getZ() + 0.5D);
                    if (dx * dx + dy * dy + dz * dz <= range * range) {
                        towers.add(ref.pos());
                        pendingTowers.add(ref.pos());
                        addedWireless = true;
                        break;
                    }
                }
            }
            if (!addedWireless) {
                break;
            }
        }
        return new Discovery(Collections.unmodifiableSet(towers),
                Collections.unmodifiableSet(routers));
    }
}
