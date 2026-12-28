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

/** Wi-Fi scanner shown on the phone: networks are drawn inside the same smartphone shell. */
public class WifiScreen extends Screen {
    private static final String KEY = "screen.createtelecom.phone.";
    private static final ResourceLocation TEX_WIFI = ResourceLocation.fromNamespaceAndPath(
            "createtelecom", "textures/gui/phone_ui_wifi.png");
    private static final int BG = 0xFF1E2228;
    private static final int ROW_TOP = 56;
    private static final int ROW_STRIDE = 38;
    private static final int ROW_H = 34;
    private static final int MAX_VISIBLE = 5;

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
        uiScale = Math.min(1.0F, Math.min((this.width - 12) / (float) PhoneScreen.FRAME_W,
                (this.height - 12) / (float) PhoneScreen.FRAME_H));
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
        PhoneScreen.roundRect(graphics, 2, 10, PhoneScreen.FRAME_W - 4, PhoneScreen.FRAME_H, 40, 0x55000000);
        pose.pushPose();
        pose.translate(PhoneScreen.SCR_X, PhoneScreen.SCR_Y, 0.0F);
        PhoneScreen.roundRect(graphics, 0, 0, PhoneScreen.SCR_W, PhoneScreen.SCR_H, 16, BG);
        pose.popPose();
        graphics.blit(PhoneScreen.TEX_FRAME, 0, 0, PhoneScreen.FRAME_W, PhoneScreen.FRAME_H,
                0.0F, 0.0F, 480, 1008, 480, 1008);
        pose.popPose();

        float screenLeft = originX + PhoneScreen.SCR_X * uiScale;
        float screenTop = originY + PhoneScreen.SCR_Y * uiScale;
        pose.pushPose();
        pose.translate(screenLeft, screenTop, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);
        mouseLocalX = (int) Math.floor((mouseX - screenLeft) / uiScale);
        mouseLocalY = (int) Math.floor((mouseY - screenTop) / uiScale);
        drawWifi(graphics);
        PhoneScreen.drawGestureBar(graphics);
        PhoneScreen.drawToast(graphics, this.font, notice, noticeError, noticeAt);
        pose.popPose();
    }

    private void drawWifi(GuiGraphics graphics) {
        PhoneScreen.drawStatusBar(graphics, this.font, 0, true);
        boolean backHover = hovered(4, 23, 30, 26);
        if (backHover) {
            PhoneScreen.roundRect(graphics, 4, 23, 30, 26, 10, 0x33FFEB8C);
        }
        graphics.blit(PhoneScreen.TEX_BACK, 9, 27, 15, 15, 0.0F, 0.0F, 48, 48, 48, 48);
        graphics.drawString(this.font, PhoneScreen.t("btn.wifi"), 30, 30, PhoneScreen.WHITE, true);
        addHotspot(2, 21, 34, 30, this::backToPhone);

        List<WifiNetworkLine> networks = data.networks();
        int shown = Math.min(networks.size(), MAX_VISIBLE);
        if (networks.isEmpty()) {
            graphics.blit(TEX_WIFI, 90, 94, 44, 44, 0.0F, 0.0F, 96, 96, 96, 96);
            graphics.drawCenteredString(this.font, PhoneScreen.t("wifi.empty_title"), 112, 152, 0xFFFFF3D6);
            drawCenteredWrap(graphics, PhoneScreen.t("wifi.empty_hint"), 112, 168, 172, 0xFFC8CDD4);
        }
        for (int i = 0; i < shown; i++) {
            WifiNetworkLine network = networks.get(i);
            int y = ROW_TOP + i * ROW_STRIDE;
            boolean hover = hovered(12, y, 200, ROW_H);
            int base = network.connected() ? 0xFF3A414B : PhoneScreen.CARD;
            if (hover) {
                base = PhoneScreen.lighten(base, 0.10F);
            }
            PhoneScreen.roundRect(graphics, 12, y, 200, ROW_H, 12, base);
            String ssid = fit(this.font, network.ssid(), 150);
            graphics.drawString(this.font, ssid, 24, y + 5, PhoneScreen.WHITE, true);
            String lockState = network.locked() ? PhoneScreen.t("wifi.locked") : PhoneScreen.t("wifi.open");
            String state = network.signalPercent() + "%  •  " + lockState
                    + (network.connected() ? "  •  " + PhoneScreen.t("wifi.connected") : "");
            state = fit(this.font, state, 156);
            graphics.drawString(this.font, state, 24, y + 19,
                    network.connected() ? PhoneScreen.GREEN_TEXT : PhoneScreen.MUTED, false);
            int dot = network.connected() || network.signalPercent() >= 60 ? 0xFF39FF6A
                    : (network.signalPercent() >= 30 ? 0xFFFFB020 : 0xFFFF3B30);
            PhoneScreen.roundRect(graphics, 188, y + 13, 10, 10, 5, 0x33000000);
            PhoneScreen.roundRect(graphics, 190, y + 15, 6, 6, 3, dot);
            addHotspot(12, y, 200, ROW_H, () -> tryConnect(network));
        }
        if (networks.size() > MAX_VISIBLE) {
            graphics.drawCenteredString(this.font,
                    PhoneScreen.t("wifi.more", MAX_VISIBLE, networks.size()),
                    112, ROW_TOP + MAX_VISIBLE * ROW_STRIDE + 2, 0xCCFFEB8C);
        }

        // Password field
        boolean focus = passwordField.focused;
        boolean hover = hovered(16, 262, 192, 24);
        PhoneScreen.roundRect(graphics, 16, 262, 192, 24, 12,
                focus ? 0xFF35D0BA : (hover ? 0xFFCEA05A : 0xFF724731));
        PhoneScreen.roundRect(graphics, 17, 263, 190, 22, 11, 0xFF111418);
        passwordField.draw(graphics, this.font, 25, 270, 174);

        // Buttons
        drawButton(graphics, 12, 300, 96, 30, PhoneScreen.t("btn.disconnect"),
                0xFF724731, () -> sendAction("disconnect", BlockPos.ZERO));
        drawButton(graphics, 116, 300, 96, 30, PhoneScreen.t("btn.refresh"),
                0xFFCEA05A, () -> sendAction("refresh", BlockPos.ZERO));
        graphics.drawCenteredString(this.font, PhoneScreen.t("wifi.tap_hint"), 112, 342, 0xFFC8CDD4);
    }

    private void drawCenteredWrap(GuiGraphics graphics, String text, int centerX, int topY, int maxWidth,
                                  int color) {
        List<net.minecraft.util.FormattedCharSequence> lines =
                this.font.split(Component.literal(text), maxWidth);
        int y = topY;
        for (net.minecraft.util.FormattedCharSequence line : lines) {
            int lw = this.font.width(line);
            graphics.drawString(this.font, line, centerX - lw / 2, y, color, false);
            y += 11;
        }
    }

    private String fit(net.minecraft.client.gui.Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, String label, int color,
                            Runnable action) {
        boolean hover = hovered(x, y, w, h);
        PhoneScreen.roundRect(graphics, x, y, w, h, h / 2, hover ? PhoneScreen.lighten(color, 0.16F) : color);
        int tw = this.font.width(label);
        graphics.drawString(this.font, label, x + (w - tw) / 2, y + (h - 8) / 2 + 1,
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
        if (lx >= 14 && lx < 210 && ly >= 260 && ly < 288) {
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
