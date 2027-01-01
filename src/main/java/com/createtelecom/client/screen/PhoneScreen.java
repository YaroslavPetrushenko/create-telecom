package com.createtelecom.client.screen;

import com.createtelecom.network.TelecomPayloads.MessageLine;
import com.createtelecom.network.TelecomPayloads.PhoneActionPayload;
import com.createtelecom.network.TelecomPayloads.PhoneScreenPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Smartphone interface. The whole phone fits a 224x230 logical area, which is
 * readable at Minecraft's standard GUI scale (unlike a tall 504px mock-up that
 * had to be shrunk to half size).
 */
public class PhoneScreen extends Screen {
    private static final String KEY = "screen.createtelecom.phone.";
    static final ResourceLocation TEX_CALLS = gui("phone_ui_calls");
    private static final ResourceLocation TEX_CHAT = gui("phone_ui_chat");
    private static final ResourceLocation TEX_SETTINGS = gui("phone_ui_settings");
    private static final ResourceLocation TEX_WIFI = gui("phone_ui_wifi");
    static final ResourceLocation TEX_BACK = gui("phone_ui_back");
    private static final ResourceLocation TEX_SEND = gui("phone_ui_send");
    private static final ResourceLocation TEX_WIFI_STATUS = gui("phone_ui_wifi_status");

    static final int FRAME_W = 224;
    static final int FRAME_H = 230;
    static final int SCR_X = 6;
    static final int SCR_Y = 8;
    static final int SCR_W = 212;
    static final int SCR_H = 214;

    static final int CARD = 0xFF2E3540;
    static final int ACCENT = 0xFF35D0BA;
    static final int GREEN = 0xFFCEA05A;
    static final int GREEN_TEXT = 0xFF39FF6A;
    static final int AMBER_TEXT = 0xFFFFB020;
    static final int MUTED = 0xFFC8CDD4;
    static final int WHITE = 0xFFFFF3D6;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static String lastRecipient = "";

    private enum App { HOME, CALLS, CHAT, SETTINGS }

    private record Hotspot(int x, int y, int w, int h, Runnable action) {
        boolean contains(int px, int py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }
    }

    /** Small self-drawn text field for the phone's compact phone UI. */
    static final class PhoneField {
        final Component hint;
        final int maxLength;
        String value;
        int cursor;
        boolean focused;
        boolean masked;
        java.util.function.IntPredicate filter = c -> !Character.isISOControl(c);

        PhoneField(String hintKey, int maxLength, String initial) {
            this.hint = Component.translatable(hintKey);
            this.maxLength = maxLength;
            this.value = initial == null ? "" : initial;
            this.cursor = this.value.length();
        }

        void typeChar(char c) {
            if (!filter.test(c) || value.length() >= maxLength) {
                return;
            }
            value = value.substring(0, cursor) + c + value.substring(cursor);
            cursor++;
        }

        void insert(String text) {
            for (int i = 0; i < text.length() && value.length() < maxLength; i++) {
                typeChar(text.charAt(i));
            }
        }

        boolean keyPressed(int keyCode, int modifiers) {
            boolean ctrl = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
            switch (keyCode) {
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (cursor > 0) {
                        value = value.substring(0, cursor - 1) + value.substring(cursor);
                        cursor--;
                    }
                    return true;
                }
                case GLFW.GLFW_KEY_DELETE -> {
                    if (cursor < value.length()) {
                        value = value.substring(0, cursor) + value.substring(cursor + 1);
                    }
                    return true;
                }
                case GLFW.GLFW_KEY_LEFT -> {
                    cursor = Math.max(0, cursor - 1);
                    return true;
                }
                case GLFW.GLFW_KEY_RIGHT -> {
                    cursor = Math.min(value.length(), cursor + 1);
                    return true;
                }
                case GLFW.GLFW_KEY_HOME -> {
                    cursor = 0;
                    return true;
                }
                case GLFW.GLFW_KEY_END -> {
                    cursor = value.length();
                    return true;
                }
                default -> {
                    if (ctrl && keyCode == GLFW.GLFW_KEY_V) {
                        insert(Minecraft.getInstance().keyboardHandler.getClipboard());
                        return true;
                    }
                    return false;
                }
            }
        }

