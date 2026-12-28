package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.DeviceActionPayload;
import com.createtelecom.network.TelecomPayloads.DeviceButtonLine;
import com.createtelecom.network.TelecomPayloads.DeviceScreenPayload;
import com.createtelecom.network.TelecomPayloads.RouterForm;
import com.createtelecom.network.TelecomPayloads.RouterSettingsSavePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Generic screen for the transceiver, router and home computer. Routers also expose a Wi-Fi form. */
public class DeviceScreen extends Screen {
    private final DeviceScreenPayload data;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;
    private int buttonTop;
    private int formTop;
    private EditBox ssidBox;
    private EditBox passwordBox;
    private EditBox radiusBox;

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
        RouterForm form = data.routerForm();
        int gap = form != null ? 10 : 14;
        int formHeight = form != null ? 92 : 0;
        int contentHeight = 16 + data.lines().size() * 11 + gap + formHeight + rows * 24;
        top = Math.max(2, (this.height - contentHeight) / 2);
        formTop = top + 16 + data.lines().size() * 11 + gap;
        buttonTop = formTop + formHeight;

        ssidBox = null;
        passwordBox = null;
        radiusBox = null;
        if (form != null) {
            int fieldX = left + 124;
            int fieldWidth = Math.max(60, panelWidth - 128);
            ssidBox = new EditBox(this.font, fieldX, formTop, fieldWidth, 16,
                    Component.literal("Network name"));
            ssidBox.setMaxLength(32);
            ssidBox.setValue(form.ssid());
            addRenderableWidget(ssidBox);

            passwordBox = new EditBox(this.font, fieldX, formTop + 22, fieldWidth, 16,
                    Component.literal("Password"));
            passwordBox.setMaxLength(32);
            passwordBox.setValue(form.password());
            passwordBox.setHint(Component.literal("empty = open network"));
            addRenderableWidget(passwordBox);

            radiusBox = new EditBox(this.font, fieldX, formTop + 44, 50, 16,
                    Component.literal("Radius"));
            radiusBox.setMaxLength(3);
            radiusBox.setFilter(value -> value.isEmpty() || value.matches("[0-9]{1,3}"));
            radiusBox.setValue(Integer.toString(form.radius()));
            addRenderableWidget(radiusBox);

            addRenderableWidget(Button.builder(Component.literal("Save Wi-Fi settings"),
                            b -> saveRouterForm())
                    .bounds(left, formTop + 66, panelWidth, 20).build());
        }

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
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(left + (closeIndex % 2) * (buttonWidth + 4),
                        buttonTop + (closeIndex / 2) * 24, buttonWidth, 20)
                .build());
    }

    private void sendAction(String id) {
        PacketDistributor.sendToServer(new DeviceActionPayload(data.pos(), id));
    }

    private void saveRouterForm() {
        if (ssidBox == null || passwordBox == null || radiusBox == null) {
            return;
        }
        String ssid = ssidBox.getValue().trim();
        if (ssid.isEmpty()) {
            notice = "The Wi-Fi network name cannot be empty.";
            noticeError = true;
            return;
        }
        int radius;
        try {
            radius = Integer.parseInt(radiusBox.getValue().trim());
        } catch (NumberFormatException e) {
            radius = 0;
        }
        if (radius < 1 || radius > 256) {
            notice = "Wi-Fi radius must be between 1 and 256 blocks.";
            noticeError = true;
            return;
        }
        notice = "Saving Wi-Fi settings...";
        noticeError = false;
        PacketDistributor.sendToServer(new RouterSettingsSavePayload(
                data.pos(), ssid, passwordBox.getValue().trim(), radius));
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (data.routerForm() != null && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            saveRouterForm();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
        if (data.routerForm() != null) {
            graphics.drawString(this.font, "Network name", left + 2, formTop + 4, 0xE0E0E0, false);
            graphics.drawString(this.font, "Password", left + 2, formTop + 26, 0xE0E0E0, false);
            graphics.drawString(this.font, "Radius (blocks)", left + 2, formTop + 48, 0xE0E0E0, false);
            String range = data.routerForm().radius() + " blocks now";
            graphics.drawString(this.font, range, left + 178, formTop + 48, 0x909090, false);
        }
        if (!notice.isEmpty()) {
            int ny = data.routerForm() != null ? buttonTop + ((data.buttons().size() + 2) / 2) * 24 + 2
                    : y + 1;
            graphics.drawString(this.font, this.font.plainSubstrByWidth(notice, panelWidth),
                    left, ny, noticeError ? 0xFF5555 : 0x55FF55, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
