package com.createtelecom.client;

import com.createtelecom.registry.ModBlocks;
import com.createtelecom.registry.ModBlockEntities;
import com.createtelecom.registry.ModEntities;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Registers the provider server's whole-cuboid block entity renderer. */
public final class ClientModelEvents {
    private ClientModelEvents() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ClientModelEvents::onRegisterRenderers);
        modBus.addListener(ClientModelEvents::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ROUTER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.NETWORK_SWITCH.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.DATA_CABLE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.FIBER_CABLE.get(), RenderType.cutout());
        });
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.PROVIDER_SERVER.get(),
                ProviderServerRenderer::new);
        event.registerEntityRenderer(ModEntities.CABLE_SPAN.get(), CableSpanRenderer::new);
    }
}
