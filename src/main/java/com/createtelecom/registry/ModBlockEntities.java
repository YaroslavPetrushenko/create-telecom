package com.createtelecom.registry;

import com.createtelecom.CreateTelecom;
import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.blockentity.ProviderTerminalBlockEntity;
import com.createtelecom.blockentity.RouterBlockEntity;
import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.blockentity.TowerMastBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTelecom.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProviderTerminalBlockEntity>> PROVIDER_TERMINAL =
            BLOCK_ENTITIES.register("provider_terminal",
                    () -> BlockEntityType.Builder.of(ProviderTerminalBlockEntity::new,
                            ModBlocks.PROVIDER_TERMINAL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProviderServerBlockEntity>> PROVIDER_SERVER =
            BLOCK_ENTITIES.register("provider_server",
                    () -> BlockEntityType.Builder.of(ProviderServerBlockEntity::new,
                            ModBlocks.PROVIDER_SERVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SignalTransceiverBlockEntity>> SIGNAL_TRANSCEIVER =
            BLOCK_ENTITIES.register("signal_transceiver",
                    () -> BlockEntityType.Builder.of(SignalTransceiverBlockEntity::new,
                            ModBlocks.SIGNAL_TRANSCEIVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TowerMastBlockEntity>> TOWER_MAST =
            BLOCK_ENTITIES.register("tower_mast",
                    () -> BlockEntityType.Builder.of(TowerMastBlockEntity::new,
                            ModBlocks.TOWER_MAST.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RouterBlockEntity>> ROUTER =
            BLOCK_ENTITIES.register("router",
                    () -> BlockEntityType.Builder.of(RouterBlockEntity::new,
                            ModBlocks.ROUTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HomeComputerBlockEntity>> HOME_COMPUTER =
            BLOCK_ENTITIES.register("home_computer",
                    () -> BlockEntityType.Builder.of(HomeComputerBlockEntity::new,
                            ModBlocks.HOME_COMPUTER.get()).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
