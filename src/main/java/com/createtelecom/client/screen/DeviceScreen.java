package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.DeviceActionPayload;
import com.createtelecom.network.TelecomPayloads.DeviceButtonLine;
import com.createtelecom.network.TelecomPayloads.DeviceScreenPayload;
import com.createtelecom.network.TelecomPayloads.RouterForm;
import com.createtelecom.network.TelecomPayloads.RouterSettingsSavePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Screens for the transceiver, router and home computer. Content is wrapped
 * and scrolls when it does not fit the window, so no line or button is cut off.
 */
public class DeviceScreen extends Screen {
    private record Placed(AbstractWidget widget, int baseY, boolean textInput) {
    }

    private final DeviceScreenPayload data;
    private final List<Placed> placed = new ArrayList<>();
    private final List<FormattedCharSequence> displayLines = new ArrayList<>();
    private String notice = "";
    private boolean noticeError;
    private int left;
    private int top;
    private int panelWidth;
    private int panelBottom;
    private int lineBaseY;
    private int formBaseY;
    private int buttonBaseY;
    private int totalHeight;
    private double scroll;
    private double minScroll;
    private EditBox ssidBox;
    private EditBox passwordBox;
    private EditBox radiusBox;

    public DeviceScreen(DeviceScreenPayload data) {
        super(Component.literal(data.title()));
        this.data = data;
    }

    private boolean isComputer() {
        return "computer".equals(data.kind());
    }

    private boolean isRouter() {
        return data.routerForm() != null || "router".equals(data.kind());
    }

    @Override
    protected void init() {
        panelWidth = Math.min(340, this.width - 12);
        left = (this.width - panelWidth) / 2;
        placed.clear();
        ssidBox = null;
        passwordBox = null;
        radiusBox = null;

        displayLines.clear();
        int textWidth = Math.max(60, panelWidth - 16);
        for (String line : data.lines()) {
            displayLines.addAll(this.font.split(Component.literal(line == null ? "" : line), textWidth));
        }
        RouterForm form = data.routerForm();
        boolean singleColumn = isRouter() || panelWidth < 270;
        int columns = singleColumn ? 1 : 2;
        int totalButtons = data.buttons().size() + 1; // + Close
        int rows = (totalButtons + columns - 1) / columns;
        int formHeight = form != null ? 80 : 0;
        int formGap = form != null ? 8 : 2;
        int linesHeight = displayLines.size() * 10;
        int buttonsHeight = rows * 22;
        totalHeight = 8 + 14 + linesHeight + formGap + formHeight + 4 + buttonsHeight + 26;

        top = totalHeight <= this.height - 4 ? Math.max(4, (this.height - totalHeight) / 2) : 4;
        minScroll = Math.min(0, (this.height - 4) - (top + totalHeight));
        scroll = Math.max(minScroll, Math.min(0, scroll));
        panelBottom = Math.min(this.height - 3, top + totalHeight);

        lineBaseY = top + 22;
        formBaseY = lineBaseY + linesHeight + formGap;
        int formHeightActual = formHeight;
        buttonBaseY = formBaseY + formHeightActual + 4;

        if (form != null && formWidth() >= 40) {
            int fieldX = left + 74;
            int fieldWidth = Math.max(40, panelWidth - 82);
            ssidBox = new EditBox(this.font, fieldX, formBaseY, fieldWidth, 16,
                    Component.literal("Network name"));
            ssidBox.setMaxLength(32);
            ssidBox.setValue(form.ssid());
            ssidBox.setHint(Component.literal("Wi-Fi name"));
            placeInput(ssidBox, formBaseY);

            passwordBox = new EditBox(this.font, fieldX, formBaseY + 20, fieldWidth, 16,
                    Component.literal("Password"));
            passwordBox.setMaxLength(32);
            passwordBox.setValue(form.password());
            passwordBox.setHint(Component.literal("empty = open network"));
            placeInput(passwordBox, formBaseY + 20);

            radiusBox = new EditBox(this.font, fieldX, formBaseY + 40, 46, 16,
                    Component.literal("Radius"));
            radiusBox.setMaxLength(3);
            radiusBox.setFilter(value -> value.isEmpty() || value.matches("[0-9]{1,3}"));
            radiusBox.setValue(Integer.toString(form.radius()));
            placeInput(radiusBox, formBaseY + 40);

            Button save = Button.builder(Component.literal("Save Wi-Fi settings"), b -> saveRouterForm())
                    .bounds(left + 6, formBaseY + 60, panelWidth - 12, 18).build();
            addRenderableWidget(save);
            placed.add(new Placed(save, formBaseY + 60, false));
        }

        int colWidth = (panelWidth - 8 - (columns - 1) * 4) / columns;
        for (int i = 0; i < data.buttons().size(); i++) {
            DeviceButtonLine line = data.buttons().get(i);
            int col = i % columns;
            int row = i / columns;
            int baseY = buttonBaseY + row * 22;
            Button widget = Button.builder(Component.literal(shortLabel(line.label())),
                            b -> sendAction(line.id()))
                    .bounds(left + 4 + col * (colWidth + 4), baseY, colWidth, 19)
                    .build();
            widget.active = line.enabled();
            addRenderableWidget(widget);
            placed.add(new Placed(widget, baseY, false));
        }
        int closeIndex = data.buttons().size();
        int closeBaseY = buttonBaseY + (closeIndex / columns) * 22;
        Button close = Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(left + 4 + (closeIndex % columns) * (colWidth + 4), closeBaseY, colWidth, 19)
                .build();
        addRenderableWidget(close);
        placed.add(new Placed(close, closeBaseY, false));
        updateWidgetPositions();
    }

