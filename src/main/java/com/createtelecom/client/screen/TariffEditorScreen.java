package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.TariffEditorSavePayload;
import com.createtelecom.network.TelecomPayloads.TerminalActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Convenient tariff editor: click a price item directly in the inventory,
 * enter name/days/amount, choose mobile or home type.
 */
public class TariffEditorScreen extends Screen {
    private static final int GRID_COLUMNS = 9;
    private static final int GRID_ROWS = 4;
    private static final int CELL = 18;

    private final BlockPos terminalPos;
    private final String providerName;
    private final String offerId;
    private final String initialName;
    private final int initialDays;
    private final int initialPriceCount;
    private final String existingPriceLabel;
    private EditBox nameBox;
    private EditBox daysBox;
    private EditBox qtyBox;
    private Button typeButton;
    private int selectedSlot = -1;
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;
    private int gridX;
    private int gridY;

    public TariffEditorScreen(BlockPos terminalPos, String providerName) {
        this(terminalPos, providerName, "", "Rate", 30, 1, "");
    }

    public TariffEditorScreen(BlockPos terminalPos, String providerName, String offerId,
                              String initialName, int initialDays, int initialPriceCount,
                              String existingPriceLabel) {
        super(Component.literal("New tariff"));
        this.terminalPos = terminalPos;
        this.providerName = providerName;
        this.offerId = offerId == null ? "" : offerId;
        this.initialName = initialName == null || initialName.isBlank() ? "Rate" : initialName;
        this.initialDays = Math.max(1, initialDays);
        this.initialPriceCount = Math.max(1, initialPriceCount);
        this.existingPriceLabel = existingPriceLabel == null ? "" : existingPriceLabel;
    }

    private boolean editing() {
        return !offerId.isEmpty();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(360, this.width - 16);
        left = (this.width - panelWidth) / 2;
        top = Math.max(2, (this.height - 198) / 2);
        gridX = left + (panelWidth - GRID_COLUMNS * CELL) / 2;
        gridY = top + 74;

        nameBox = new EditBox(this.font, left, top + 18, panelWidth, 18,
                Component.literal("Tariff name"));
        nameBox.setMaxLength(40);
        nameBox.setValue(initialName);
        addRenderableWidget(nameBox);

        daysBox = new EditBox(this.font, left, top + 40, 68, 18, Component.literal("Days"));
        daysBox.setMaxLength(4);
        daysBox.setHint(Component.literal("Days (30)"));
        if (editing()) {
            daysBox.setValue(Integer.toString(initialDays));
        }
        addRenderableWidget(daysBox);

        qtyBox = new EditBox(this.font, left + 74, top + 40, 68, 18, Component.literal("Quantity"));
        qtyBox.setMaxLength(2);
        qtyBox.setHint(Component.literal("Qty (1)"));
        if (editing()) {
            qtyBox.setValue(Integer.toString(initialPriceCount));
        }
        addRenderableWidget(qtyBox);

        typeButton = Button.builder(Component.literal("Type: mobile"), b -> {
                })
                .bounds(left + 148, top + 40, panelWidth - 148, 18).build();
        typeButton.active = false;
        addRenderableWidget(typeButton);

        int buttonWidth = (panelWidth - 4) / 2;
        addRenderableWidget(Button.builder(Component.literal(editing() ? "Save changes" : "Create a tariff"),
                        b -> save())
                .bounds(left, top + 164, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> cancel())
                .bounds(left + buttonWidth + 4, top + 164, buttonWidth, 20).build());
    }

    private void save() {
        if (selectedSlot < 0 && !editing()) {
            setNotice("Click on the price item in the inventory below.", true);
            return;
        }
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        if (selectedSlot >= 0) {
            List<ItemStack> items = this.minecraft.player.getInventory().items;
            if (selectedSlot >= items.size() || items.get(selectedSlot).isEmpty()) {
                setNotice("The selected item has disappeared from inventory.", true);
                return;
            }
        }
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) {
            setNotice("Enter the name of the tariff.", true);
            return;
        }
        int days;
        int count;
        try {
            days = daysBox.getValue().isBlank() ? 30 : Integer.parseInt(daysBox.getValue().trim());
            count = qtyBox.getValue().isBlank() ? 1 : Integer.parseInt(qtyBox.getValue().trim());
        } catch (NumberFormatException e) {
            setNotice("The due date and quantity must be numbers.", true);
            return;
        }
        if (days < 1 || days > 3650) {
            setNotice("Duration: from 1 to 3650 days.", true);
            return;
        }
        if (count < 1 || count > 64) {
            setNotice("Quantity: from 1 to 64.", true);
            return;
        }
        PacketDistributor.sendToServer(new TariffEditorSavePayload(terminalPos, selectedSlot,
                name, "MOBILE", days, count, offerId));
    }

    private void cancel() {
        PacketDistributor.sendToServer(new TerminalActionPayload(terminalPos, "refresh", ""));
        this.onClose();
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.player != null) {
            int col = (int) ((mouseX - gridX) / CELL);
            int row = (int) ((mouseY - gridY) / CELL);
            if (col >= 0 && col < GRID_COLUMNS && row >= 0 && row < GRID_ROWS) {
                int index = row * GRID_COLUMNS + col;
                List<ItemStack> items = this.minecraft.player.getInventory().items;
                if (index < items.size() && !items.get(index).isEmpty()) {
                    selectedSlot = index;
                    setNotice("Selected item-price: " + items.get(index).getHoverName().getString(), false);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, (editing() ? "EDIT TARIFF | " : "NEW TARIFF | ") + providerName,
                left, top + 2, 0x55FFFF, true);
        graphics.drawString(this.font, editing()
                        ? "Click a new item-price or leave the current price unchanged:"
                        : "Click the item-price in the inventory below:", left, top + 62,
                0xDDDDDD, false);

        if (this.minecraft != null && this.minecraft.player != null) {
            List<ItemStack> items = this.minecraft.player.getInventory().items;
            int total = GRID_COLUMNS * GRID_ROWS;
            for (int i = 0; i < total; i++) {
                int col = i % GRID_COLUMNS;
                int row = i / GRID_COLUMNS;
                int x = gridX + col * CELL;
                int y = gridY + row * CELL;
                if (i == selectedSlot) {
                    graphics.fill(x, y, x + 16, y + 16, 0x8855FF55);
                }
                if (i < items.size() && !items.get(i).isEmpty()) {
                    graphics.renderItem(items.get(i), x, y);
                    graphics.renderItemDecorations(this.font, items.get(i), x, y);
                }
            }
            graphics.drawString(this.font, selectedInfo(items), left, top + 149, 0xFFFFFF, false);
        }
        if (!notice.isEmpty()) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(notice, panelWidth),
                    left, top + 186, noticeError ? 0xFF5555 : 0x55FF55, false);
        }
    }

    private String selectedInfo(List<ItemStack> items) {
        if (selectedSlot < 0 || selectedSlot >= items.size() || items.get(selectedSlot).isEmpty()) {
            return editing() ? "Price: keep current (" + existingPriceLabel + ")" : "Price: item not selected";
        }
        String count = qtyBox == null || qtyBox.getValue().isBlank() ? "1" : qtyBox.getValue();
        return "Price: " + count + " × " + items.get(selectedSlot).getHoverName().getString();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