        void draw(GuiGraphics graphics, Font font, int x, int y, int width) {
            String shown;
            int cursorInShown;
            if (value.isEmpty()) {
                shown = "";
                cursorInShown = 0;
                graphics.drawString(font, hint, x, y, focused ? 0xFFCEA05A : 0xFF9E6947, false);
            } else {
                String display = masked ? "*".repeat(value.length()) : value;
                int start = 0;
                while (start < cursor && font.width(display.substring(start, cursor)) > width - 3) {
                    start++;
                }
                cursorInShown = font.width(display.substring(start, cursor));
                shown = font.plainSubstrByWidth(display.substring(start), width);
                graphics.drawString(font, shown, x, y, 0xFFFFF3D6, false);
            }
            if (focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                int cx = x + Math.min(cursorInShown, width - 1);
                graphics.fill(cx, y - 1, cx + 1, y + 9, 0xFF35E0D0);
            }
        }
    }

    private final PhoneField toField = new PhoneField(KEY + "field.to", 20, lastRecipient);
    private final PhoneField messageField = new PhoneField(KEY + "field.message", 256, "");
    private final List<Hotspot> hotspots = new ArrayList<>();

    private PhoneScreenPayload data;
    private App app = App.HOME;
    private String notice = "";
    private boolean noticeError;
    private long noticeAt;

    private float uiScale = 1.0F;
    private float originX;
    private float originY;
    private int mouseLocalX = -100;
    private int mouseLocalY = -100;

    public PhoneScreen(PhoneScreenPayload data) {
        super(Component.literal("Telephone"));
        this.data = data;
        this.toField.filter = c -> c >= '0' && c <= '9';
    }

    private static ResourceLocation gui(String name) {
        return ResourceLocation.fromNamespaceAndPath("createtelecom", "textures/gui/" + name + ".png");
    }

    static String t(String key) {
        return Component.translatable(KEY + key).getString();
    }

    static String t(String key, Object... args) {
        return Component.translatable(KEY + key, args).getString();
    }

    public void updateData(PhoneScreenPayload newData) {
        this.data = newData;
    }

    public void setNotice(String message, boolean error) {
        this.notice = message == null ? "" : message;
        this.noticeError = error;
        this.noticeAt = System.currentTimeMillis();
    }

    private void sendAction(String action) {
        PacketDistributor.sendToServer(new PhoneActionPayload(action, "", ""));
    }

    private void goHome() {
        app = App.HOME;
        focusField(null);
    }

    private void openApp(App target) {
        app = target;
        if (target == App.CHAT && data.hasSim()) {
            focusField(toField.value.isEmpty() ? toField : messageField);
        } else {
            focusField(null);
        }
    }

    private void focusField(PhoneField field) {
        toField.focused = field == toField;
        messageField.focused = field == messageField;
    }

    private PhoneField focusedField() {
        if (toField.focused) {
            return toField;
        }
        return messageField.focused ? messageField : null;
    }

    private void sendMessage() {
        String recipient = toField.value.trim();
        if (recipient.isEmpty()) {
            focusField(toField);
            setNotice(t("notice.need_number"), true);
            return;
        }
        String text = messageField.value.trim();
        if (text.isEmpty()) {
            focusField(messageField);
            setNotice(t("notice.need_text"), true);
            return;
        }
        lastRecipient = recipient;
        toField.value = recipient;
        toField.cursor = toField.value.length();
        messageField.value = "";
        messageField.cursor = 0;
        focusField(messageField);
        PacketDistributor.sendToServer(new PhoneActionPayload("send", recipient, text));
    }

    // ------------------------------------------------------------------ shell

    /** Draws the handset shell with the screen hole at SCR_X/SCR_Y. */
    static void drawShell(GuiGraphics graphics) {
        roundRect(graphics, 2, 3, FRAME_W - 4, FRAME_H - 3, 28, 0x55000000);
        roundRect(graphics, 0, 0, FRAME_W, FRAME_H, 28, 0xFF14171C);
        roundRect(graphics, 2, 2, FRAME_W - 4, FRAME_H - 4, 26, 0xFF3A414B);
        roundRect(graphics, 3, 3, FRAME_W - 6, 2, 1, 0x66CEA05A);
        roundRect(graphics, SCR_X - 1, SCR_Y - 1, SCR_W + 2, SCR_H + 2, 17, 0xFF111418);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xFF111418, 0xFF000000);
        uiScale = Math.min(1.0F, Math.min((this.width - 8) / (float) FRAME_W,
                (this.height - 8) / (float) FRAME_H));
        if (uiScale <= 0.0F) {
            return;
        }
        originX = (this.width - FRAME_W * uiScale) / 2.0F;
        originY = (this.height - FRAME_H * uiScale) / 2.0F;
        hotspots.clear();

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(originX, originY, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);
        drawShell(graphics);
        pose.popPose();

        float screenLeft = originX + SCR_X * uiScale;
        float screenTop = originY + SCR_Y * uiScale;
        pose.pushPose();
        pose.translate(screenLeft, screenTop, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);
        mouseLocalX = (int) Math.floor((mouseX - screenLeft) / uiScale);
        mouseLocalY = (int) Math.floor((mouseY - screenTop) / uiScale);
        drawBackground(graphics);
        switch (app) {
            case HOME -> drawHome(graphics);
            case CALLS -> drawCalls(graphics);
            case CHAT -> drawChat(graphics);
            case SETTINGS -> drawSettings(graphics);
        }
        drawGestureBar(graphics);
        drawToast(graphics);
        pose.popPose();
    }

    private void drawBackground(GuiGraphics g) {
        if (app == App.HOME) {
            g.fillGradient(0, 0, SCR_W, SCR_H, 0xFF27333D, 0xFF101418);
        } else {
            g.fill(0, 0, SCR_W, SCR_H, 0xFF1E2228);
        }
    }

    private void addHotspot(int x, int y, int w, int h, Runnable action) {
        hotspots.add(new Hotspot(x, y, w, h, action));
    }

    private boolean hovered(int x, int y, int w, int h) {
        return mouseLocalX >= x && mouseLocalY >= y && mouseLocalX < x + w && mouseLocalY < y + h;
    }

    static void roundRect(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) {
            return;
        }
        radius = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (radius == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        for (int i = 0; i < radius; i++) {
            double dy = radius - i - 0.5;
            int inset = (int) Math.round(radius - Math.sqrt(Math.max(0.0, radius * (double) radius - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + radius, x + w, y + h - radius, color);
    }

    static int lighten(int argb, float amount) {
        int a = argb >>> 24;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        r = Math.min(255, (int) (r + (255 - r) * amount));
        g = Math.min(255, (int) (g + (255 - g) * amount));
        b = Math.min(255, (int) (b + (255 - b) * amount));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    static int textOn(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int luminance = (r * 299 + g * 587 + b * 114) / 1000;
        return luminance > 145 ? 0xFF1E2228 : 0xFFFFF3D6;
    }

    private String fit(Font font, String text, int width) {
        if (text == null) {
            return "";
        }
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }

    private void drawAppIcon(GuiGraphics g, ResourceLocation tex, int centerX, int y, int size, String label) {
        int x = centerX - size / 2;
        boolean hover = hovered(centerX - 28, y - 4, 56, size + 22);
        if (hover) {
            roundRect(g, centerX - 24, y - 4, 48, size + 18, 10, 0x26FFFFFF);
        }
        int grow = hover ? 1 : 0;
        g.blit(tex, x - grow, y - grow, size + grow * 2, size + grow * 2,
                0.0F, 0.0F, 96, 96, 96, 96);
        g.drawCenteredString(this.font, fit(this.font, label, 58), centerX, y + size + 3, WHITE);
    }

    // ------------------------------------------------------------------- Home

    private void drawHome(GuiGraphics g) {
        drawStatusBar(g);
        LocalDateTime now = LocalDateTime.now();
        String time = now.format(TIME);
        float clockScale = 1.8F;
        int timeWidth = this.font.width(time);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(106 - timeWidth * clockScale / 2.0F, 22.0F, 0.0F);
        pose.scale(clockScale, clockScale, 1.0F);
        g.drawString(this.font, time, 0, 0, WHITE, true);
        pose.popPose();

        Locale locale = currentLocale();
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern(
                locale.getLanguage().equals("ru") ? "EEEE, d MMMM" : "EEEE, MMMM d", locale);
        g.drawCenteredString(this.font, fit(this.font, now.format(dateFormat), 194), 106, 43, 0xFFC8CDD4);

        String chip;
        int chipDot;
        if (data.hasSim()) {
            String network = data.mobileConnected() ? data.mobileGeneration() + "G" : t("no_network");
            chip = data.providerName() + "  •  " + network;
            chipDot = data.mobileConnected() ? 0xFF39FF6A : 0xFFFFB020;
        } else {
            chip = t("no_sim");
            chipDot = 0xFFFFB020;
        }
        chip = fit(this.font, chip, 168);
        int chipWidth = this.font.width(chip) + 24;
        int chipX = (SCR_W - chipWidth) / 2;
        roundRect(g, chipX, 55, chipWidth, 16, 8, 0x99000000);
        roundRect(g, chipX + 8, 60, 5, 5, 2, chipDot);
        g.drawString(this.font, chip, chipX + 16, 59, WHITE, false);

        drawAppIcon(g, TEX_SETTINGS, 56, 82, 28, t("app.settings"));
        addHotspot(30, 78, 52, 52, () -> openApp(App.SETTINGS));
        drawAppIcon(g, TEX_WIFI, 156, 82, 28, t("app.wifi"));
        addHotspot(130, 78, 52, 52, () -> sendAction("wifi_scan"));
        drawAppIcon(g, TEX_CALLS, 56, 128, 28, t("app.calls"));
        addHotspot(30, 124, 52, 52, () -> openApp(App.CALLS));
        drawAppIcon(g, TEX_CHAT, 156, 128, 28, t("app.chat"));
        addHotspot(130, 124, 52, 52, () -> openApp(App.CHAT));

        roundRect(g, 36, 188, 140, 1, 0, 0x33CEA05A);
        g.drawCenteredString(this.font, "Create: Telecom", 106, 194, 0x80CEA05A);
    }

    private static Locale currentLocale() {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        return language != null && language.startsWith("ru") ? Locale.forLanguageTag("ru") : Locale.ENGLISH;
    }

    private void drawStatusBar(GuiGraphics g) {
        int bars = data.mobileConnected()
                ? Math.max(1, Math.min(4, (int) Math.ceil(data.signalStrength() * 4.0F))) : 0;
        drawStatusBar(g, this.font, bars, data.wifiConnected());
    }

    static void drawStatusBar(GuiGraphics g, Font font, int bars, boolean wifi) {
        LocalDateTime now = LocalDateTime.now();
        g.drawString(font, now.format(TIME), 8, 4, WHITE, true);
        // camera cut-out
        roundRect(g, 101, 4, 6, 6, 3, 0xFF000000);
        // mobile bars
        for (int i = 0; i < 4; i++) {
            int h = 2 + i * 2;
            int x = 132 + i * 5;
            roundRect(g, x, 12 - h, 3, h, 1, i < bars ? 0xFFFFF3D6 : 0x66CEA05A);
        }
        if (wifi) {
            g.blit(TEX_WIFI_STATUS, 154, 1, 10, 10, 0.0F, 0.0F, 32, 32, 32, 32);
        }
        // battery
        int bx = 180;
        roundRect(g, bx, 4, 16, 7, 2, 0xFFC8CDD4);
        roundRect(g, bx + 2, 6, 12, 3, 1, 0xFF1E2228);
        roundRect(g, bx + 2, 6, 10, 3, 1, 0xFFFFF3D6);
        roundRect(g, bx + 17, 6, 2, 3, 1, 0xFFC8CDD4);
    }

    private int drawAppHeader(GuiGraphics g, String titleKey) {
        drawStatusBar(g);
        boolean backHover = hovered(3, 16, 24, 18);
        if (backHover) {
            roundRect(g, 3, 16, 24, 18, 6, 0x33FFEB8C);
        }
        g.blit(TEX_BACK, 8, 19, 11, 11, 0.0F, 0.0F, 48, 48, 48, 48);
        g.drawString(this.font, fit(this.font, t(titleKey), 170), 28, 20, WHITE, true);
        addHotspot(1, 15, 28, 20, this::goHome);
        return 36;
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, int h, String label, int baseColor,
                            boolean enabled, Runnable action) {
        boolean hover = enabled && hovered(x, y, w, h);
        int color = !enabled ? 0xFF3A414B : (hover ? lighten(baseColor, 0.16F) : baseColor);
        roundRect(g, x, y, w, h, Math.min(7, h / 2), color);
        String shown = fit(this.font, label, w - 4);
        int tw = this.font.width(shown);
        g.drawString(this.font, shown, x + (w - tw) / 2, y + (h - 8) / 2 + 1,
                enabled ? textOn(color) : 0x99C8CDD4, true);
        if (enabled && action != null) {
            addHotspot(x, y, w, h, action);
        }
    }

    private void drawWrappedCentered(GuiGraphics g, String text, int centerX, int topY, int maxWidth,
                                     int color, int lineStep) {
        List<FormattedCharSequence> lines = this.font.split(Component.literal(text), maxWidth);
        int y = topY;
        for (FormattedCharSequence line : lines) {
            int lw = this.font.width(line);
            g.drawString(this.font, line, centerX - lw / 2, y, color, false);
            y += lineStep;
        }
    }

    private void drawNoSimPrompt(GuiGraphics g, ResourceLocation icon, String hintKey) {
        int circleY = 46;
        roundRect(g, 88, circleY, 36, 36, 18, 0x33CEA05A);
        g.blit(icon, 96, circleY + 8, 20, 20, 0.0F, 0.0F, 96, 96, 96, 96);
        g.drawCenteredString(this.font, t("no_sim"), 106, circleY + 42, WHITE);
        drawWrappedCentered(g, t(hintKey), 106, circleY + 58, 176, 0xFFC8CDD4, 10);
        drawButton(g, 46, 152, 120, 20, t("btn.insert_sim"), GREEN, true,
                () -> sendAction("insert"));
    }

    // ------------------------------------------------------------------ Calls

    private void drawCalls(GuiGraphics g) {
        drawAppHeader(g, "app.calls");
        if (!data.hasSim()) {
            drawNoSimPrompt(g, TEX_CALLS, "hint.calls_need_sim");
            return;
        }
        String provider = data.providerName() == null || data.providerName().isBlank()
                ? "?" : data.providerName();
        int accent = avatarColor(provider);
        roundRect(g, 88, 38, 36, 36, 18, accent);
        roundRect(g, 91, 41, 30, 30, 15, lighten(accent, 0.10F));
        String initial = provider.substring(0, 1).toUpperCase(Locale.ROOT);
        float letterScale = 1.8F;
        int lw = this.font.width(initial);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(106 - lw * letterScale / 2.0F, 47.0F, 0.0F);
        pose.scale(letterScale, letterScale, 1.0F);
        g.drawString(this.font, initial, 0, 0, WHITE, true);
        pose.popPose();
        g.drawCenteredString(this.font, fit(this.font, provider, 190), 106, 78, WHITE);
        g.drawCenteredString(this.font, data.number(), 106, 88, 0xFF35D0BA);

        String pill = data.mobileConnected()
                ? data.mobileGeneration() + "G  •  " + Math.round(data.signalStrength() * 100.0F) + "%"
                : t("no_mobile");
        int pw = this.font.width(pill) + 24;
        int px = 106 - pw / 2;
        roundRect(g, px, 101, pw, 15, 7, 0x99000000);
        roundRect(g, px + 7, 106, 5, 5, 2, data.mobileConnected() ? 0xFF39FF6A : 0xFFFFB020);
        g.drawString(this.font, pill, px + 15, 105, data.mobileConnected() ? WHITE : AMBER_TEXT, false);

        int cx = 8;
        int cy = 122;
        int cw = 196;
        roundRect(g, cx, cy, cw, 54, 8, CARD);
        drawInfoRow(g, cy + 5, t("lbl.mobile"),
                data.mobileConnected() ? data.mobileGeneration() + "G, "
                        + Math.round(data.signalStrength() * 100.0F) + "%" : t("no_network"),
                data.mobileConnected() ? GREEN_TEXT : AMBER_TEXT, cx, cw);
        g.fill(cx + 8, cy + 18, cx + cw - 8, cy + 19, 0x33CEA05A);
        drawInfoRow(g, cy + 22, t("lbl.wifi"),
                data.wifiConnected() ? data.wifiSsid() : t("not_connected"),
                data.wifiConnected() ? GREEN_TEXT : MUTED, cx, cw);
        g.fill(cx + 8, cy + 35, cx + cw - 8, cy + 36, 0x33CEA05A);
        String tariff = !data.tariffActive() ? t("tariff_inactive") : data.tariffName();
        drawInfoRow(g, cy + 39, t("lbl.tariff"), tariff,
                data.tariffActive() ? WHITE : AMBER_TEXT, cx, cw);

        roundRect(g, 8, 183, 196, 25, 8, 0xFF111418);
        g.drawCenteredString(this.font, fit(this.font, t("lbl.calls_empty"), 184), 106, 187, 0xFFFFF3D6);
        g.drawCenteredString(this.font, fit(this.font, t("lbl.calls_empty_hint"), 184), 106, 197, 0xFFC8CDD4);
    }

    private void drawInfoRow(GuiGraphics g, int y, String label, String value, int valueColor,
                             int cardX, int cardW) {
        g.drawString(this.font, fit(this.font, label, 66), cardX + 8, y, MUTED, false);
        int maxValue = cardW - 16 - 68;
        String shown = fit(this.font, value == null ? "" : value, maxValue);
        g.drawString(this.font, shown, cardX + cardW - 8 - this.font.width(shown), y, valueColor, false);
    }

    private static int avatarColor(String name) {
        int[] palette = {0xFF724731, 0xFF9E6947, 0xFFCEA05A, 0xFF3A414B, 0xFF35D0BA, 0xFF592424};
        return palette[Math.floorMod(name.hashCode(), palette.length)];
    }

    // ------------------------------------------------------------------- Chat

    private void drawChat(GuiGraphics g) {
        drawAppHeader(g, "app.chat");
        if (!data.hasSim()) {
            drawNoSimPrompt(g, TEX_CHAT, "hint.chat_need_sim");
            return;
        }
        drawMessageList(g, 36, 132);
        drawCompose(g);
    }

    private record MessageBlock(MessageLine line, List<FormattedCharSequence> lines, int width, int height) {
    }

    private void drawMessageList(GuiGraphics g, int top, int bottom) {
        List<MessageLine> messages = data.messages();
        if (messages.isEmpty()) {
            g.drawCenteredString(this.font, t("msg.empty_title"), 106, top + 34, 0xFFFFF3D6);
            g.drawCenteredString(this.font, t("msg.empty_hint"), 106, top + 47, 0xFFC8CDD4);
            return;
        }
        int available = bottom - top;
        List<MessageBlock> blocks = new ArrayList<>();
        int used = 0;
        int textWidth = 132;
        for (int i = messages.size() - 1; i >= 0; i--) {
            MessageLine line = messages.get(i);
            List<FormattedCharSequence> wrapped = this.font.split(Component.literal(line.text()), textWidth);
            int maxLine = 0;
            for (FormattedCharSequence seq : wrapped) {
                maxLine = Math.max(maxLine, this.font.width(seq));
            }
            int bw = Math.max(34, maxLine + 12);
            int bh = wrapped.size() * 9 + 5;
            int blockHeight = 8 + 1 + bh + 4;
            if (used + blockHeight > available) {
                if (blocks.isEmpty()) {
                    blocks.add(new MessageBlock(line, wrapped, bw, bh));
                }
                break;
            }
            blocks.add(new MessageBlock(line, wrapped, bw, bh));
            used += blockHeight;
        }
        int y = bottom - used;
        for (int i = blocks.size() - 1; i >= 0; i--) {
            MessageBlock block = blocks.get(i);
            MessageLine line = block.line();
            boolean outgoing = line.outgoing();
            int bx = outgoing ? SCR_W - 6 - block.width() : 6;
            String label = outgoing
                    ? t("msg.to", line.otherNumber()) + (line.delivered() ? "" : "  ·  " + t("msg.waiting"))
                    : t("msg.from", line.otherNumber());
            int labelColor = outgoing
                    ? (line.delivered() ? 0xFFCEA05A : 0xFFFFB020) : 0xFF35E0D0;
            label = fit(this.font, label, 170);
            if (outgoing) {
                g.drawString(this.font, label, bx + block.width() - this.font.width(label), y, labelColor, false);
            } else {
                g.drawString(this.font, label, bx, y, labelColor, false);
            }
            int bubbleY = y + 9;
            roundRect(g, bx, bubbleY, block.width(), block.height(), 6,
                    outgoing ? 0xFF724731 : 0xFF3A414B);
            int ly = bubbleY + 3;
            for (FormattedCharSequence seq : block.lines()) {
                g.drawString(this.font, seq, bx + 6, ly, WHITE, false);
                ly += 9;
            }
            y += 9 + block.height() + 4;
        }
    }

    private void drawCompose(GuiGraphics g) {
        roundRect(g, 5, 134, 202, 74, 8, 0xF2111418);
        boolean rFocus = toField.focused;
        boolean mFocus = messageField.focused;
        boolean rHover = hovered(11, 138, 190, 16);
        roundRect(g, 11, 138, 190, 16, 5, rFocus ? 0xFF35D0BA : (rHover ? 0xFFCEA05A : 0xFF724731));
        roundRect(g, 12, 139, 188, 14, 4, 0xFF111418);
        toField.draw(g, this.font, 17, 142, 176);

        boolean mHover = hovered(11, 157, 140, 16);
        roundRect(g, 11, 157, 140, 16, 5, mFocus ? 0xFF35D0BA : (mHover ? 0xFFCEA05A : 0xFF724731));
        roundRect(g, 12, 158, 138, 14, 4, 0xFF111418);
        messageField.draw(g, this.font, 17, 161, 126);

        boolean sendHover = hovered(156, 157, 45, 16);
        int sendColor = sendHover ? lighten(ACCENT, 0.18F) : ACCENT;
        roundRect(g, 156, 157, 45, 16, 6, sendColor);
        g.drawString(this.font, fit(this.font, t("btn.send"), 38), 160,
                161, textOn(sendColor), true);
        addHotspot(155, 156, 47, 18, this::sendMessage);

    }

    // --------------------------------------------------------------- Settings

    private void drawSettings(GuiGraphics g) {
        drawAppHeader(g, "app.settings");
        int x = 6;
        int w = 200;
        int inner = 12;

        // SIM card
        int y = 36;
        roundRect(g, x, y, w, 38, 7, CARD);
        g.drawString(this.font, t("lbl.sim"), inner, y + 4, MUTED, false);
        g.drawString(this.font, fit(this.font, data.hasSim() ? data.number() : t("no_sim"), 118),
                inner, y + 15, WHITE, true);
        String simSecond = data.hasSim() ? data.providerName() : t("hint.sim_from_inventory");
        g.drawString(this.font, fit(this.font, simSecond, 118), inner, y + 26, 0xFFC8CDD4, false);
        drawButton(g, 140, y + 11, 60, 16, data.hasSim() ? t("btn.eject") : t("btn.insert"),
                data.hasSim() ? 0xFF724731 : GREEN, true,
                () -> sendAction(data.hasSim() ? "eject" : "insert"));

        // mobile network
        y = 77;
        roundRect(g, x, y, w, 44, 7, CARD);
        g.drawString(this.font, t("lbl.mobile"), inner, y + 4, MUTED, false);
        g.drawString(this.font, t("lbl.max_generation") + " " + data.maxGeneration() + "G",
                x + w - inner - this.font.width(t("lbl.max_generation") + " " + data.maxGeneration() + "G"),
                y + 4, 0xFF9E6947, false);
        g.drawString(this.font, data.mobileConnected()
                        ? data.mobileGeneration() + "G  •  " + Math.round(data.signalStrength() * 100.0F) + "%"
                        : t("no_network"),
                inner, y + 15, data.mobileConnected() ? WHITE : AMBER_TEXT, true);
        g.drawString(this.font, t("lbl.tariff") + ": " + fit(this.font,
                        !data.hasSim() ? t("no_sim") : (data.tariffActive() ? data.tariffName() : t("tariff_inactive")),
                        102),
                inner, y + 27, data.tariffActive() ? 0xFF35D0BA : 0xFFC8CDD4, false);
        drawButton(g, 140, y + 13, 60, 16, t("btn.upgrade"), 0xFFCEA05A, true,
                () -> sendAction("upgrade"));
        roundRect(g, inner, y + 37, 176, 3, 1, 0x339E6947);
        if (data.mobileConnected()) {
            int fw = Math.max(4, Math.round(176 * Math.max(0.05F, Math.min(1.0F, data.signalStrength()))));
            roundRect(g, inner, y + 37, fw, 3, 1, 0xFF35D0BA);
        }

        // tariff details / days left
        y = 124;
        roundRect(g, x, y, w, 34, 7, CARD);
        String tariffSub = !data.hasSim() ? t("hint.sim_from_inventory")
                : (data.tariffActive()
                ? t("days_left", Math.max(0L, (data.remainingTicks() + 23999L) / 24000L))
                : t("tariff_inactive"));
        g.drawString(this.font, fit(this.font, tariffSub, 184), inner, y + 6, MUTED, false);
        String tariffName = !data.hasSim() ? t("no_sim")
                : (data.tariffActive() ? data.tariffName() : t("tariff_inactive"));
        g.drawString(this.font, fit(this.font, tariffName, 184), inner, y + 18, WHITE, true);

        // Wi-Fi
        y = 161;
        roundRect(g, x, y, w, 45, 7, CARD);
        g.drawString(this.font, t("lbl.wifi"), inner, y + 4, MUTED, false);
        g.drawString(this.font, fit(this.font, data.wifiConnected() ? data.wifiSsid() : t("not_connected"), 118),
                inner, y + 15, WHITE, true);
        g.drawString(this.font, fit(this.font, data.wifiConnected()
                        ? t("wifi_connected") + " • " + data.wifiProviderName() : t("wifi_off"), 118),
                inner, y + 27, data.wifiConnected() ? GREEN_TEXT : 0xFFC8CDD4, false);
        drawButton(g, 140, y + 14, 60, 16, t("btn.wifi"), 0xFF35D0BA, true,
                () -> sendAction("wifi_scan"));
    }

    static void drawGestureBar(GuiGraphics g) {
        roundRect(g, 86, SCR_H - 3, 40, 2, 1, 0xB3FFFFFF);
    }

    private void drawToast(GuiGraphics g) {
        drawToast(g, this.font, notice, noticeError, noticeAt);
    }

    static void drawToast(GuiGraphics g, Font font, String notice, boolean noticeError, long noticeAt) {
        if (notice == null || notice.isEmpty()) {
            return;
        }
        long age = System.currentTimeMillis() - noticeAt;
        if (age > 4800L) {
            return;
        }
        List<FormattedCharSequence> lines = font.split(Component.literal(notice), 178);
        if (lines.isEmpty()) {
            return;
        }
        if (lines.size() > 3) {
            lines = lines.subList(0, 3);
        }
        int maxW = 0;
        for (FormattedCharSequence line : lines) {
            maxW = Math.max(maxW, font.width(line));
        }
        int w = Math.min(200, maxW + 16);
        int h = lines.size() * 9 + 6;
        int x = (SCR_W - w) / 2;
        int y = Math.max(18, SCR_H - 6 - h);
        roundRect(g, x, y, w, h, 6, 0xF2111418);
        roundRect(g, x, y + 4, 2, h - 8, 1, noticeError ? 0xFFFF3B30 : 0xFF39FF6A);
        int ty = y + 3;
        for (FormattedCharSequence line : lines) {
            int lw = font.width(line);
            g.drawString(font, line, x + (w - lw) / 2 + 1, ty,
                    noticeError ? 0xFFFF8A80 : 0xFF39FF6A, false);
            ty += 9;
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int lx = (int) Math.floor((mouseX - (originX + SCR_X * uiScale)) / uiScale);
        int ly = (int) Math.floor((mouseY - (originY + SCR_Y * uiScale)) / uiScale);
        if (lx < 0 || ly < 0 || lx >= SCR_W || ly >= SCR_H) {
            return false;
        }
        for (int i = hotspots.size() - 1; i >= 0; i--) {
            Hotspot spot = hotspots.get(i);
            if (spot.contains(lx, ly)) {
                spot.action().run();
                return true;
            }
        }
        if (app == App.CHAT && data.hasSim()) {
            if (lx >= 11 && lx < 201 && ly >= 138 && ly < 154) {
                focusField(toField);
                return true;
            }
            if (lx >= 11 && lx < 151 && ly >= 157 && ly < 173) {
                focusField(messageField);
                return true;
            }
        }
        focusField(null);
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (app == App.CHAT && data.hasSim()) {
            PhoneField field = focusedField();
            if (field != null) {
                field.typeChar(codePoint);
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (app != App.HOME) {
                goHome();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (app == App.CHAT && data.hasSim()) {
            PhoneField field = focusedField();
            if (field != null) {
                if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                    if (toField.value.trim().isEmpty()) {
                        focusField(toField);
                    } else if (messageField.value.trim().isEmpty()) {
                        focusField(messageField);
                    } else {
                        sendMessage();
                    }
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_TAB) {
                    focusField(field == toField ? messageField : toField);
                    return true;
                }
                if (field.keyPressed(keyCode, modifiers)) {
                    return true;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        focusField(null);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
