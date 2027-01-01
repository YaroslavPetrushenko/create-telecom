package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.OfferLine;
import com.createtelecom.network.TelecomPayloads.TerminalActionPayload;
import com.createtelecom.network.TelecomPayloads.TerminalScreenPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;

/** Provider terminal: network summary, public offers, cash withdrawal. */
public class TerminalScreen extends Screen {
    private static final int MAX_VISIBLE_OFFERS = 4;

    private final TerminalScreenPayload data;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;

    public TerminalScreen(TerminalScreenPayload data) {
        super(Component.literal("Provider terminal"));
        this.data = data;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(360, this.width - 16);
        left = (this.width - panelWidth) / 2;
        top = Math.max(2, (this.height - 238) / 2);

        if (data.hasProvider()) {
            List<OfferLine> offers = data.offers();
            int shown = Math.min(offers.size(), MAX_VISIBLE_OFFERS);
            for (int i = 0; i < shown; i++) {
                OfferLine offer = offers.get(i);
                String type = "HOME".equals(offer.type()) ? "[house] " : "[mob] ";
                String label = type + offer.name() + " — " + offer.priceText()
                        + " / " + offer.days() + " days";
                int buyWidth = data.canManage() ? panelWidth - 48 : panelWidth;
                addRenderableWidget(Button.builder(Component.literal(label), b -> sendAction("buy", offer.id()))
                        .bounds(left, top + 82 + i * 22, buyWidth, 20).build());
                if (data.canManage()) {
                    addRenderableWidget(Button.builder(Component.literal("E"),
                                    b -> sendAction("edit_tariff", offer.id()))
                            .bounds(left + panelWidth - 46, top + 82 + i * 22, 22, 20).build());
                    addRenderableWidget(Button.builder(Component.literal("X"),
                                    b -> sendAction("delete_tariff", offer.id()))
                            .bounds(left + panelWidth - 22, top + 82 + i * 22, 22, 20).build());
                }
            }

            if (data.canManage()) {
                int createWidth = data.isOwner() ? (panelWidth - 4) / 2 : panelWidth;
                addRenderableWidget(Button.builder(Component.literal("Create tariff..."),
                                b -> Minecraft.getInstance().setScreen(
                                        new TariffEditorScreen(data.pos(), data.providerName())))
                        .bounds(left, top + 170, createWidth, 20).build());
                if (data.isOwner()) {
                    addRenderableWidget(Button.builder(Component.literal("Employees"),
                                    b -> sendAction("staff", ""))
                            .bounds(left + createWidth + 4, top + 170, createWidth, 20).build());
                }
                int half = (panelWidth - 4) / 2;
                addRenderableWidget(Button.builder(Component.literal("Main tower..."),
                                b -> sendAction("towers", ""))
                        .bounds(left, top + 192, half, 20).build());
                addRenderableWidget(Button.builder(Component.literal("Rename provider"),
                                b -> Minecraft.getInstance().setScreen(
                                        new ProviderRenameScreen(data.pos(), data.providerName())))
                        .bounds(left + half + 4, top + 192, half, 20).build());
            }

            int bottomY = top + 214;
            addRenderableWidget(Button.builder(Component.literal("Update"), b -> sendAction("refresh", ""))
                    .bounds(left, bottomY, 100, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                    .bounds(left + 106, bottomY, 100, 20).build());
            if (data.isOwner()) {
                addRenderableWidget(Button.builder(Component.literal("Pick up the cash register"),
                                b -> sendAction("cash", ""))
                        .bounds(left + 212, bottomY, panelWidth - 212, 20).build());
            }
        } else {
            addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                    .bounds(left + panelWidth / 2 - 50, top + 80, 100, 20).build());
        }
    }

    private void sendAction(String action, String offerId) {
        PacketDistributor.sendToServer(new TerminalActionPayload(data.pos(), action, offerId));
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, "PROVIDER TERMINAL", left, top + 2, 0x55FFFF, true);
        if (!data.hasProvider()) {
            graphics.drawString(this.font, "The terminal is not tied to a provider.", left, top + 20,
                    0xFF8888, false);
            return;
        }

        graphics.drawString(this.font, "Provider: " + data.providerName(), left, top + 15,
                0xFFFFFF, false);
        String network = Component.translatable(data.networkStatusKey()).getString();
        graphics.drawString(this.font, "Net: " + network, left, top + 26,
                data.networkStatusKey().endsWith("online") ? 0x88FF88 : 0xFFDD55, false);
        graphics.drawString(this.font, "Load: "
                        + String.format(Locale.ROOT, "%.1f / %.1f", data.load(), data.capacity())
                        + " | online: " + data.activeUsers()
                        + " | message: " + data.pendingMessages(),
                left, top + 37, data.load() > data.capacity() ? 0xFFAA55 : 0xDDDDDD, false);
        graphics.drawString(this.font, "Servers: " + data.onlineServers() + " / "
                        + data.registeredServers() + " | accidents: " + data.faultyServers()
                        + " | traffic: " + String.format(Locale.ROOT, "%.1f", data.trafficLoad()),
                left, top + 48, data.faultyServers() > 0 ? 0xFF8888 : 0xDDDDDD, false);
        graphics.drawString(this.font, "Cash desk: items " + data.cashboxItems()
                        + " | terminal: " + data.terminalRpm() + " RPM",
                left, top + 59, 0xDDDDDD, false);
        if (!notice.isEmpty()) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(notice, panelWidth),
                    left, top + 70, noticeError ? 0xFF5555 : 0x55FF55, false);
        } else if (data.canManage()) {
            graphics.drawString(this.font, "You control this provider.", left, top + 70,
                    0x88FF88, false);
        }
        if (data.offers().isEmpty()) {
            graphics.drawString(this.font, "The provider does not have tariffs yet.", left, top + 84,
                    0xAAAAAA, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
