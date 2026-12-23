package com.createtelecom.registry;

import com.createtelecom.CreateTelecom;
import com.createtelecom.telecom.PhoneData;
import com.createtelecom.telecom.SimData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateTelecom.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimData>> SIM_DATA =
            DATA_COMPONENTS.registerComponentType("sim_data", builder ->
                    builder.persistent(SimData.CODEC).networkSynchronized(SimData.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PhoneData>> PHONE_DATA =
            DATA_COMPONENTS.registerComponentType("phone_data", builder ->
                    builder.persistent(PhoneData.CODEC).networkSynchronized(PhoneData.STREAM_CODEC));

    private ModDataComponents() {
    }

    public static void register(IEventBus modBus) {
        DATA_COMPONENTS.register(modBus);
    }
}
