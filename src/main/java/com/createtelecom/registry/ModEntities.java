package com.createtelecom.registry;

import com.createtelecom.CreateTelecom;
import com.createtelecom.entity.CableSpanEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types used for rendered infrastructure that is not a block. */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CreateTelecom.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<CableSpanEntity>> CABLE_SPAN =
            ENTITIES.register("cable_span", () -> EntityType.Builder
                    .<CableSpanEntity>of(CableSpanEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .noSummon()
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .build("cable_span"));

    private ModEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
