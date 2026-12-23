package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.ProviderStaffActionPayload;
import com.createtelecom.network.TelecomPayloads.ProviderStaffPayload;
import com.createtelecom.network.TelecomPayloads.StaffLine;
import com.createtelecom.network.TelecomPayloads.TerminalActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Owner-only list for appointing provider staff (managers). */
public class ProviderStaffScreen extends Screen {
    private static final int MAX_MANAGERS = 2;
    private static final int MAX_CANDIDATES = 3;

    private final ProviderStaffPayload data;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;

    public ProviderStaffScreen(ProviderStaffPayload data) {
        super(Component.literal("Сотрудники провайдера"));
        this.data = data;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(360, this.width - 16);
        left = (this.width - panelWidth) / 2;
        top = Math.max(2, (this.height - 208) / 2);

        List<StaffLine> staff = data.staff();
        List<StaffLine> managers = staff.stream().filter(line -> !line.owner()).toList();
        int shownManagers = Math.min(managers.size(), MAX_MANAGERS);
        for (int i = 0; i < shownManagers; i++) {
            StaffLine manager = managers.get(i);
            addRenderableWidget(Button.builder(Component.literal("Убрать: " + manager.name()),
                            b -> sendAction("remove", manager.id()))
                    .bounds(left, top + 40 + i * 22, panelWidth, 20).build());
        }

        List<StaffLine> candidates = data.candidates();
        int shownCandidates = Math.min(candidates.size(), MAX_CANDIDATES);
        for (int i = 0; i < shownCandidates; i++) {
            StaffLine candidate = candidates.get(i);
            addRenderableWidget(Button.builder(Component.literal("Назначить: " + candidate.name()),
                            b -> sendAction("add", candidate.id()))
                    .bounds(left, top + 98 + i * 22, panelWidth, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Назад к терминалу"),
                        b -> backToTerminal())
                .bounds(left, top + 180, panelWidth, 20).build());
    }

    private void sendAction(String action, String targetId) {
        PacketDistributor.sendToServer(new ProviderStaffActionPayload(
                data.terminalPos(), action, targetId));
    }

    private void backToTerminal() {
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
        graphics.drawString(this.font, "СОТРУДНИКИ | " + data.providerName(), left, top + 2,
                0x55FFFF, true);
        StaffLine owner = data.staff().stream().filter(StaffLine::owner).findFirst().orElse(null);
        graphics.drawString(this.font, "Владелец: " + (owner == null ? "?" : owner.name()),
                left, top + 16, 0xFFFFFF, false);
        graphics.drawString(this.font, "Сотрудники (могут управлять сетью и роутерами):",
                left, top + 28, 0xDDDDDD, false);
        List<StaffLine> managers = data.staff().stream().filter(line -> !line.owner()).toList();
        if (managers.isEmpty()) {
            graphics.drawString(this.font, "Сотрудников пока нет.", left, top + 40, 0xAAAAAA, false);
        } else if (managers.size() > MAX_MANAGERS) {
            graphics.drawString(this.font, "+ ещё " + (managers.size() - MAX_MANAGERS),
                    left, top + 84, 0xAAAAAA, false);
        }
        if (managers.isEmpty() || managers.size() <= MAX_MANAGERS) {
            graphics.drawString(this.font, "Назначить игрока (он должен быть в сети):",
                    left, top + 86, 0xDDDDDD, false);
        } else {
            graphics.drawString(this.font, "Назначить игрока (он должен быть в сети):",
                    left, top + 86, 0xDDDDDD, false);
        }
        if (data.candidates().isEmpty()) {
            graphics.drawString(this.font, "Свободных игроков онлайн нет.", left, top + 98,
                    0xAAAAAA, false);
        } else if (data.candidates().size() > MAX_CANDIDATES) {
            graphics.drawString(this.font, "+ ещё " + (data.candidates().size() - MAX_CANDIDATES),
                    left, top + 164, 0xAAAAAA, false);
        }
        if (!notice.isEmpty()) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(notice, panelWidth),
                    left, top + 168, noticeError ? 0xFF5555 : 0x55FF55, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