    private int formWidth() {
        return panelWidth - 82;
    }

    private String shortLabel(String label) {
        if (label == null) {
            return "";
        }
        if (label.startsWith("Remove co-owner: ")) {
            return "Remove co-owner " + label.substring("Remove co-owner: ".length());
        }
        if (label.startsWith("Make co-owner: ")) {
            return "Make co-owner " + label.substring("Make co-owner: ".length());
        }
        return label;
    }

    private void placeInput(AbstractWidget widget, int baseY) {
        addRenderableWidget(widget);
        placed.add(new Placed(widget, baseY, true));
    }

    private void updateWidgetPositions() {
        int scrolled = (int) Math.floor(scroll);
        int bottomLimit = this.height - 24;
        for (Placed item : placed) {
            int y = item.baseY() + scrolled;
            item.widget().setY(y);
            item.widget().visible = y >= 1 && y + 16 <= bottomLimit;
        }
        if (ssidBox != null) {
            ssidBox.setEditable(ssidBox.visible);
        }
        if (passwordBox != null) {
            passwordBox.setEditable(passwordBox.visible);
        }
        if (radiusBox != null) {
            radiusBox.setEditable(radiusBox.visible);
        }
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (minScroll < 0) {
            double next = Math.max(minScroll, Math.min(0, scroll + scrollY * 20.0D));
            if (next != scroll) {
                scroll = next;
                updateWidgetPositions();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** This screen paints its own desktop/device background before widgets. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // No-op: super.render() must not paint the default Minecraft overlay
        // on top of the custom panel and text drawn below.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean computer = isComputer();
        if (computer) {
            graphics.fillGradient(0, 0, this.width, this.height, 0xFF07110D, 0xFF000000);
        } else {
            graphics.fillGradient(0, 0, this.width, this.height, 0xFF111418, 0xFF000000);
        }

        int panelHeight = panelBottom - top;
        if (computer) {
            PhoneScreen.roundRect(graphics, left, top, panelWidth, panelHeight, 6, 0xF20B1813);
            PhoneScreen.roundRect(graphics, left + 2, top + 2, panelWidth - 4, 1, 0, 0xFF39FF6A);
        } else {
            PhoneScreen.roundRect(graphics, left, top, panelWidth, panelHeight, 8, 0xF21A1D22);
            PhoneScreen.roundRect(graphics, left + 2, top + 2, panelWidth - 4, 1, 0, 0xFFCEA05A);
        }

        int scrolled = (int) Math.floor(scroll);
        int titleColor = computer ? 0xFF39FF6A : 0xFFCEA05A;
        String title = computer ? "> " + data.title() : data.title();
        graphics.drawString(this.font, this.font.plainSubstrByWidth(title, panelWidth - 16),
                left + 8, top + 6, titleColor, true);

        int lineTop = lineBaseY + scrolled;
        int linesBottom = lineTop + displayLines.size() * 10;
        for (int i = 0; i < displayLines.size(); i++) {
            int y = lineTop + i * 10;
            if (y < top - 10 || y > this.height) {
                continue;
            }
            FormattedCharSequence seq = displayLines.get(i);
            int color = computer ? 0xFFB8F5C8 : 0xFFE0E0E0;
            graphics.drawString(this.font, seq, left + 8, y, color, false);
        }
        if (computer) {
            // Draw a thin traffic bar under a "Loading:" line when present.
            for (int i = 0; i < data.lines().size(); i++) {
                String raw = data.lines().get(i);
                if (raw.startsWith("Loading:")) {
                    int percent = parsePercent(raw);
                    if (percent >= 0) {
                        // locate the wrapped line containing Loading: (first matching)
                        int y = lineTop;
                        int barY = y + displayLines.size() * 10 + 1;
                        int barW = panelWidth - 16;
                        PhoneScreen.roundRect(graphics, left + 8, barY, barW, 4, 2, 0xFF1E3A2A);
                        PhoneScreen.roundRect(graphics, left + 8, barY,
                                Math.max(2, barW * Math.max(0, Math.min(100, percent)) / 100), 4, 2, 0xFF39FF6A);
                    }
                    break;
                }
            }
        }

        RouterForm form = data.routerForm();
        if (form != null) {
            int formTop = formBaseY + scrolled;
            if (formTop >= top - 50 && formTop <= this.height) {
                graphics.drawString(this.font, "Name", left + 8, formTop + 4, 0xFFC8CDD4, false);
                graphics.drawString(this.font, "Password", left + 8, formTop + 24, 0xFFC8CDD4, false);
                graphics.drawString(this.font, "Radius", left + 8, formTop + 44, 0xFFC8CDD4, false);
                graphics.drawString(this.font, "blocks", left + 124, formTop + 44, 0xFF9E6947, false);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        if (minScroll < 0) {
            int trackX = left + panelWidth - 3;
            int trackY = top + 16;
            int trackH = Math.max(10, panelHeight - 34);
            PhoneScreen.roundRect(graphics, trackX, trackY, 2, trackH, 1, 0x33FFFFFF);
            int thumbH = Math.max(12, (int) (trackH * Math.min(1.0D, (this.height - 24) / (double) (totalHeight + 20))));
            double ratio = minScroll == 0 ? 0 : scroll / minScroll;
            int thumbY = trackY + (int) ((trackH - thumbH) * ratio);
            PhoneScreen.roundRect(graphics, trackX, thumbY, 2, thumbH, 1, 0xFFCEA05A);
        }

        if (!notice.isEmpty()) {
            List<FormattedCharSequence> noticeLines = this.font.split(Component.literal(notice), panelWidth - 12);
            if (noticeLines.size() > 2) {
                noticeLines = noticeLines.subList(0, 2);
            }
            int nh = noticeLines.size() * 10 + 4;
            int ny = this.height - nh - 2;
            PhoneScreen.roundRect(graphics, left, ny, panelWidth, nh, 4, 0xF214181C);
            int ty = ny + 3;
            for (FormattedCharSequence line : noticeLines) {
                graphics.drawString(this.font, line, left + 6, ty,
                        noticeError ? 0xFFFF8070 : 0xFF88FF99, false);
                ty += 10;
            }
        }
    }

    private static int parsePercent(String line) {
        int index = line.indexOf('%');
        if (index <= 0) {
            return -1;
        }
        int start = index - 1;
        while (start >= 0 && Character.isDigit(line.charAt(start))) {
            start--;
        }
        try {
            return Integer.parseInt(line.substring(start + 1, index));
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
