package com.createtelecom.client;

import com.createtelecom.registry.ModBlockEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Registers the provider server's whole-cuboid block entity renderer. */
public final class ClientModelEvents {
    private ClientModelEvents() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ClientModelEvents::onRegisterRenderers);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.PROVIDER_SERVER.get(),
                ProviderServerRenderer::new);
    }
}
