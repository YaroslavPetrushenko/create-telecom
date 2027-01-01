package com.createtelecom.block;

import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.registry.ModItems;
import com.createtelecom.telecom.DeviceUiService;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * Top of a provider tower: transmitter/receiver with a bottom shaft input.
 * Put it on a tower mast or directly on a Create shaft.
 */
public class SignalTransceiverBlock extends KineticBlock
        implements IBE<SignalTransceiverBlockEntity>, IWrenchable {
    public static final EnumProperty<NodeStatus> STATUS = EnumProperty.create("status", NodeStatus.class);

    public SignalTransceiverBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STATUS, NodeStatus.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATUS);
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
    public Class<SignalTransceiverBlockEntity> getBlockEntityClass() {
        return SignalTransceiverBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SignalTransceiverBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SIGNAL_TRANSCEIVER.get();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel) {
            ProviderSavedData data = ProviderSavedData.get(serverLevel);
            if (data.getTransceivers().add(GlobalPos.of(serverLevel.dimension(), pos.immutable()))) {
                data.setDirty();
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos,
                         BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            ProviderSavedData data = ProviderSavedData.get(serverLevel);
            if (data.getTransceivers().remove(GlobalPos.of(serverLevel.dimension(), pos))) {
                data.setDirty();
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof SignalTransceiverBlockEntity tower)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean applied = false;
        String message = "";
        if (stack.is(ModItems.ANTENNA_UPGRADE.get())) {
            tower.setAntennaLevel(tower.getAntennaLevel() + 1);
            message = "The antenna has been improved to the level " + tower.getAntennaLevel() + ".";
            applied = true;
        } else if (stack.is(ModItems.AMPLIFIER_UPGRADE.get())) {
            tower.setAmplifierLevel(tower.getAmplifierLevel() + 1);
            message = "The amplifier has been upgraded to the level " + tower.getAmplifierLevel() + ".";
            applied = true;
        } else {
            for (int i = 0; i < ModItems.NETWORK_MODULES.size(); i++) {
                int generation = i + 2;
                if (!stack.is(ModItems.NETWORK_MODULES.get(i).get())) {
                    continue;
                }
                if (generation <= tower.getGeneration()) {
                    message = "The tower has already installed a generation no lower " + generation + "G.";
                } else {
                    tower.setGeneration(generation);
                    message = "Tower network generation improved to " + generation + "G.";
                    applied = true;
                }
                break;
            }
        }
        if (!applied) {
            if (!message.isEmpty()) {
                player.displayClientMessage(Component.literal(message), true);
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.displayClientMessage(Component.literal(message), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof SignalTransceiverBlockEntity tower)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            DeviceUiService.open(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }
}
