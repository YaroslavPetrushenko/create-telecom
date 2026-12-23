package com.createtelecom.registry;

import com.createtelecom.CreateTelecom;
import com.createtelecom.item.DescribedBlockItem;
import com.createtelecom.item.PhoneItem;
import com.createtelecom.telecom.PhoneData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Items: block items, the phone, SIM cards and upgrade modules.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CreateTelecom.MODID);

    // Every placeable block gets a BlockItem with the same id.
    public static final DeferredItem<BlockItem> PROVIDER_TERMINAL =
            ITEMS.register("provider_terminal", () -> new DescribedBlockItem(
                    ModBlocks.PROVIDER_TERMINAL.get(), new Item.Properties(),
                    "tooltip.createtelecom.provider_terminal"));
    public static final DeferredItem<BlockItem> PROVIDER_SERVER =
            ITEMS.register("provider_server", () -> new DescribedBlockItem(
                    ModBlocks.PROVIDER_SERVER.get(), new Item.Properties(),
                    "tooltip.createtelecom.provider_server"));
    public static final DeferredItem<BlockItem> SIGNAL_TRANSCEIVER =
            ITEMS.registerSimpleBlockItem("signal_transceiver", ModBlocks.SIGNAL_TRANSCEIVER);
    public static final DeferredItem<BlockItem> TOWER_MAST =
            ITEMS.registerSimpleBlockItem("tower_mast", ModBlocks.TOWER_MAST);
    public static final DeferredItem<BlockItem> DATA_CABLE =
            ITEMS.registerSimpleBlockItem("data_cable", ModBlocks.DATA_CABLE);
    public static final DeferredItem<BlockItem> NETWORK_SWITCH =
            ITEMS.registerSimpleBlockItem("network_switch", ModBlocks.NETWORK_SWITCH);
    public static final DeferredItem<BlockItem> FIBER_CABLE =
            ITEMS.registerSimpleBlockItem("fiber_cable", ModBlocks.FIBER_CABLE);
    public static final DeferredItem<BlockItem> OPTICAL_SPLITTER =
            ITEMS.registerSimpleBlockItem("optical_splitter", ModBlocks.OPTICAL_SPLITTER);
    public static final DeferredItem<BlockItem> FIBER_POLE =
            ITEMS.registerSimpleBlockItem("fiber_pole", ModBlocks.FIBER_POLE);
    public static final DeferredItem<BlockItem> ROUTER =
            ITEMS.registerSimpleBlockItem("router", ModBlocks.ROUTER);
    public static final DeferredItem<BlockItem> HOME_COMPUTER =
            ITEMS.registerSimpleBlockItem("home_computer", ModBlocks.HOME_COMPUTER);

    public static final DeferredItem<PhoneItem> PHONE =
            ITEMS.register("phone", () -> new PhoneItem(new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.PHONE_DATA.get(), PhoneData.EMPTY)));
    public static final DeferredItem<Item> SIM_CARD =
            ITEMS.registerSimpleItem("sim_card", new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> ANTENNA_UPGRADE =
            ITEMS.registerSimpleItem("antenna_upgrade", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> AMPLIFIER_UPGRADE =
            ITEMS.registerSimpleItem("amplifier_upgrade", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SERVER_UPGRADE =
            ITEMS.registerSimpleItem("server_upgrade", new Item.Properties().stacksTo(16));

    /** Generations 2G..6G, first the transmitter modules, then the phone modules. */
    public static final List<DeferredItem<Item>> NETWORK_MODULES = new ArrayList<>();
    public static final List<DeferredItem<Item>> PHONE_MODULES = new ArrayList<>();

    static {
        for (int generation = 2; generation <= 6; generation++) {
            NETWORK_MODULES.add(ITEMS.registerSimpleItem(
                    "network_module_" + generation + "g",
                    new Item.Properties().stacksTo(1)));
            PHONE_MODULES.add(ITEMS.registerSimpleItem(
                    "phone_module_" + generation + "g",
                    new Item.Properties().stacksTo(1)));
        }
    }

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
