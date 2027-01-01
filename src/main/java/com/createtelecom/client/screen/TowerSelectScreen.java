package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.TerminalActionPayload;
import com.createtelecom.network.TelecomPayloads.TowerLine;
import com.createtelecom.network.TelecomPayloads.TowerListPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Lets a provider manager choose which connected transceiver is the main tower. */
public class TowerSelectScreen extends Screen {
    private static final int MAX_VISIBLE = 8;
    private final TowerListPayload data;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;

    public TowerSelectScreen(TowerListPayload data) {
        super(Component.literal("Main tower"));
        this.data = data;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(360, this.width - 16);
        left = (this.width - panelWidth) / 2;
        List<TowerLine> towers = data.towers();
        int shown = Math.min(towers.size(), MAX_VISIBLE);
        int height = 58 + shown * 24 + 32;
        top = Math.max(4, (this.height - height) / 2);
        for (int i = 0; i < shown; i++) {
            TowerLine tower = towers.get(i);
            Button widget = Button.builder(Component.literal(tower.label()), b -> {
                        PacketDistributor.sendToServer(new TerminalActionPayload(
                                data.terminalPos(), "set_tower", tower.key()));
                    })
                    .bounds(left, top + 36 + i * 24, panelWidth, 20)
                    .build();
            widget.active = !tower.selected();
            addRenderableWidget(widget);
        }
        addRenderableWidget(Button.builder(Component.literal("Back to terminal"), b -> back())
                .bounds(left + panelWidth / 2 - 70, top + 42 + shown * 24, 140, 20).build());
    }

    private void back() {
        PacketDistributor.sendToServer(new TerminalActionPayload(data.terminalPos(), "refresh", ""));
        onClose();
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, "CHOOSE THE MAIN TOWER", left, top + 2, 0x55FFFF, true);
        if (data.towers().isEmpty()) {
            graphics.drawString(this.font,
                    "No connected transceivers found. Wire a transceiver to the provider network first.",
                    left, top + 40, 0xAAAAAA, false);
        } else {
            graphics.drawString(this.font, "Connected transceivers of this provider:", left, top + 20,
                    0xDDDDDD, false);
            if (data.towers().size() > MAX_VISIBLE) {
                graphics.drawString(this.font, "Showing first " + MAX_VISIBLE + " of "
                        + data.towers().size(), left, top + 26 + MAX_VISIBLE * 24, 0xAAAAAA, false);
            }
        }
        if (!notice.isEmpty()) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(notice, panelWidth),
                    left, top + 32 + MAX_VISIBLE * 24 + 8, noticeError ? 0xFF5555 : 0x55FF55, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
