package com.createtelecom.client;

import com.createtelecom.CreateTelecom;
import com.createtelecom.network.TelecomPayloads;
import com.createtelecom.registry.ModItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;

/** Registers Create: Telecom's Ponder scenes and category tag. */
public final class TelecomPonderPlugin implements PonderPlugin {
    private TelecomPonderPlugin() {
    }

    public static void register() {
        PonderIndex.addPlugin(new TelecomPonderPlugin());
    }

    @Override
    public String getModId() {
        return CreateTelecom.MODID;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateTelecom.MODID, path);
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(id("provider_terminal"))
                .addStoryBoard("telecom_terminal", TelecomPonderScenes::terminal);
        helper.forComponents(id("provider_server"))
                .addStoryBoard("telecom_server", TelecomPonderScenes::server);
        helper.forComponents(id("signal_transceiver"))
                .addStoryBoard("telecom_transceiver", TelecomPonderScenes::transceiver);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        ResourceLocation tagId = id("telecom");
        helper.registerTag(tagId)
                .title("Create: Telecom")
                .description("Phones, providers, towers and home internet")
                .addToIndex()
                .item(ModItems.PHONE.get())
                .register();
        helper.addTagToComponent(id("provider_terminal"), tagId);
        helper.addTagToComponent(id("provider_server"), tagId);
        helper.addTagToComponent(id("signal_transceiver"), tagId);
        helper.addTagToComponent(id("router"), tagId);
        helper.addTagToComponent(id("network_switch"), tagId);
        helper.addTagToComponent(id("fiber_pole"), tagId);
        helper.addTagToComponent(id("home_computer"), tagId);
    }
}
