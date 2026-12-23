package com.createtelecom.block;

import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.registry.ModItems;
import com.createtelecom.telecom.DeviceUiService;
import com.createtelecom.network.ServerMultiblock;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Kinetic provider server. Its shaft enters from the bottom face, the same
 * way as the transmitter.
 */
public class ProviderServerBlock extends KineticBlock
        implements IBE<ProviderServerBlockEntity> {
    public ProviderServerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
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
                "Сервер улучшен до уровня " + newLevel + "."), true);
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
        if (player instanceof ServerPlayer serverPlayer) {
            DeviceUiService.open(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }
}
