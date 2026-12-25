package com.createtelecom.item;

import com.createtelecom.entity.CableSpanEntity;
import com.createtelecom.telecom.CableSpanService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Cable item with stretch mode: right-click a block, walk away, right-click
 * another block. Shift+right-click keeps the legacy block-cable placement.
 */
public class CableItem extends BlockItem {
    private final CableSpanEntity.Kind kind;

    public CableItem(Block block, Properties properties, CableSpanEntity.Kind kind) {
        super(block, properties);
        this.kind = kind;
    }

    public CableSpanEntity.Kind kind() {
        return kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            return super.useOn(context);
        }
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
                "Right-click a block, then right-click another block to stretch a sagging cable.")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Shift+right-click places a regular cable block.")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
