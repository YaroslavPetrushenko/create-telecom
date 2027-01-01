package com.createtelecom.blockentity;

import com.createtelecom.block.NodeStatus;
import com.createtelecom.block.ProviderServerBlock;
import com.createtelecom.network.ServerMultiblock;
import com.createtelecom.registry.ModBlockEntities;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Provider server. The numeric level is unbounded; actual capacity and load
 * handling are implemented in the server subsystem.
 *
 * <p>The block is a Create multiblock container: like a fluid tank it forms a
 * square prism (up to 3 blocks wide and 32 blocks tall) and stores the
 * controller position, width and height. Create's {@link ConnectivityHandler}
 * is used to form and split the group.</p>
 */
public class ProviderServerBlockEntity extends KineticBlockEntity
        implements IMultiBlockEntityContainer {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_WIDTH = 3;
    public static final int MAX_HEIGHT = 32;

    private int upgradeLevel = MIN_LEVEL;
    private int overloadTicks;
    private boolean faulted;

    @Nullable
    private BlockPos controller;
    @Nullable
    private BlockPos lastKnownPos;
    private boolean updateConnectivity;
    private int width = 1;
    private int height = 1;

    public ProviderServerBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.PROVIDER_SERVER.get(), pos, state);
    }

    public ProviderServerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getUpgradeLevel() {
        return upgradeLevel;
    }

    public void setUpgradeLevel(int level) {
        this.upgradeLevel = Math.max(MIN_LEVEL, level);
        notifyUpdate();
    }

    public boolean isFaulted() {
        return faulted;
    }

    public void setFaulted(boolean faulted) {
        this.faulted = faulted;
        notifyUpdate();
    }

    public int getOverloadTicks() {
        return overloadTicks;
    }

    public void setOverloadTicks(int overloadTicks) {
        int clamped = Math.max(0, overloadTicks);
        if (this.overloadTicks != clamped) {
            this.overloadTicks = clamped;
            if (getLevel() != null) {
                setChanged();
            }
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        ProviderServerBlockEntity controller = getControllerBE();
        int groupWidth = Math.max(1, controller.getWidth());
        int groupHeight = Math.max(1, controller.getHeight());
        tooltip.add(Component.translatable("goggle.createtelecom.title_server").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("goggle.createtelecom.multiblock", groupWidth, groupWidth, groupHeight)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("goggle.createtelecom.level", getUpgradeLevel())
                .withStyle(ChatFormatting.GRAY));
        String stateKey = isFaulted() ? "goggle.createtelecom.state_fault"
                : isOverStressed() ? "goggle.createtelecom.state_overloaded"
                : "goggle.createtelecom.state_works";
        tooltip.add(Component.translatable("goggle.createtelecom.state",
                Component.translatable(stateKey)).withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** Called by the block after placement; connectivity is resolved on the next tick. */
    public void requestConnectivityUpdate() {
        updateConnectivity = true;
    }

    @Override
    public void tick() {
        super.tick();
        net.minecraft.world.level.Level world = getLevel();
        if (world == null) {
            return;
        }
        if (lastKnownPos == null) {
            lastKnownPos = worldPosition;
        } else if (!lastKnownPos.equals(worldPosition)) {
            onPositionChanged();
            return;
        }
        if (!world.isClientSide && updateConnectivity) {
            updateConnectivity = false;
            if (isController()) {
                ConnectivityHandler.formMulti(this);
            }
            if (world instanceof ServerLevel serverLevel) {
                refreshGroupState(serverLevel);
            }
        }
        if (!world.isClientSide) {
            updateStatusProperty();
        }
    }

    private void updateStatusProperty() {
        BlockState state = getBlockState();
        if (!state.hasProperty(ProviderServerBlock.STATUS)) {
            return;
        }
        NodeStatus status;
        if (faulted) {
            status = NodeStatus.FAULT;
        } else if (isOverStressed() || overloadTicks > 0) {
            status = NodeStatus.WARNING;
        } else if (Math.abs(getSpeed()) > 1.0e-4F) {
            status = NodeStatus.ACTIVE;
        } else {
            status = NodeStatus.IDLE;
        }
        if (state.getValue(ProviderServerBlock.STATUS) != status) {
            getLevel().setBlock(worldPosition, state.setValue(ProviderServerBlock.STATUS, status), 3);
        }
    }

    /**
     * Create caches each block's stress contribution, and block-state data can
     * lag behind a saved shape after a resource/version update. Normalize every
     * member after formation so exactly the whole cuboid uses the renderer and
     * the controller's stretched shell is not overdrawn by a leftover baked
     * single-block model.
     */
    private void refreshGroupState(ServerLevel serverLevel) {
        java.util.Set<BlockPos> group = ServerMultiblock.groupPositions(serverLevel, worldPosition);
        boolean standalone = group.size() <= 1;
        for (BlockPos memberPos : group) {
            if (serverLevel.getBlockEntity(memberPos) instanceof ProviderServerBlockEntity member) {
                if (member.hasNetwork()) {
                    member.getOrCreateNetwork().updateStressFor(member, member.calculateStressApplied());
                }
                member.setStandaloneState(standalone);
            }
        }
    }

    private void setStandaloneState(boolean standalone) {
        if (getLevel() == null) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(ProviderServerBlock.STANDALONE)
                && state.getValue(ProviderServerBlock.STANDALONE) != standalone) {
            getLevel().setBlock(worldPosition, state.setValue(ProviderServerBlock.STANDALONE, standalone), 6);
        }
    }

    private void onPositionChanged() {
        removeController(true);
        lastKnownPos = worldPosition;
    }

    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controller;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity & IMultiBlockEntityContainer> T getControllerBE() {
        if (!isController() && hasLevel()) {
            BlockEntity be = getLevel().getBlockEntity(controller);
            if (be instanceof ProviderServerBlockEntity server) {
                return (T) server;
            }
        }
        return (T) this;
    }

    @Override
    public boolean isController() {
        return controller == null || worldPosition.equals(controller);
    }

    @Override
    public void setController(BlockPos controller) {
        if (getLevel() == null || getLevel().isClientSide) {
            return;
        }
        if (!controller.equals(this.controller)) {
            this.controller = controller;
            setChanged();
            sendData();
        }
    }

    @Override
    public void removeController(boolean keepFluids) {
        if (getLevel() == null || getLevel().isClientSide) {
            return;
        }
        updateConnectivity = true;
        controller = null;
        width = 1;
        height = 1;
        setChanged();
        sendData();
        applyStandaloneState();
    }

    @Override
    public BlockPos getLastKnownPos() {
        return lastKnownPos;
    }

    @Override
    public void preventConnectivityUpdate() {
        updateConnectivity = false;
    }

    @Override
    public void notifyMultiUpdated() {
        applyStandaloneState();
    }

    private void applyStandaloneState() {
        if (getLevel() == null) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(ProviderServerBlock.STANDALONE)) {
            return;
        }
        boolean standalone = getWidth() == 1 && getHeight() == 1;
        BlockState updated = state.setValue(ProviderServerBlock.STANDALONE, standalone);
        if (updated != state) {
            getLevel().setBlock(worldPosition, updated, 6);
        }
        // Rebuild the CT model data even when only the group dimensions changed
        // (for example 2x2 -> 3x3, where the block state itself stays the same).
        getLevel().sendBlockUpdated(worldPosition, updated, updated, 2);
    }

    @Override
    public Axis getMainConnectionAxis() {
        return Axis.Y;
    }

    @Override
    public int getMaxLength(Axis longAxis, int width) {
        return longAxis == Axis.Y ? MAX_HEIGHT : getMaxWidth();
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void setHeight(int height) {
        this.height = Math.max(1, Math.min(MAX_HEIGHT, height));
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public void setWidth(int width) {
        this.width = Math.max(1, Math.min(MAX_WIDTH, width));
    }

    @Override
    public float calculateStressApplied() {
        float impact = super.calculateStressApplied();
        if (getLevel() instanceof ServerLevel serverLevel) {
            int size = ServerMultiblock.groupPositions(serverLevel, getBlockPos()).size();
            if (size > 1) {
                impact *= size;
                lastStressApplied = impact;
            }
        }
        return impact;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Level", upgradeLevel);
        tag.putBoolean("Faulted", faulted);
        if (!clientPacket) {
            tag.putInt("OverloadTicks", overloadTicks);
            tag.putBoolean("Uninitialized", updateConnectivity);
        }
        if (lastKnownPos != null) {
            tag.put("LastKnownPos", NbtUtils.writeBlockPos(lastKnownPos));
        }
        if (!isController() && controller != null) {
            tag.put("Controller", NbtUtils.writeBlockPos(controller));
        }
        if (isController()) {
            tag.putInt("ServerWidth", width);
            tag.putInt("ServerHeight", height);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        upgradeLevel = Math.max(MIN_LEVEL, tag.getInt("Level"));
        faulted = tag.getBoolean("Faulted");
        if (!clientPacket) {
            overloadTicks = tag.getInt("OverloadTicks");
        }

        controller = tag.contains("Controller")
                ? NbtUtils.readBlockPos(tag, "Controller").orElse(null) : null;
        lastKnownPos = tag.contains("LastKnownPos")
                ? NbtUtils.readBlockPos(tag, "LastKnownPos").orElse(null) : null;
        width = 1;
        height = 1;
        if (isController()) {
            width = Math.max(1, Math.min(MAX_WIDTH, tag.getInt("ServerWidth")));
            height = Math.max(1, Math.min(MAX_HEIGHT, tag.getInt("ServerHeight")));
            // Old worlds did not store multiblock metadata. Re-run formation so
            // existing adjoining servers become one block group too.
            if (!clientPacket) {
                updateConnectivity = true;
            }
        } else if (!clientPacket) {
            updateConnectivity = true;
        }
    }
}
