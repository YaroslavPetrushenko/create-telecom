package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.ProviderRenamePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Small dialog for choosing the provider's own name. */
public class ProviderRenameScreen extends Screen {
    private final BlockPos terminalPos;
    private final String currentName;
    private EditBox nameBox;
    private String notice = "";
    private boolean error;
    private int left;
    private int top;
    private int panelWidth;

    public ProviderRenameScreen(BlockPos terminalPos, String currentName) {
        super(Component.literal("Rename provider"));
        this.terminalPos = terminalPos;
        this.currentName = currentName == null ? "" : currentName;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(300, this.width - 16);
        left = (this.width - panelWidth) / 2;
        top = Math.max(10, (this.height - 116) / 2);
        nameBox = new EditBox(this.font, left + 10, top + 34, panelWidth - 20, 18,
                Component.literal("Provider name"));
        nameBox.setMaxLength(32);
        nameBox.setValue(currentName);
        nameBox.setHint(Component.literal("Provider name"));
        addRenderableWidget(nameBox);
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
                .bounds(left + 10, top + 62, (panelWidth - 24) / 2, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(left + 14 + (panelWidth - 24) / 2, top + 62, (panelWidth - 24) / 2, 20).build());
        setInitialFocus(nameBox);
    }

    private void save() {
        String cleaned = nameBox.getValue().replaceAll("[\\p{Cntrl}]", " ").trim();
        if (cleaned.isEmpty() || cleaned.length() > 32) {
            notice = "Name must be 1 to 32 characters.";
            error = true;
            return;
        }
        PacketDistributor.sendToServer(new ProviderRenamePayload(terminalPos, cleaned));
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Own background is drawn in render(); keep widgets above the panel.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xA0000000, 0xC0000000);
        PhoneScreen.roundRect(graphics, left, top, panelWidth, 94, 8, 0xF21A1D22);
        PhoneScreen.roundRect(graphics, left, top, panelWidth, 1, 1, 0xFFCEA05A);
        graphics.drawString(this.font, "RENAME PROVIDER", left + 10, top + 8, 0xFFCEA05A, true);
        graphics.drawString(this.font, "Choose the name shown to customers and staff.",
                left + 10, top + 21, 0xFFC8CDD4, false);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!notice.isEmpty()) {
            graphics.drawString(this.font, notice, left + 10, top + 86,
                    error ? 0xFFFF7777 : 0xFF77FF88, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
