package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.PhoneActionPayload;
import com.createtelecom.network.TelecomPayloads.WifiActionPayload;
import com.createtelecom.network.TelecomPayloads.WifiNetworkLine;
import com.createtelecom.network.TelecomPayloads.WifiScanPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Wi-Fi scanner inside the same compact, readable smartphone shell. */
public class WifiScreen extends Screen {
    private static final String KEY = "screen.createtelecom.phone.";
    private static final ResourceLocation TEX_WIFI = ResourceLocation.fromNamespaceAndPath(
            "createtelecom", "textures/gui/phone_ui_wifi.png");
    private static final int BG = 0xFF1E2228;
    private static final int ROW_TOP = 36;
    private static final int ROW_STRIDE = 27;
    private static final int ROW_H = 24;
    private static final int MAX_VISIBLE = 4;
    private static final int FIELD_Y = 146;

    private record WifiHotspot(int x, int y, int w, int h, Runnable action) {
        boolean contains(int px, int py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }
    }

    private final PhoneScreen.PhoneField passwordField = new PhoneScreen.PhoneField(
            KEY + "wifi.password_hint", 32, "");
    private final List<WifiHotspot> hotspots = new ArrayList<>();

    private WifiScanPayload data;
    private String notice = "";
    private boolean noticeError;
    private long noticeAt;
    private float uiScale = 1.0F;
    private float originX;
    private float originY;
    private int mouseLocalX = -100;
    private int mouseLocalY = -100;

    public WifiScreen(WifiScanPayload data) {
        super(Component.literal("Wi-Fi"));
        this.data = data;
        this.passwordField.masked = true;
    }

    public void updateData(WifiScanPayload newData) {
        this.data = newData;
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
        this.noticeAt = System.currentTimeMillis();
    }

    private void addHotspot(int x, int y, int w, int h, Runnable action) {
        hotspots.add(new WifiHotspot(x, y, w, h, action));
    }

    private boolean hovered(int x, int y, int w, int h) {
        return mouseLocalX >= x && mouseLocalY >= y && mouseLocalX < x + w && mouseLocalY < y + h;
    }

    private void backToPhone() {
        passwordField.focused = false;
        PacketDistributor.sendToServer(new PhoneActionPayload("refresh", "", ""));
    }

    private void sendAction(String action, BlockPos pos) {
        PacketDistributor.sendToServer(new WifiActionPayload(action, pos, passwordField.value));
    }

    private void tryConnect(WifiNetworkLine network) {
        if (network.locked() && passwordField.value.isEmpty()) {
            passwordField.focused = true;
            notice = PhoneScreen.t("wifi.need_password");
            noticeError = true;
            noticeAt = System.currentTimeMillis();
            return;
        }
        sendAction("connect", network.routerPos());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xFF111418, 0xFF000000);
        uiScale = Math.min(1.0F, Math.min((this.width - 8) / (float) PhoneScreen.FRAME_W,
                (this.height - 8) / (float) PhoneScreen.FRAME_H));
        if (uiScale <= 0.0F) {
            return;
        }
        originX = (this.width - PhoneScreen.FRAME_W * uiScale) / 2.0F;
        originY = (this.height - PhoneScreen.FRAME_H * uiScale) / 2.0F;
        hotspots.clear();

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(originX, originY, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);
        PhoneScreen.drawShell(graphics);
        pose.popPose();

