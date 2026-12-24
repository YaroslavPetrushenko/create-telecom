package com.createtelecom.client;

import com.createtelecom.CreateTelecom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-side hint. The vanilla chat screen stays available only as a command
 * input: the server cancels all player chat messages and chat commands.
 */
public final class ClientChatEvents {
    private ClientChatEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientChatEvents::onScreenOpening);
    }

    private static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof ChatScreen)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(
                    Component.literal("Chat is disabled. Entering commands is only through /createtelecom."), true);
        }
    }
}
