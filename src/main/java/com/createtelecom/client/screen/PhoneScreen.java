package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.MessageLine;
import com.createtelecom.network.TelecomPayloads.PhoneActionPayload;
import com.createtelecom.network.TelecomPayloads.PhoneScreenPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Phone interface: status, last messages and sending a new message. */
public class PhoneScreen extends Screen {
    private static final int MAX_VISIBLE_MESSAGES = 6;
    private static String lastRecipient = "";

    private final PhoneScreenPayload data;
    private EditBox numberBox;
    private EditBox messageBox;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;

    public PhoneScreen(PhoneScreenPayload data) {
        super(Component.literal("Telephone"));
        this.data = data;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(340, this.width - 16);
        left = (this.width - panelWidth) / 2;
        top = Math.max(2, (this.height - 210) / 2);

        numberBox = new EditBox(this.font, left, top + 146, 120, 18, Component.literal("To whom"));
        numberBox.setMaxLength(20);
        numberBox.setHint(Component.literal("Number"));
        if (!lastRecipient.isEmpty()) {
            numberBox.setValue(lastRecipient);
        }
        addRenderableWidget(numberBox);

        int messageWidth = Math.max(80, panelWidth - 88);
        messageBox = new EditBox(this.font, left, top + 166, messageWidth, 18,
                Component.literal("Message"));
        messageBox.setMaxLength(256);
        messageBox.setHint(Component.literal("Message text"));
        addRenderableWidget(messageBox);

        addRenderableWidget(Button.builder(Component.literal("Send"), b -> sendMessage())
                .bounds(left + panelWidth - 82, top + 166, 82, 18).build());

        int bottomY = top + 190;
        addRenderableWidget(Button.builder(
                        Component.literal(data.hasSim() ? "Remove SIM" : "Insert SIM"),
                        b -> sendAction(data.hasSim() ? "eject" : "insert"))
                .bounds(left, bottomY, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Improve"),
                        b -> sendAction("upgrade"))
                .bounds(left + 100, bottomY, 110, 20).build());
        Button wifiButton = Button.builder(Component.literal("Wi-Fi networks"),
                        b -> sendAction("wifi_scan"))
                .bounds(left + 214, bottomY, Math.max(64, panelWidth - 214), 20).build();
        wifiButton.active = data.hasSim();
        addRenderableWidget(wifiButton);
    }

    private void sendAction(String action) {
        PacketDistributor.sendToServer(new PhoneActionPayload(action, "", ""));
    }

    private void sendMessage() {
        String recipient = numberBox.getValue().trim();
        lastRecipient = recipient;
        PacketDistributor.sendToServer(new PhoneActionPayload("send", recipient, messageBox.getValue()));
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, "TELEPHONE", left, top + 2, 0x55FFFF, true);

        int y = top + 15;
        if (data.hasSim()) {
            graphics.drawString(this.font,
                    "SIM " + data.number() + " | " + data.providerName(),
                    left, y, 0xFFFFFF, false);
            y += 11;
            long days = (data.remainingTicks() + 23999L) / 24000L;
            graphics.drawString(this.font,
                    data.tariffActive()
                            ? "Rate: " + data.tariffName() + " | more~" + days + " days"
                            : "Tariff is not active",
                    left, y, data.tariffActive() ? 0xA0FFA0 : 0xFFAA55, false);
            y += 11;
            graphics.drawString(this.font,
                    data.mobileConnected()
                            ? "Mobile net: " + data.mobileGeneration() + "G, "
                                    + Math.round(data.signalStrength() * 100.0F) + "%"
                            : "Mobile no network",
                    left, y, data.mobileConnected() ? 0xFFFFFF : 0xFF8888, false);
            y += 11;
            graphics.drawString(this.font,
                    data.wifiConnected()
                            ? "Wi-Fi: " + data.wifiProviderName()
                            : "No Wi-Fi",
                    left, y, data.wifiConnected() ? 0xA0FFA0 : 0xAAAAAA, false);
            y += 11;
            graphics.drawString(this.font,
                    "Max. phone generation: " + data.maxGeneration() + "G",
                    left, y, 0xAAAAAA, false);
        } else {
            graphics.drawString(this.font, "No SIM - the phone does not work.", left, y, 0xFF8888, false);
            y += 11;
            graphics.drawString(this.font, "Take the SIM card into inventory and click \"Insert SIM\".",
                    left, y, 0xAAAAAA, false);
        }

        int noticeY = top + 70;
        if (!notice.isEmpty()) {
            String shortened = this.font.plainSubstrByWidth(notice, panelWidth);
            graphics.drawString(this.font, shortened, left, noticeY,
                    noticeError ? 0xFF5555 : 0x55FF55, false);
        }

        drawMessages(graphics);
    }

    private void drawMessages(GuiGraphics graphics) {
        List<MessageLine> messages = data.messages();
        int start = Math.max(0, messages.size() - MAX_VISIBLE_MESSAGES);
        int y = top + 82;
        if (messages.isEmpty()) {
            if (data.hasSim()) {
                graphics.drawString(this.font, "No messages yet.", left, y, 0x888888, false);
            }
            return;
        }
        for (int i = start; i < messages.size(); i++) {
            MessageLine line = messages.get(i);
            String prefix = line.outgoing() ? "> " : "< ";
            String text = prefix + line.otherNumber() + ": " + line.text();
            if (line.outgoing() && !line.delivered()) {
                text += "  [waiting]";
            }
            String shortened = this.font.plainSubstrByWidth(text, panelWidth);
            int color = line.outgoing()
                    ? (line.delivered() ? 0xFFFFFF : 0xFFDD55)
                    : 0x88DDFF;
            graphics.drawString(this.font, shortened, left, y, color, false);
            y += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
