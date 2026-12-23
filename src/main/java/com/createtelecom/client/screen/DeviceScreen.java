package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.DeviceActionPayload;
import com.createtelecom.network.TelecomPayloads.DeviceButtonLine;
import com.createtelecom.network.TelecomPayloads.DeviceScreenPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Generic screen for the server, transceiver, router and home computer. */
public class DeviceScreen extends Screen {
    private final DeviceScreenPayload data;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;
    private int buttonTop;

    public DeviceScreen(DeviceScreenPayload data) {
        super(Component.literal(data.title()));
        this.data = data;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(360, this.width - 16);
        left = (this.width - panelWidth) / 2;
        List<DeviceButtonLine> buttons = data.buttons();
        int totalButtons = buttons.size() + 1; // + client-side Close button
        int rows = (totalButtons + 1) / 2;
        int contentHeight = 16 + data.lines().size() * 11 + 14 + rows * 24;
        top = Math.max(2, (this.height - contentHeight) / 2);
        buttonTop = top + 16 + data.lines().size() * 11 + 14;

        int buttonWidth = (panelWidth - 4) / 2;
        for (int i = 0; i < buttons.size(); i++) {
            DeviceButtonLine line = buttons.get(i);
            Button widget = Button.builder(Component.literal(line.label()),
                            b -> sendAction(line.id()))
                    .bounds(left + (i % 2) * (buttonWidth + 4),
                            buttonTop + (i / 2) * 24, buttonWidth, 20)
                    .build();
            widget.active = line.enabled();
            addRenderableWidget(widget);
        }
        int closeIndex = buttons.size();
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(left + (closeIndex % 2) * (buttonWidth + 4),
                        buttonTop + (closeIndex / 2) * 24, buttonWidth, 20)
                .build());
    }

    private void sendAction(String id) {
        PacketDistributor.sendToServer(new DeviceActionPayload(data.pos(), id));
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, data.title(), left, top + 2, 0x55FFFF, true);
        int y = top + 16;
        for (String line : data.lines()) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(line, panelWidth),
                    left, y, 0xE0E0E0, false);
            y += 11;
        }
        if (!notice.isEmpty()) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(notice, panelWidth),
                    left, y + 1, noticeError ? 0xFF5555 : 0x55FF55, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
