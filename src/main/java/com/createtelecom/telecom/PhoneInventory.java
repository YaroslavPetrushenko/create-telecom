package com.createtelecom.telecom;

import com.createtelecom.item.PhoneItem;
import com.createtelecom.registry.ModDataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Helpers for finding phones in a player's inventory and reading their data. */
public final class PhoneInventory {
    private PhoneInventory() {
    }

    public static PhoneData phoneData(ItemStack phoneStack) {
        return phoneStack.getOrDefault(ModDataComponents.PHONE_DATA.get(), PhoneData.EMPTY);
    }

    public static SimData simData(ItemStack phoneStack) {
        return phoneData(phoneStack).sim().get(ModDataComponents.SIM_DATA.get());
    }

    public static ItemStack findPhone(Player player) {
        ItemStack fallback = ItemStack.EMPTY;
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getItem() instanceof PhoneItem) {
            if (simData(mainHand) != null) {
                return mainHand;
            }
            fallback = mainHand;
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof PhoneItem) {
            if (simData(offhand) != null) {
                return offhand;
            }
            if (fallback.isEmpty()) {
                fallback = offhand;
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof PhoneItem) {
                if (simData(stack) != null) {
                    return stack;
                }
                if (fallback.isEmpty()) {
                    fallback = stack;
                }
            }
        }
        return fallback;
    }

    public static ItemStack findPhoneByNumber(Player player, String phoneNumber) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof PhoneItem) {
                SimData sim = simData(stack);
                if (sim != null && sim.phoneNumber().equals(phoneNumber)) {
                    return stack;
                }
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof PhoneItem) {
            SimData sim = simData(offhand);
            if (sim != null && sim.phoneNumber().equals(phoneNumber)) {
                return offhand;
            }
        }
        return ItemStack.EMPTY;
    }

    public static ServerPlayer findPlayerByNumber(MinecraftServer server, String phoneNumber) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!findPhoneByNumber(player, phoneNumber).isEmpty()) {
                return player;
            }
        }
        return null;
    }
}
