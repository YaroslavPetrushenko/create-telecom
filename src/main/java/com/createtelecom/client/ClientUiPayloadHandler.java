package com.createtelecom.client;

import com.createtelecom.client.screen.PhoneScreen;
import com.createtelecom.client.screen.TerminalScreen;
import com.createtelecom.client.screen.DeviceScreen;
import com.createtelecom.client.screen.WifiScreen;
import com.createtelecom.client.screen.TariffEditorScreen;
import com.createtelecom.client.screen.ProviderStaffScreen;
import com.createtelecom.client.screen.TowerSelectScreen;
import com.createtelecom.network.TelecomPayloads.DeviceScreenPayload;
import com.createtelecom.network.TelecomPayloads.WifiScanPayload;
import com.createtelecom.network.TelecomPayloads.ProviderStaffPayload;
import com.createtelecom.network.TelecomPayloads.PhoneScreenPayload;
import com.createtelecom.network.TelecomPayloads.TerminalScreenPayload;
import com.createtelecom.network.TelecomPayloads.TowerListPayload;
import com.createtelecom.network.TelecomPayloads.TariffEditorOpenPayload;
import com.createtelecom.network.TelecomPayloads.UiNoticePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ClientUiPayloadHandler {
    private ClientUiPayloadHandler() {
    }

    public static void openPhone(PhoneScreenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof PhoneScreen phoneScreen) {
            phoneScreen.updateData(payload);
        } else {
            minecraft.setScreen(new PhoneScreen(payload));
        }
    }

    public static void openTerminal(TerminalScreenPayload payload) {
        Minecraft.getInstance().setScreen(new TerminalScreen(payload));
    }

    public static void openDevice(DeviceScreenPayload payload) {
        Minecraft.getInstance().setScreen(new DeviceScreen(payload));
    }

    public static void openWifi(WifiScanPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof WifiScreen wifiScreen) {
            wifiScreen.updateData(payload);
        } else {
            minecraft.setScreen(new WifiScreen(payload));
        }
    }

    public static void openProviderStaff(ProviderStaffPayload payload) {
        Minecraft.getInstance().setScreen(new ProviderStaffScreen(payload));
    }

    public static void openTowerSelect(TowerListPayload payload) {
        Minecraft.getInstance().setScreen(new TowerSelectScreen(payload));
    }

    public static void openTariffEditor(TariffEditorOpenPayload payload) {
        Minecraft.getInstance().setScreen(new TariffEditorScreen(payload.terminalPos(), payload.providerName(),
                payload.offerId(), payload.name(), payload.days(), payload.priceCount(), payload.priceLabel()));
    }

    public static void notice(UiNoticePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft.screen;
        if (screen instanceof PhoneScreen phoneScreen) {
            phoneScreen.setNotice(payload.message(), payload.error());
        } else if (screen instanceof TerminalScreen terminalScreen) {
            terminalScreen.setNotice(payload.message(), payload.error());
        } else if (screen instanceof DeviceScreen deviceScreen) {
            deviceScreen.setNotice(payload.message(), payload.error());
        } else if (screen instanceof WifiScreen wifiScreen) {
            wifiScreen.setNotice(payload.message(), payload.error());
        } else if (screen instanceof TariffEditorScreen tariffEditorScreen) {
            tariffEditorScreen.setNotice(payload.message(), payload.error());
        } else if (screen instanceof ProviderStaffScreen staffScreen) {
            staffScreen.setNotice(payload.message(), payload.error());
        } else if (screen instanceof TowerSelectScreen towerScreen) {
            towerScreen.setNotice(payload.message(), payload.error());
        } else if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.literal(payload.message())
                    .withStyle(payload.error() ? ChatFormatting.RED : ChatFormatting.GREEN), false);
        }
    }
}
