package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.PhoneActionPayload;
import com.createtelecom.network.TelecomPayloads.WifiActionPayload;
import com.createtelecom.network.TelecomPayloads.WifiNetworkLine;
import com.createtelecom.network.TelecomPayloads.WifiScanPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Phone Wi-Fi list: all in-range provider routers, their signal and lock state. */
public class WifiScreen extends Screen {
    private static final int MAX_VISIBLE_NETWORKS = 5;

    private final WifiScanPayload data;
    private EditBox passwordBox;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;

    public WifiScreen(WifiScanPayload data) {
        super(Component.literal("Wi-Fi networks"));
        this.data = data;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(360, this.width - 16);
        left = (this.width - panelWidth) / 2;
        top = Math.max(2, (this.height - 198) / 2);

        List<WifiNetworkLine> networks = data.networks();
        int shown = Math.min(networks.size(), MAX_VISIBLE_NETWORKS);
        for (int i = 0; i < shown; i++) {
            WifiNetworkLine network = networks.get(i);
            String label = (network.connected() ? "> " : "") + network.ssid()
                    + "  " + network.signalPercent() + "%"
                    + (network.locked() ? "  [password]" : "  [open]")
                    + (network.connected() ? "  [connected]" : "");
            addRenderableWidget(Button.builder(Component.literal(label),
                            b -> sendAction("connect", network.routerPos()))
                    .bounds(left, top + 28 + i * 22, panelWidth, 20).build());
        }

        passwordBox = new EditBox(this.font, left, top + 142, panelWidth, 18,
                Component.literal("Wi-Fi password"));
        passwordBox.setMaxLength(32);
        passwordBox.setHint(Component.literal("Wi-Fi password (if the network is closed)"));
        addRenderableWidget(passwordBox);

        int bottomY = top + 176;
        addRenderableWidget(Button.builder(Component.literal("Disconnect"),
                        b -> sendAction("disconnect", BlockPos.ZERO))
                .bounds(left, bottomY, 110, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Update"),
                        b -> sendAction("refresh", BlockPos.ZERO))
                .bounds(left + 116, bottomY, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back to phone"),
                        b -> PacketDistributor.sendToServer(
                                new PhoneActionPayload("refresh", "", "")))
                .bounds(left + 222, bottomY, Math.max(60, panelWidth - 222), 20).build());
    }

    private void sendAction(String action, BlockPos routerPos) {
        PacketDistributor.sendToServer(new WifiActionPayload(
                action, routerPos, passwordBox == null ? "" : passwordBox.getValue()));
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, "WI-FI NETWORKS", left, top + 2, 0x55FFFF, true);
        if (data.networks().isEmpty()) {
            graphics.drawString(this.font, "There are no available networks.", left, top + 28, 0xAAAAAA, false);
            graphics.drawString(this.font, "You need an active provider router nearby.", left, top + 40,
                    0xAAAAAA, false);
        }
        if (!notice.isEmpty()) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(notice, panelWidth),
                    left, top + 160, noticeError ? 0xFF5555 : 0x55FF55, false);
        } else if (data.networks().size() > MAX_VISIBLE_NETWORKS) {
            graphics.drawString(this.font, "Shown first " + MAX_VISIBLE_NETWORKS
                    + " from " + data.networks().size() + " networks.", left, top + 160, 0xAAAAAA, false);
        } else {
            graphics.drawString(this.font, "Select a network; enter the password in the field above.", left, top + 160,
                    0xAAAAAA, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
