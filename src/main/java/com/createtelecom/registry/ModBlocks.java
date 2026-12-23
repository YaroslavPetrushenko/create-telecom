package com.createtelecom.registry;

import com.createtelecom.CreateTelecom;
import com.createtelecom.block.DataCableBlock;
import com.createtelecom.block.FiberCableBlock;
import com.createtelecom.block.FiberPoleBlock;
import com.createtelecom.block.HomeComputerBlock;
import com.createtelecom.block.NetworkSwitchBlock;
import com.createtelecom.block.OpticalSplitterBlock;
import com.createtelecom.block.ProviderServerBlock;
import com.createtelecom.block.ProviderTerminalBlock;
import com.createtelecom.block.RouterBlock;
import com.createtelecom.block.SignalTransceiverBlock;
import com.createtelecom.block.TowerMastBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The complete block registry of Create: Telecom.
 *
 * <p>Keep this list in sync with BLOCKS.md.</p>
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CreateTelecom.MODID);

    private static BlockBehaviour.Properties device() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5F, 6.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .noOcclusion();
    }

    private static BlockBehaviour.Properties cable() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GRAY)
                .strength(0.4F)
                .sound(SoundType.METAL)
                .noOcclusion()
                .dynamicShape();
    }

    public static final DeferredBlock<ProviderTerminalBlock> PROVIDER_TERMINAL =
            BLOCKS.register("provider_terminal",
                    () -> new ProviderTerminalBlock(device()));
    public static final DeferredBlock<ProviderServerBlock> PROVIDER_SERVER =
            BLOCKS.register("provider_server",
                    () -> new ProviderServerBlock(device()));
    public static final DeferredBlock<SignalTransceiverBlock> SIGNAL_TRANSCEIVER =
            BLOCKS.register("signal_transceiver",
                    () -> new SignalTransceiverBlock(device()));
    public static final DeferredBlock<TowerMastBlock> TOWER_MAST =
            BLOCKS.register("tower_mast",
                    () -> new TowerMastBlock(device()));
    public static final DeferredBlock<DataCableBlock> DATA_CABLE =
            BLOCKS.register("data_cable",
                    () -> new DataCableBlock(cable()));
    public static final DeferredBlock<NetworkSwitchBlock> NETWORK_SWITCH =
            BLOCKS.register("network_switch",
                    () -> new NetworkSwitchBlock(device()));
    public static final DeferredBlock<FiberCableBlock> FIBER_CABLE =
            BLOCKS.register("fiber_cable",
                    () -> new FiberCableBlock(cable()));
    public static final DeferredBlock<OpticalSplitterBlock> OPTICAL_SPLITTER =
            BLOCKS.register("optical_splitter",
                    () -> new OpticalSplitterBlock(device()));
    public static final DeferredBlock<FiberPoleBlock> FIBER_POLE =
            BLOCKS.register("fiber_pole",
                    () -> new FiberPoleBlock(device()));
    public static final DeferredBlock<RouterBlock> ROUTER =
            BLOCKS.register("router",
                    () -> new RouterBlock(device()));
    public static final DeferredBlock<HomeComputerBlock> HOME_COMPUTER =
            BLOCKS.register("home_computer",
                    () -> new HomeComputerBlock(device()));

    private ModBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