        float screenLeft = originX + PhoneScreen.SCR_X * uiScale;
        float screenTop = originY + PhoneScreen.SCR_Y * uiScale;
        pose.pushPose();
        pose.translate(screenLeft, screenTop, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);
        mouseLocalX = (int) Math.floor((mouseX - screenLeft) / uiScale);
        mouseLocalY = (int) Math.floor((mouseY - screenTop) / uiScale);
        PhoneScreen.roundRect(graphics, 0, 0, PhoneScreen.SCR_W, PhoneScreen.SCR_H, 16, BG);
        drawWifi(graphics);
        PhoneScreen.drawGestureBar(graphics);
        PhoneScreen.drawToast(graphics, this.font, notice, noticeError, noticeAt);
        pose.popPose();
    }

    private void drawWifi(GuiGraphics graphics) {
        PhoneScreen.drawStatusBar(graphics, this.font, 0, true);
        boolean backHover = hovered(3, 16, 24, 18);
        if (backHover) {
            PhoneScreen.roundRect(graphics, 3, 16, 24, 18, 6, 0x33FFEB8C);
        }
        graphics.blit(PhoneScreen.TEX_BACK, 8, 19, 11, 11, 0.0F, 0.0F, 48, 48, 48, 48);
        graphics.drawString(this.font, fit(this.font, PhoneScreen.t("btn.wifi"), 170), 28, 20,
                PhoneScreen.WHITE, true);
        addHotspot(1, 15, 28, 20, this::backToPhone);

        List<WifiNetworkLine> networks = data.networks();
        int shown = Math.min(networks.size(), MAX_VISIBLE);
        if (networks.isEmpty()) {
            graphics.blit(TEX_WIFI, 92, 62, 28, 28, 0.0F, 0.0F, 96, 96, 96, 96);
            graphics.drawCenteredString(this.font, PhoneScreen.t("wifi.empty_title"), 106, 98,
                    0xFFFFF3D6);
            drawCenteredWrap(graphics, PhoneScreen.t("wifi.empty_hint"), 106, 112, 170, 0xFFC8CDD4);
        }
        for (int i = 0; i < shown; i++) {
            WifiNetworkLine network = networks.get(i);
            int y = ROW_TOP + i * ROW_STRIDE;
            boolean hover = hovered(5, y, 202, ROW_H);
            int base = network.connected() ? 0xFF3A414B : PhoneScreen.CARD;
            if (hover) {
                base = PhoneScreen.lighten(base, 0.10F);
            }
            PhoneScreen.roundRect(graphics, 5, y, 202, ROW_H, 6, base);
            String ssid = fit(this.font, network.ssid(), 168);
            graphics.drawString(this.font, ssid, 12, y + 3, PhoneScreen.WHITE, true);
            String lockState = network.locked() ? PhoneScreen.t("wifi.locked") : PhoneScreen.t("wifi.open");
            String state = network.signalPercent() + "%  •  " + lockState
                    + (network.connected() ? "  •  " + PhoneScreen.t("wifi.connected") : "");
            state = fit(this.font, state, 168);
            graphics.drawString(this.font, state, 12, y + 12,
                    network.connected() ? PhoneScreen.GREEN_TEXT : PhoneScreen.MUTED, false);
            int dot = network.connected() || network.signalPercent() >= 60 ? 0xFF39FF6A
                    : (network.signalPercent() >= 30 ? 0xFFFFB020 : 0xFFFF3B30);
            PhoneScreen.roundRect(graphics, 186, y + 8, 7, 7, 3, 0x33000000);
            PhoneScreen.roundRect(graphics, 187, y + 9, 5, 5, 2, dot);
            addHotspot(5, y, 202, ROW_H, () -> tryConnect(network));
        }

        // Password field
        boolean focus = passwordField.focused;
        boolean hover = hovered(6, FIELD_Y, 200, 16);
        PhoneScreen.roundRect(graphics, 6, FIELD_Y, 200, 16, 5,
                focus ? 0xFF35D0BA : (hover ? 0xFFCEA05A : 0xFF724731));
        PhoneScreen.roundRect(graphics, 7, FIELD_Y + 1, 198, 14, 4, 0xFF111418);
        passwordField.draw(graphics, this.font, 12, FIELD_Y + 4, 188);

        // Buttons
        drawButton(graphics, 6, 166, 97, 18, PhoneScreen.t("btn.disconnect"),
                0xFF724731, () -> sendAction("disconnect", BlockPos.ZERO));
        drawButton(graphics, 109, 166, 97, 18, PhoneScreen.t("btn.refresh"),
                0xFFCEA05A, () -> sendAction("refresh", BlockPos.ZERO));
        String bottom = networks.size() > MAX_VISIBLE
                ? PhoneScreen.t("wifi.more", MAX_VISIBLE, networks.size())
                : PhoneScreen.t("wifi.tap_hint");
        graphics.drawCenteredString(this.font, fit(this.font, bottom, 196), 106, 190, 0xFFC8CDD4);
    }

    private void drawCenteredWrap(GuiGraphics graphics, String text, int centerX, int topY, int maxWidth,
                                  int color) {
        List<net.minecraft.util.FormattedCharSequence> lines =
                this.font.split(Component.literal(text), maxWidth);
        int y = topY;
        for (net.minecraft.util.FormattedCharSequence line : lines) {
            int lw = this.font.width(line);
            graphics.drawString(this.font, line, centerX - lw / 2, y, color, false);
            y += 10;
        }
    }

    private String fit(net.minecraft.client.gui.Font font, String text, int width) {
        if (text == null) {
            return "";
        }
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, String label, int color,
                            Runnable action) {
        boolean hover = hovered(x, y, w, h);
        PhoneScreen.roundRect(graphics, x, y, w, h, 6, hover ? PhoneScreen.lighten(color, 0.16F) : color);
        String shown = fit(this.font, label, w - 4);
        int tw = this.font.width(shown);
        graphics.drawString(this.font, shown, x + (w - tw) / 2, y + (h - 8) / 2 + 1,
                PhoneScreen.textOn(color), true);
        addHotspot(x, y, w, h, action);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int lx = (int) Math.floor((mouseX - (originX + PhoneScreen.SCR_X * uiScale)) / uiScale);
        int ly = (int) Math.floor((mouseY - (originY + PhoneScreen.SCR_Y * uiScale)) / uiScale);
        if (lx < 0 || ly < 0 || lx >= PhoneScreen.SCR_W || ly >= PhoneScreen.SCR_H) {
            return false;
        }
        for (int i = hotspots.size() - 1; i >= 0; i--) {
            WifiHotspot spot = hotspots.get(i);
            if (spot.contains(lx, ly)) {
                spot.action().run();
                return true;
            }
        }
        if (lx >= 6 && lx < 206 && ly >= FIELD_Y && ly < FIELD_Y + 18) {
            passwordField.focused = true;
            return true;
        }
        passwordField.focused = false;
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (passwordField.focused) {
            passwordField.typeChar(codePoint);
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            backToPhone();
            return true;
        }
        if (passwordField.focused) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                passwordField.focused = false;
                return true;
            }
            if (passwordField.keyPressed(keyCode, modifiers)) {
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        passwordField.focused = false;
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
