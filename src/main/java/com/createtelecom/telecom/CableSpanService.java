package com.createtelecom.telecom;

import com.createtelecom.block.FiberPoleBlock;
import com.createtelecom.block.NetworkSwitchBlock;
import com.createtelecom.block.ProviderServerBlock;
import com.createtelecom.block.RouterBlock;
import com.createtelecom.block.SignalTransceiverBlock;
import com.createtelecom.entity.CableSpanEntity;
import com.createtelecom.provider.ProviderSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Two-click cable placement: the first right-click stores an anchor, the
 * second right-click creates one sagging cable entity between the points.
 */
public final class CableSpanService {
    public static final double MAX_SPAN_LENGTH = 32.0D;
    private static final long SELECTION_TIMEOUT_MS = 120_000L;

    private record Pending(CableSpanEntity.Kind kind, ResourceKey<Level> dimension,
                           BlockPos blockPos, Vec3 point, long createdAt) {
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private CableSpanService() {
    }

    public static void use(UseOnContext context, CableSpanEntity.Kind kind) {
        if (!(context.getPlayer() instanceof ServerPlayer player)
                || !(context.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos clickedPos = context.getClickedPos();
        Vec3 clickedPoint = context.getClickLocation();
        long now = System.currentTimeMillis();
        Pending pending = PENDING.get(player.getUUID());

        if (pending != null && now - pending.createdAt() > SELECTION_TIMEOUT_MS) {
            PENDING.remove(player.getUUID());
            pending = null;
        }

        if (pending != null && pending.blockPos().equals(clickedPos)) {
            // Cancelling must work regardless of the cable type currently held.
            PENDING.remove(player.getUUID());
            player.displayClientMessage(Component.literal("Cable anchor cleared.")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!isValidEndpoint(level, clickedPos, kind)) {
            player.displayClientMessage(Component.literal(kind == CableSpanEntity.Kind.FIBER
                    ? "Fibre cable can only attach to signal transceivers, home routers and fibre poles."
                    : "Data cable can only attach to provider servers, signal transceivers and network switches.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        registerPassiveEndpoint(level, clickedPos);
        if (pending == null) {
            PENDING.put(player.getUUID(), new Pending(kind, level.dimension(),
                    clickedPos.immutable(), clickedPoint, now));
            player.displayClientMessage(Component.literal(
                    "Cable anchor set. Right-click another block to stretch it (max "
                            + (int) MAX_SPAN_LENGTH + " blocks).")
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }
        if (pending.kind() != kind) {
            player.displayClientMessage(Component.literal(
                    "The first anchor is for a different cable type. Right-click the same block to cancel.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!pending.dimension().equals(level.dimension())) {
            PENDING.remove(player.getUUID());
            player.displayClientMessage(Component.literal(
                    "The previous cable anchor is in another dimension; anchor cleared.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!level.isLoaded(pending.blockPos())) {
            PENDING.remove(player.getUUID());
            player.displayClientMessage(Component.literal(
                    "The first anchor is no longer loaded; anchor cleared.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!isValidEndpoint(level, pending.blockPos(), kind)) {
            PENDING.remove(player.getUUID());
            player.displayClientMessage(Component.literal(
                    "The first anchor block is gone; anchor cleared.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        double distance = pending.point().distanceTo(clickedPoint);
        if (distance < 0.5D) {
            player.displayClientMessage(Component.literal(
                    "The second anchor is too close to the first one.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (distance > MAX_SPAN_LENGTH) {
            player.displayClientMessage(Component.literal(
                    "Too far: a cable spans at most " + (int) MAX_SPAN_LENGTH + " blocks.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        CableSpanEntity span = CableSpanEntity.create(level, kind, pending.point(), clickedPoint,
                pending.blockPos(), clickedPos.immutable());
        registerPassiveEndpoint(level, pending.blockPos());
        level.addFreshEntity(span);
        PENDING.remove(player.getUUID());
        if (!player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        double sag = span.sag();
        player.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT,
                        "Cable stretched: %.1f blocks, sag %.2f blocks.", distance, sag))
                .withStyle(ChatFormatting.GREEN), true);
    }

    /**
     * Each cable material has its own physical topology: data cables connect
     * servers/transceivers/switches, fibre connects transceivers/routers/poles.
     */
    public static boolean isValidEndpoint(ServerLevel level, BlockPos pos, CableSpanEntity.Kind kind) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (kind == CableSpanEntity.Kind.FIBER) {
            return state.getBlock() instanceof SignalTransceiverBlock
                    || state.getBlock() instanceof RouterBlock
                    || state.getBlock() instanceof FiberPoleBlock;
        }
        return state.getBlock() instanceof ProviderServerBlock
                || state.getBlock() instanceof SignalTransceiverBlock
                || state.getBlock() instanceof NetworkSwitchBlock;
    }

    /** Passive relay blocks have no block entity; remember them for chunk loading. */
    private static void registerPassiveEndpoint(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        ProviderSavedData data = ProviderSavedData.get(level);
        if (state.getBlock() instanceof NetworkSwitchBlock) {
            data.registerSwitch(GlobalPos.of(level.dimension(), pos.immutable()));
        } else if (state.getBlock() instanceof FiberPoleBlock) {
            data.registerPole(GlobalPos.of(level.dimension(), pos.immutable()));
        }
    }
}
