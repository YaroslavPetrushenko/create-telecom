package com.createtelecom.telecom;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.ServerChatEvent;

import java.util.Set;

/**
 * Vanilla player-to-player communication is completely disabled. System
 * notifications and the phone UI are not affected; console/operator commands
 * from the server console remain available for administration.
 */
public final class ChatLock {
    private static final Set<String> BLOCKED_COMMANDS = Set.of(
            "msg", "tell", "w", "me", "say", "teammsg", "tm", "tellraw");

    private ChatLock() {
    }

    public static void onServerChat(ServerChatEvent event) {
        event.setCanceled(true);
        event.getPlayer().displayClientMessage(
                Component.translatable("message.createtelecom.chat_disabled"), true);
    }

    public static void onCommand(CommandEvent event) {
        ParseResults<CommandSourceStack> parse = event.getParseResults();
        if (parse.getContext().getNodes().isEmpty()) {
            return;
        }
        boolean blocked = false;
        for (var node : parse.getContext().getNodes()) {
            if (BLOCKED_COMMANDS.contains(node.getNode().getName())) {
                blocked = true;
                break;
            }
        }
        if (!blocked) {
            return;
        }
        if (parse.getContext().getSource().getEntity() instanceof ServerPlayer player) {
            event.setCanceled(true);
            player.displayClientMessage(
                    Component.translatable("message.createtelecom.chat_disabled"), true);
        }
    }
}
