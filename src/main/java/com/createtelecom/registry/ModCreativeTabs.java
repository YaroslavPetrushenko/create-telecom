package com.createtelecom.registry;

import com.createtelecom.CreateTelecom;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateTelecom.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TELECOM =
            TABS.register("telecom", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.createtelecom.telecom"))
                    .icon(() -> new ItemStack(ModItems.PHONE.get()))
                    .displayItems((parameters, output) ->
                            ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
