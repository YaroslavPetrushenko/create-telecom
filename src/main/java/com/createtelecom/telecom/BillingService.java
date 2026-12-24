package com.createtelecom.telecom;

import com.createtelecom.item.PhoneItem;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.provider.TariffOffer;
import com.createtelecom.provider.TariffType;
import com.createtelecom.registry.ModDataComponents;
import com.createtelecom.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Atomic payments in vanilla items. The provider's cashbox lives in
 * ProviderData (27 slots); no virtual currency is introduced.
 */
public final class BillingService {
    public record Result(boolean ok, String message) {
        public static Result fail(String message) {
            return new Result(false, message);
        }

        public static Result success(String message) {
            return new Result(true, message);
        }
    }

    private BillingService() {
    }

    public static boolean canAfford(ServerPlayer player, ItemStack price) {
        int needed = price.getCount();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, price)) {
                needed -= stack.getCount();
                if (needed <= 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void consume(ServerPlayer player, ItemStack price) {
        int needed = price.getCount();
        for (int i = 0; i < player.getInventory().getContainerSize() && needed > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, price)) {
                int take = Math.min(needed, stack.getCount());
                stack.shrink(take);
                needed -= take;
            }
        }
    }

    private static boolean canAccept(ProviderData provider, ItemStack price) {
        int free = 0;
        for (ItemStack slot : provider.getCashbox()) {
            if (slot.isEmpty()) {
                free += price.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(slot, price)) {
                free += Math.max(0, slot.getMaxStackSize() - slot.getCount());
            }
        }
        return free >= price.getCount();
    }

    private static void addToCashbox(ProviderData provider, ItemStack price) {
        ItemStack remaining = price.copy();
        List<ItemStack> cashbox = provider.getCashbox();
        for (int i = 0; i < cashbox.size() && !remaining.isEmpty(); i++) {
            ItemStack slot = cashbox.get(i);
            if (slot.isEmpty()) {
                cashbox.set(i, remaining.copy());
                remaining = ItemStack.EMPTY;
            } else if (ItemStack.isSameItemSameComponents(slot, price)) {
                int move = Math.min(remaining.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(move);
                remaining.shrink(move);
            }
        }
    }

    /**
     * Charges one item-stack price from the buyer's inventory into the
     * provider's cashbox. Checks both sides before changing anything.
     */
    public static Result charge(ServerPlayer buyer, ProviderData provider, ItemStack price) {
        if (price.isEmpty()) {
            return Result.fail("No price specified.");
        }
        if (!canAfford(buyer, price)) {
            return Result.fail("There are not enough items to pay for.");
        }
        if (!canAccept(provider, price)) {
            return Result.fail("The provider's cash register is full.");
        }
        consume(buyer, price);
        addToCashbox(provider, price);
        ProviderSavedData.get(buyer.serverLevel()).setDirty();
        return Result.success("");
    }

    /**
     * Buys a mobile offer. If the buyer holds a phone with a SIM of this
     * provider, its subscription is extended; a phone without a SIM receives a
     * new activated SIM. Otherwise the buyer gets a new SIM card item.
     */
    public static Result buyMobile(ServerPlayer buyer, ProviderData provider, TariffOffer offer) {
        if (offer.getType() != TariffType.MOBILE) {
            return Result.fail("This is not a mobile tariff.");
        }
        ItemStack price = offer.getPrice();
        if (price.isEmpty()) {
            return Result.fail("The tariff does not have a specified price.");
        }
        ItemStack held = buyer.getMainHandItem();
        boolean heldPhone = held.getItem() instanceof PhoneItem;
        PhoneData phoneData = heldPhone ? PhoneInventory.phoneData(held) : PhoneData.EMPTY;
        SimData existingSim = heldPhone ? PhoneInventory.simData(held) : null;
        if (existingSim != null && !existingSim.providerId().equals(provider.getId())) {
            return Result.fail("The phone has a SIM from another provider.");
        }
        Result payment = charge(buyer, provider, price);
        if (!payment.ok()) {
            return payment;
        }

        ProviderSavedData savedData = ProviderSavedData.get(buyer.serverLevel());
        long now = buyer.serverLevel().getGameTime();
        String number;
        long baseExpiry;
        if (existingSim != null) {
            number = existingSim.phoneNumber();
            baseExpiry = Math.max(now, existingSim.expiresAt());
        } else {
            number = savedData.allocatePhoneNumber();
            baseExpiry = now;
        }
        SimData newSim = new SimData(provider.getId(), number, offer.getName(),
                baseExpiry + offer.durationTicks());

        ItemStack simStack = new ItemStack(ModItems.SIM_CARD.get());
        simStack.set(ModDataComponents.SIM_DATA.get(), newSim);
        if (heldPhone) {
            held.set(ModDataComponents.PHONE_DATA.get(), phoneData.withSim(simStack));
        } else if (!buyer.addItem(simStack)) {
            buyer.drop(simStack, false);
        }
        return Result.success(existingSim != null
                ? "The tariff has been extended. SIM " + number + ", up to " + newSim.expiresAt() + "."
                : "SIM " + number + " activated. To " + newSim.expiresAt() + ".");
    }

    public static int withdrawCash(ServerPlayer owner, ProviderData provider) {
        int moved = 0;
        List<ItemStack> cashbox = provider.getCashbox();
        for (int i = 0; i < cashbox.size(); i++) {
            ItemStack stack = cashbox.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            moved += stack.getCount();
            if (!owner.addItem(stack.copy())) {
                owner.drop(stack.copy(), false);
            }
            cashbox.set(i, ItemStack.EMPTY);
        }
        if (moved > 0) {
            ProviderSavedData.get(owner.serverLevel()).setDirty();
        }
        return moved;
    }
}
