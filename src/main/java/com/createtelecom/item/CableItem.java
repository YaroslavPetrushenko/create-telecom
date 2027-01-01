package com.createtelecom.item;

import com.createtelecom.entity.CableSpanEntity;
import com.createtelecom.telecom.CableSpanService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * Cable item: right-click a telecom network block, walk away, right-click a
 * second network block. A single sagging cable span is created between them.
 */
public class CableItem extends Item {
    private final CableSpanEntity.Kind kind;

    public CableItem(Properties properties, CableSpanEntity.Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public CableSpanEntity.Kind kind() {
        return kind;
    }

    /**
     * Cable items act before the clicked block. This keeps the two-click
     * stretch workflow available on blocks which otherwise open a GUI or
     * consume right-clicks (router, transceiver, home computer, …): while a
     * cable is held, right-clicking never opens those GUIs.
     */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (context.getPlayer() instanceof ServerPlayer) {
            CableSpanService.use(context, kind);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (context.getPlayer() instanceof ServerPlayer) {
            CableSpanService.use(context, kind);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.literal(
                "Right-click a telecom network block, then right-click a second one to stretch a sagging cable.")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(
                "Attaches to servers, transceivers, routers, computers, switches and fibre poles.")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(
                kind == CableSpanEntity.Kind.FIBER
                        ? "Fibre carries tower backhaul and home internet."
                        : "Data carries the provider server backbone.")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(
                "Only a Create wrench can cut a stretched cable.")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
