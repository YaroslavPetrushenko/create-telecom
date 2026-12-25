package com.createtelecom;

import com.createtelecom.command.TelecomCommands;
import com.createtelecom.config.TelecomConfig;
import com.createtelecom.client.ClientChatEvents;
import com.createtelecom.client.ClientModelEvents;
import com.createtelecom.network.LoadService;
import com.createtelecom.network.ModPayloads;
import com.createtelecom.network.ChunkLoadingService;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.registry.ModBlocks;
import com.createtelecom.registry.ModCreativeTabs;
import com.createtelecom.registry.ModDataComponents;
import com.createtelecom.registry.ModEntities;
import com.createtelecom.registry.ModItems;
import com.createtelecom.telecom.MessageService;
import com.createtelecom.telecom.ChatLock;
import com.createtelecom.telecom.HomeInternetService;
import com.simibubi.create.api.stress.BlockStressValues;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Create: Telecom — phones, SIM cards, towers and internet providers powered by Create.
 *
 * <p>The mod only loads with Create: neoforge.mods.toml lists it as a required
 * dependency.</p>
 */
@Mod(CreateTelecom.MODID)
public class CreateTelecom {
    public static final String MODID = "createtelecom";
    public static final Logger LOGGER = LoggerFactory.getLogger("Create: Telecom");

    public CreateTelecom(IEventBus modBus, ModContainer container) {
        ModBlocks.register(modBus);
        ModDataComponents.register(modBus);
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModEntities.register(modBus);
        ModCreativeTabs.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, TelecomConfig.SPEC);
        modBus.addListener(CreateTelecom::commonSetup);
        modBus.addListener(ModPayloads::register);
        NeoForge.EVENT_BUS.addListener(TelecomCommands::register);
        NeoForge.EVENT_BUS.addListener(MessageService::onServerTick);
        NeoForge.EVENT_BUS.addListener(LoadService::onServerTick);
        NeoForge.EVENT_BUS.addListener(HomeInternetService::onServerTick);
        NeoForge.EVENT_BUS.addListener(ChunkLoadingService::onServerTick);
        NeoForge.EVENT_BUS.addListener(ChunkLoadingService::onServerStopped);
        NeoForge.EVENT_BUS.addListener(ChatLock::onServerChat);
        NeoForge.EVENT_BUS.addListener(ChatLock::onCommand);
        if (FMLEnvironment.dist.isClient()) {
            ClientChatEvents.register();
            ClientModelEvents.register(modBus);
        }
        LOGGER.info("Create: Telecom {} loaded", container.getModInfo().getVersion());
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(ModBlocks.PROVIDER_SERVER.get(), () -> 8.0);
            BlockStressValues.IMPACTS.register(ModBlocks.PROVIDER_TERMINAL.get(), () -> 4.0);
        });
    }
}
