package com.createtelecom.block;

import com.createtelecom.blockentity.ProviderTerminalBlockEntity;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.telecom.TelecomUiService;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

public class ProviderTerminalBlock extends KineticBlock
        implements IBE<ProviderTerminalBlockEntity>, IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<NodeStatus> STATUS = EnumProperty.create("status", NodeStatus.class);

    public ProviderTerminalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
                .setValue(STATUS, NodeStatus.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STATUS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,
                context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Class<ProviderTerminalBlockEntity> getBlockEntityClass() {
        return ProviderTerminalBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ProviderTerminalBlockEntity> getBlockEntityType() {
        return ModBlockEntities.PROVIDER_TERMINAL.get();
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(net.minecraft.world.level.LevelReader level, BlockPos pos,
                                   BlockState state, Direction face) {
        if (face == Direction.DOWN) {
            return true;
        }
        if (!face.getAxis().isHorizontal()) {
            return false;
        }
        // The terminal is the only kinetic input of the server: touching a
        // server block makes this face a virtual shaft output for Create.
        return level.getBlockEntity(pos.relative(face)) instanceof ProviderServerBlockEntity;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(placer instanceof Player player)) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof ProviderTerminalBlockEntity terminal)) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        ProviderSavedData savedData = ProviderSavedData.get(serverLevel);
        if (terminal.getProviderId() != null && savedData.getProvider(terminal.getProviderId()) != null) {
            return;
        }

        List<ProviderData> owned = savedData.getProvidersOwnedBy(player.getUUID());
        ProviderData provider = owned.isEmpty()
                ? savedData.createProvider(player.getUUID(), player.getName().getString(),
                        player.getName().getString() + " Telecom")
                : owned.getFirst();
        terminal.setProviderId(provider.getId());
        player.displayClientMessage(Component.translatable(
                "message.createtelecom.provider_created", provider.getName())
                .withStyle(ChatFormatting.GREEN), false);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof ProviderTerminalBlockEntity terminal)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            TelecomUiService.openTerminal(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }
}
