package com.createtelecom.client;

import com.createtelecom.CreateTelecom;
import com.createtelecom.registry.ModBlocks;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.Map;

/** Replaces the baked provider server models with Create's connected model wrapper. */
public final class ClientModelEvents {
    private static final ResourceLocation SERVER_CASING = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "block/provider_server_casing");
    private static final ResourceLocation SERVER_CONNECTED = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "block/provider_server_casing_connected");
    private static final CTSpriteShiftEntry SERVER_SHIFT = CTSpriteShifter.getCT(
            AllCTTypes.RECTANGLE, SERVER_CASING, SERVER_CONNECTED);

    private ClientModelEvents() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ClientModelEvents::onModelBake);
    }

    private static void onModelBake(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        for (BlockState state : ModBlocks.PROVIDER_SERVER.get().getStateDefinition().getPossibleStates()) {
            ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
            BakedModel original = models.get(location);
            if (original != null) {
                models.put(location, new ProviderServerCTModel(original, SERVER_SHIFT));
            }
        }
    }
}
