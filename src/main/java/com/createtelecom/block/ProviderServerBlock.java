package com.createtelecom.block;

import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.blockentity.ProviderTerminalBlockEntity;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.registry.ModItems;
import com.createtelecom.network.ServerMultiblock;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Provider server. Rotation is supplied through an adjacent provider terminal;
 * the server itself has no exposed shaft face. Like a Create fluid tank it
 * forms a square prism up to 3 blocks wide and 32 blocks tall.
 */
public class ProviderServerBlock extends KineticBlock
        implements IBE<ProviderServerBlockEntity>, IWrenchable {
    /** True only while the server is alone, so the standalone model can show its front panel. */
    public static final BooleanProperty STANDALONE = BooleanProperty.create("standalone");
    public static final EnumProperty<NodeStatus> STATUS = EnumProperty.create("status", NodeStatus.class);

    public ProviderServerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STANDALONE, true)
                .setValue(STATUS, NodeStatus.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STANDALONE, STATUS);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        if (!face.getAxis().isHorizontal()) {
            return false;
        }
        return level.getBlockEntity(pos.relative(face)) instanceof ProviderTerminalBlockEntity;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!moved && oldState.getBlock() != state.getBlock()
                && level.getBlockEntity(pos) instanceof ProviderServerBlockEntity server) {
            server.requestConnectivityUpdate();
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (state.hasBlockEntity()
                && (state.getBlock() != newState.getBlock() || !newState.hasBlockEntity())
                && level.getBlockEntity(pos) instanceof ProviderServerBlockEntity server) {
            super.onRemove(state, level, pos, newState, moved);
            ConnectivityHandler.splitMulti(server);
            return;
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public Class<ProviderServerBlockEntity> getBlockEntityClass() {
        return ProviderServerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ProviderServerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.PROVIDER_SERVER.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof ProviderServerBlockEntity server)
                || !stack.is(ModItems.SERVER_UPGRADE.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int newLevel = server.getUpgradeLevel() + 1;
        if (level instanceof ServerLevel serverLevel) {
            int maxLevel = server.getUpgradeLevel();
            for (BlockPos memberPos : ServerMultiblock.groupPositions(serverLevel, pos)) {
                if (serverLevel.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member) {
                    maxLevel = Math.max(maxLevel, member.getUpgradeLevel());
                }
            }
            newLevel = maxLevel + 1;
            for (BlockPos memberPos : ServerMultiblock.groupPositions(serverLevel, pos)) {
                if (serverLevel.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member) {
                    member.setUpgradeLevel(newLevel);
                }
            }
        } else {
            server.setUpgradeLevel(newLevel);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.displayClientMessage(Component.literal(
                "The server has been improved to the level " + newLevel + "."), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof ProviderServerBlockEntity server)) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        // Servers deliberately have no GUI. An empty-hand click only restarts
        // a faulted cuboid; all other information lives in the provider terminal.
        boolean anyFaulted = false;
        for (BlockPos memberPos : ServerMultiblock.groupPositions(serverLevel, pos)) {
            if (serverLevel.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member
                    && member.isFaulted()) {
                anyFaulted = true;
                break;
            }
        }
        if (!anyFaulted) {
            return InteractionResult.PASS;
        }
        for (BlockPos memberPos : ServerMultiblock.groupPositions(serverLevel, pos)) {
            if (serverLevel.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member) {
                member.setFaulted(false);
                member.setOverloadTicks(0);
            }
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(Component.literal("The server was restarted manually."), true);
        }
        return InteractionResult.CONSUME;
    }
}
