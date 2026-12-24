package com.createtelecom.block;

import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.telecom.DeviceUiService;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/** Home PC: Wi-Fi client, speed test terminal and traffic generator. */
public class HomeComputerBlock extends Block implements IBE<HomeComputerBlockEntity>, IWrenchable {
    public HomeComputerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<HomeComputerBlockEntity> getBlockEntityClass() {
        return HomeComputerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HomeComputerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.HOME_COMPUTER.get();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(pos) instanceof HomeComputerBlockEntity computer) {
            if (placer instanceof Player player && computer.getOwner() == null) {
                computer.setOwner(player.getUUID());
            }
            ProviderSavedData.get(serverLevel).registerComputer(
                    GlobalPos.of(serverLevel.dimension(), pos.immutable()));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            ProviderSavedData.get(serverLevel).unregisterComputer(
                    GlobalPos.of(serverLevel.dimension(), pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            DeviceUiService.open(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }
}
