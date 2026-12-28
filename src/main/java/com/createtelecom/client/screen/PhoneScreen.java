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
 * The phone item's interface. Right-clicking the phone opens a portrait
 * smartphone shell with a launcher, a Calls app and a Chat app (plus a small
 * Settings app for SIM, mobile network and Wi-Fi).
 */
public class PhoneScreen extends Screen {
    private static final String KEY = "screen.createtelecom.phone.";
    static final ResourceLocation TEX_FRAME = gui("phone_frame");
    static final ResourceLocation TEX_WALLPAPER = gui("phone_wallpaper");
    private static final ResourceLocation TEX_CALLS = gui("phone_ui_calls");
    private static final ResourceLocation TEX_CHAT = gui("phone_ui_chat");
    private static final ResourceLocation TEX_SETTINGS = gui("phone_ui_settings");
    private static final ResourceLocation TEX_WIFI = gui("phone_ui_wifi");
    static final ResourceLocation TEX_BACK = gui("phone_ui_back");
    private static final ResourceLocation TEX_SEND = gui("phone_ui_send");
    private static final ResourceLocation TEX_WIFI_STATUS = gui("phone_ui_wifi_status");

    /** Layout in logical pixels; the whole UI is scaled to fit the window. */
    static final int FRAME_W = 240;
    static final int FRAME_H = 504;
    static final int SCR_X = 8;
    static final int SCR_Y = 13;
    static final int SCR_W = 224;
    static final int SCR_H = 478;

    private static final int BG_CALLS = 0xFF1E2228;
    private static final int BG_CHAT = 0xFF1E2228;
    private static final int BG_SETTINGS = 0xFF1E2228;
    static final int CARD = 0xFF3A414B;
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

    /** Small self-drawn text field so input stays crisp inside the scaled phone UI. */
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
            if (!filter.test(c)) {
                return;
            }
            if (value.length() >= maxLength) {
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
        // Phone numbers issued by providers are plain decimal digits.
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

    /** Keeps the open app when the server sends fresh phone data. */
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

    // ------------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xFF111418, 0xFF000000);
        uiScale = Math.min(1.0F, Math.min((this.width - 12) / (float) FRAME_W,
                (this.height - 12) / (float) FRAME_H));
        if (uiScale <= 0.0F) {
            return;
        }
        originX = (this.width - FRAME_W * uiScale) / 2.0F;
        originY = (this.height - FRAME_H * uiScale) / 2.0F;
        hotspots.clear();

        PoseStack pose = graphics.pose();

        // soft shadow behind the handset
        pose.pushPose();
        pose.translate(originX, originY, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);
        roundRect(graphics, 2, 10, FRAME_W - 4, FRAME_H, 40, 0x55000000);
        if (app == App.HOME) {
            graphics.blit(TEX_WALLPAPER, SCR_X, SCR_Y, SCR_W, SCR_H,
                    0.0F, 0.0F, 448, 956, 448, 956);
        } else {
            pose.pushPose();
            pose.translate(SCR_X, SCR_Y, 0.0F);
            roundRect(graphics, 0, 0, SCR_W, SCR_H, 16, appBackground(app));
            pose.popPose();
        }
        // frame overlay, transparent in the screen hole
        graphics.blit(TEX_FRAME, 0, 0, FRAME_W, FRAME_H, 0.0F, 0.0F, 480, 1008, 480, 1008);
        pose.popPose();

        // screen content
        float screenLeft = originX + SCR_X * uiScale;
        float screenTop = originY + SCR_Y * uiScale;
        pose.pushPose();
        pose.translate(screenLeft, screenTop, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);
        mouseLocalX = (int) Math.floor((mouseX - screenLeft) / uiScale);
        mouseLocalY = (int) Math.floor((mouseY - screenTop) / uiScale);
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

    private static int appBackground(App app) {
        return switch (app) {
            case CALLS -> BG_CALLS;
            case CHAT -> BG_CHAT;
            case SETTINGS -> BG_SETTINGS;
            default -> BG_CHAT;
        };
    }

    private void addHotspot(int x, int y, int w, int h, Runnable action) {
        hotspots.add(new Hotspot(x, y, w, h, action));
    }

    private boolean hovered(int x, int y, int w, int h) {
        return mouseLocalX >= x && mouseLocalY >= y && mouseLocalX < x + w && mouseLocalY < y + h;
    }

    /** Filled rounded rectangle made of horizontal GUI fills. */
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

    private String fit(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        String cut = font.plainSubstrByWidth(text, Math.max(0, width - font.width("...")));
        return cut + "...";
    }

    private void drawAppIcon(GuiGraphics g, ResourceLocation tex, int x, int y, int size, int labelKeyY,
                             String label) {
        boolean hover = hovered(x - 2, y - 2, size + 4, size + 4 + (label == null ? 0 : 15));
        if (hover) {
            roundRect(g, x - 3, y - 3, size + 6, size + 6, (int) (size * 0.36), 0x26FFFFFF);
        }
        int grow = hover ? 2 : 0;
        g.blit(tex, x - grow, y - grow, size + grow * 2, size + grow * 2,
                0.0F, 0.0F, 96, 96, 96, 96);
        if (label != null) {
            g.drawCenteredString(this.font, label, x + size / 2, labelKeyY, WHITE);
        }
    }

    private void drawHome(GuiGraphics g) {
        drawStatusBar(g);
        LocalDateTime now = LocalDateTime.now();
        String time = now.format(TIME);
        float clockScale = 2.2F;
        int timeWidth = this.font.width(time);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(112 - timeWidth * clockScale / 2.0F, 42.0F, 0.0F);
        pose.scale(clockScale, clockScale, 1.0F);
        g.drawString(this.font, time, 0, 0, WHITE, true);
        pose.popPose();

        boolean russian = currentLocale().getLanguage().equals("ru");
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern(
                russian ? "EEEE, d MMMM" : "EEEE, MMMM d", currentLocale());
        g.drawCenteredString(this.font, now.format(dateFormat), 112, 71, 0xFFC8CDD4);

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
        chip = fit(this.font, chip, 180);
        int chipWidth = this.font.width(chip) + 30;
        int chipX = (SCR_W - chipWidth) / 2;
        roundRect(g, chipX, 86, chipWidth, 20, 10, 0x99000000);
        roundRect(g, chipX + 9, 94, 5, 5, 2, chipDot);
        g.drawString(this.font, chip, chipX + 18, 92, WHITE, false);

        // Grid apps
        drawAppIcon(g, TEX_SETTINGS, 44, 206, 42, 254, t("app.settings"));
        addHotspot(40, 200, 50, 66, () -> openApp(App.SETTINGS));
        drawAppIcon(g, TEX_WIFI, 138, 206, 42, 254, t("app.wifi"));
        addHotspot(134, 200, 50, 66, () -> sendAction("wifi_scan"));

        // page dots
        roundRect(g, 104, 398, 5, 5, 2, WHITE);
        roundRect(g, 115, 398, 5, 5, 2, 0x80CEA05A);

        // dock with the two main apps
        roundRect(g, 18, 408, 188, 58, 27, 0x99101418);
        drawAppIcon(g, TEX_CALLS, 46, 415, 44, 0, null);
        addHotspot(42, 411, 52, 52, () -> openApp(App.CALLS));
        drawAppIcon(g, TEX_CHAT, 134, 415, 44, 0, null);
        addHotspot(130, 411, 52, 52, () -> openApp(App.CHAT));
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
        g.drawString(font, now.format(TIME), 14, 5, WHITE, true);

        // punch-hole camera
        roundRect(g, 108, 8, 9, 9, 4, 0xFF000000);

        // battery (decorative charge)
        int bx = 193;
        int by = 5;
        roundRect(g, bx, by, 18, 10, 3, 0xFFC8CDD4);
        roundRect(g, bx + 2, by + 2, 14, 6, 1, 0xFF1E2228);
        int fill = (int) Math.round(14 * 0.84);
        roundRect(g, bx + 2, by + 2, fill, 6, 1, 0xFFFFF3D6);
        roundRect(g, bx + 19, by + 3, 2, 4, 1, 0xFFC8CDD4);

        // Wi-Fi status icon
        if (wifi) {
            g.blit(TEX_WIFI_STATUS, 160, 2, 13, 13, 0.0F, 0.0F, 32, 32, 32, 32);
        }

        // mobile signal bars
        for (int i = 0; i < 4; i++) {
            int h = 3 + i * 2;
            int x = 132 + i * 5;
            roundRect(g, x, 16 - h, 3, h, 1, i < bars ? 0xFFFFF3D6 : 0x80CEA05A);
        }
    }

    private int drawAppHeader(GuiGraphics g, String titleKey) {
        drawStatusBar(g);
        boolean backHover = hovered(4, 23, 30, 26);
        if (backHover) {
            roundRect(g, 4, 23, 30, 26, 10, 0x33FFEB8C);
        }
        g.blit(TEX_BACK, 9, 27, 15, 15, 0.0F, 0.0F, 48, 48, 48, 48);
        g.drawString(this.font, t(titleKey), 30, 30, WHITE, true);
        addHotspot(2, 21, 34, 30, this::goHome);
        return 54;
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, int h, String label, int baseColor,
                            boolean enabled, Runnable action) {
        boolean hover = enabled && hovered(x, y, w, h);
        int color = !enabled ? 0xFF3A414B : (hover ? lighten(baseColor, 0.16F) : baseColor);
        roundRect(g, x, y, w, h, h / 2, color);
        int tw = this.font.width(label);
        g.drawString(this.font, label, x + (w - tw) / 2, y + (h - 8) / 2 + 1,
                enabled ? textOn(color) : 0x99C8CDD4, true);
        if (enabled && action != null) {
            addHotspot(x, y, w, h, action);
        }
    }

    /** Dark ink on brass buttons, warm light ink on dark slate/teal buttons. */
    static int textOn(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int luminance = (r * 299 + g * 587 + b * 114) / 1000;
        return luminance > 145 ? 0xFF1E2228 : 0xFFFFF3D6;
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
        int circleY = 92;
        roundRect(g, 82, circleY, 60, 60, 30, 0x33CEA05A);
        g.blit(icon, 91, circleY + 9, 42, 42, 0.0F, 0.0F, 96, 96, 96, 96);
        g.drawCenteredString(this.font, t("no_sim"), 112, circleY + 72, WHITE);
        drawWrappedCentered(g, t(hintKey), 112, circleY + 90, 176, 0xFFC8CDD4, 11);
        drawButton(g, 52, circleY + 150, 120, 34, t("btn.insert_sim"), GREEN, true,
                () -> sendAction("insert"));
    }

    // ------------------------------------------------------------------- Calls

    private void drawCalls(GuiGraphics g) {
        drawAppHeader(g, "app.calls");
        if (!data.hasSim()) {
            drawNoSimPrompt(g, TEX_CALLS, "hint.calls_need_sim");
            return;
        }
        String provider = data.providerName() == null || data.providerName().isBlank()
                ? "?" : data.providerName();
        int accent = avatarColor(provider);
        roundRect(g, 80, 82, 64, 64, 32, accent);
        roundRect(g, 84, 86, 56, 56, 28, lighten(accent, 0.10F));
        String initial = provider.substring(0, Math.min(1, provider.length())).toUpperCase(Locale.ROOT);
        float letterScale = 2.4F;
        int lw = this.font.width(initial);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(112 - lw * letterScale / 2.0F, 102.0F, 0.0F);
        pose.scale(letterScale, letterScale, 1.0F);
        g.drawString(this.font, initial, 0, 0, WHITE, true);
        pose.popPose();
        g.drawCenteredString(this.font, fit(this.font, provider, 190), 112, 152, WHITE);
        g.drawCenteredString(this.font, data.number(), 112, 164, 0xFF35D0BA);

        String pill = data.mobileConnected()
                ? data.mobileGeneration() + "G  •  " + Math.round(data.signalStrength() * 100.0F) + "%"
                : t("no_mobile");
        int pw = this.font.width(pill) + 30;
        int px = 112 - pw / 2;
        roundRect(g, px, 181, pw, 19, 9, 0x99000000);
        roundRect(g, px + 9, 188, 5, 5, 2, data.mobileConnected() ? 0xFF39FF6A : 0xFFFFB020);
        g.drawString(this.font, pill, px + 18, 187, data.mobileConnected() ? WHITE : AMBER_TEXT, false);

        // info card
        int cx = 14;
        int cy = 210;
        int cw = 196;
        roundRect(g, cx, cy, cw, 90, 16, CARD);
        int valueRight = cx + cw - 12;
        drawInfoRow(g, 230, t("lbl.mobile"),
                data.mobileConnected() ? data.mobileGeneration() + "G, "
                        + Math.round(data.signalStrength() * 100.0F) + "%" : t("no_network"),
                data.mobileConnected() ? GREEN_TEXT : AMBER_TEXT, cx, cw);
        drawInfoRow(g, 252, t("lbl.wifi"),
                data.wifiConnected() ? data.wifiSsid() : t("not_connected"),
                data.wifiConnected() ? GREEN_TEXT : MUTED, cx, cw);
        String tariff = !data.tariffActive() ? t("tariff_inactive")
                : data.tariffName();
        drawInfoRow(g, 274, t("lbl.tariff"), tariff,
                data.tariffActive() ? WHITE : AMBER_TEXT, cx, cw);
        g.fill(cx + 12, 244, cx + cw - 12, 245, 0x33CEA05A);
        g.fill(cx + 12, 266, cx + cw - 12, 267, 0x33CEA05A);

        // Voice calls are planned for a later update; the Calls app is a placeholder for now.
        roundRect(g, 14, 326, 196, 82, 16, 0xFF111418);
        g.drawCenteredString(this.font, t("lbl.calls_empty"), 112, 352, 0xFFFFF3D6);
        g.drawCenteredString(this.font, t("lbl.calls_empty_hint"), 112, 369, 0xFFC8CDD4);
    }

    private void drawInfoRow(GuiGraphics g, int y, String label, String value, int valueColor,
                             int cardX, int cardW) {
        g.drawString(this.font, label, cardX + 12, y, MUTED, false);
        int valueX = cardX + cardW - 12 - this.font.width(value);
        int minX = cardX + 12 + this.font.width(label) + 8;
        String shown = value;
        if (valueX < minX) {
            shown = fit(this.font, value, Math.max(10, cardX + cardW - 12 - minX));
            valueX = cardX + cardW - 12 - this.font.width(shown);
        }
        g.drawString(this.font, shown, valueX, y, valueColor, false);
    }

    private static int avatarColor(String name) {
        int[] palette = {0xFF724731, 0xFF9E6947, 0xFFCEA05A, 0xFF3A414B, 0xFF35D0BA, 0xFF592424};
        return palette[Math.floorMod(name.hashCode(), palette.length)];
    }

    // -------------------------------------------------------------------- Chat

    private void drawChat(GuiGraphics g) {
        drawAppHeader(g, "app.chat");
        if (!data.hasSim()) {
            drawNoSimPrompt(g, TEX_CHAT, "hint.chat_need_sim");
            return;
        }
        drawMessageList(g, 54, 366);
        drawCompose(g);
    }

    private record MessageBlock(MessageLine line, List<FormattedCharSequence> lines, int width, int height) {
    }

    private void drawMessageList(GuiGraphics g, int top, int bottom) {
        List<MessageLine> messages = data.messages();
        if (messages.isEmpty()) {
            g.drawCenteredString(this.font, t("msg.empty_title"), 112, top + 120, 0xFFFFF3D6);
            g.drawCenteredString(this.font, t("msg.empty_hint"), 112, top + 136, 0xFFC8CDD4);
            return;
        }
        int available = bottom - top;
        List<MessageBlock> blocks = new ArrayList<>();
        int used = 0;
        int textWidth = 142;
        for (int i = messages.size() - 1; i >= 0; i--) {
            MessageLine line = messages.get(i);
            List<FormattedCharSequence> wrapped = this.font.split(Component.literal(line.text()), textWidth);
            int maxLine = 0;
            for (FormattedCharSequence seq : wrapped) {
                maxLine = Math.max(maxLine, this.font.width(seq));
            }
            int bw = Math.max(36, maxLine + 16);
            int bh = wrapped.size() * 10 + 8;
            int block = 9 + 2 + bh + 7;
            if (used + block > available) {
                if (blocks.isEmpty()) {
                    blocks.add(new MessageBlock(line, wrapped, bw, bh));
                }
                break;
            }
            blocks.add(new MessageBlock(line, wrapped, bw, bh));
            used += block;
        }
        int y = bottom - used + 2;
        // reverse to chronological order
        for (int i = blocks.size() - 1; i >= 0; i--) {
            MessageBlock block = blocks.get(i);
            MessageLine line = block.line();
            boolean outgoing = line.outgoing();
            int bx = outgoing ? SCR_W - 12 - block.width() : 12;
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
            int bubbleY = y + 11;
            roundRect(g, bx, bubbleY, block.width(), block.height(), 10,
                    outgoing ? 0xFF724731 : 0xFF3A414B);
            int ly = bubbleY + 4;
            for (FormattedCharSequence seq : block.lines()) {
                g.drawString(this.font, seq, bx + 8, ly, WHITE, false);
                ly += 10;
            }
            y += 9 + 2 + block.height() + 7;
        }
    }

    private void drawCompose(GuiGraphics g) {
        roundRect(g, 8, 372, 208, 88, 18, 0xF2111418);
        boolean rFocus = toField.focused;
        boolean mFocus = messageField.focused;
        boolean rHover = hovered(16, 378, 192, 22);
        roundRect(g, 16, 378, 192, 22, 11, rFocus ? 0xFF35D0BA : (rHover ? 0xFFCEA05A : 0xFF724731));
        roundRect(g, 17, 379, 190, 20, 10, 0xFF111418);
        toField.draw(g, this.font, 24, 385, 172);
        boolean mHover = hovered(16, 407, 146, 22);
        roundRect(g, 16, 407, 146, 22, 11, mFocus ? 0xFF35D0BA : (mHover ? 0xFFCEA05A : 0xFF724731));
        roundRect(g, 17, 408, 144, 20, 10, 0xFF111418);
        messageField.draw(g, this.font, 24, 414, 128);

        boolean sendHover = hovered(168, 404, 34, 34);
        roundRect(g, 168, 404, 34, 34, 17, sendHover ? lighten(ACCENT, 0.18F) : ACCENT);
        g.blit(TEX_SEND, 177, 413, 16, 16, 0.0F, 0.0F, 48, 48, 48, 48);
        addHotspot(166, 402, 38, 38, this::sendMessage);
    }

    // ---------------------------------------------------------------- Settings

    private void drawSettings(GuiGraphics g) {
        drawAppHeader(g, "app.settings");
        int x = 12;
        int w = 200;
        int inner = 24;

        // SIM card
        int y = 58;
        roundRect(g, x, y, w, 76, 14, CARD);
        g.drawString(this.font, t("lbl.sim"), inner, y + 9, MUTED, false);
        g.drawString(this.font, data.hasSim() ? data.number() : t("no_sim"), inner, y + 25, WHITE, true);
        String simSecond = data.hasSim() ? data.providerName() : t("hint.sim_from_inventory");
        g.drawString(this.font, fit(this.font, simSecond, 104), inner, y + 41, 0xFFC8CDD4, false);
        drawButton(g, 132, y + 24, 72, 28, data.hasSim() ? t("btn.eject") : t("btn.insert"),
                data.hasSim() ? 0xFF724731 : GREEN, true,
                () -> sendAction(data.hasSim() ? "eject" : "insert"));

        // mobile network
        y = 140;
        roundRect(g, x, y, w, 86, 14, CARD);
        g.drawString(this.font, t("lbl.mobile"), inner, y + 9, MUTED, false);
        g.drawString(this.font, data.mobileConnected()
                        ? data.mobileGeneration() + "G  •  " + Math.round(data.signalStrength() * 100.0F) + "%"
                        : t("no_network"),
                inner, y + 25, data.mobileConnected() ? WHITE : AMBER_TEXT, true);
        g.drawString(this.font, t("lbl.max_generation") + ": " + data.maxGeneration() + "G",
                inner, y + 41, 0xFFC8CDD4, false);
        drawButton(g, 132, y + 24, 72, 28, t("btn.upgrade"), 0xFFCEA05A, true,
                () -> sendAction("upgrade"));
        roundRect(g, inner, y + 64, 176, 6, 3, 0x339E6947);
        if (data.mobileConnected()) {
            int fw = Math.max(6, Math.round(176 * Math.max(0.05F, Math.min(1.0F, data.signalStrength()))));
            roundRect(g, inner, y + 64, fw, 6, 3, 0xFF35D0BA);
        }

        // tariff
        y = 232;
        roundRect(g, x, y, w, 58, 14, CARD);
        g.drawString(this.font, t("lbl.tariff"), inner, y + 8, MUTED, false);
        String tariff = !data.hasSim() ? t("no_sim")
                : (data.tariffActive() ? data.tariffName() : t("tariff_inactive"));
        g.drawString(this.font, fit(this.font, tariff, 168), inner, y + 23,
                data.tariffActive() ? WHITE : 0xFFC8CDD4, true);
        String tariffSub = !data.hasSim() ? t("hint.sim_from_inventory")
                : (data.tariffActive()
                ? t("days_left", Math.max(0L, (data.remainingTicks() + 23999L) / 24000L))
                : t("tariff_inactive"));
        g.drawString(this.font, fit(this.font, tariffSub, 168), inner, y + 38, 0xFFC8CDD4, false);

        // Wi-Fi
        y = 298;
        roundRect(g, x, y, w, 82, 14, CARD);
        g.drawString(this.font, t("lbl.wifi"), inner, y + 9, MUTED, false);
        g.drawString(this.font, fit(this.font, data.wifiConnected()
                        ? data.wifiSsid() : t("not_connected"), 104),
                inner, y + 25, WHITE, true);
        g.drawString(this.font, data.wifiConnected()
                        ? fit(this.font, t("wifi_connected") + " • " + data.wifiProviderName(), 104)
                        : t("wifi_off"),
                inner, y + 41, data.wifiConnected() ? GREEN_TEXT : 0xFFC8CDD4, false);
        drawButton(g, 132, y + 24, 72, 28, t("btn.wifi"), 0xFF35D0BA, true,
                () -> sendAction("wifi_scan"));

        g.drawCenteredString(this.font, "Create: Telecom", 112, 444, 0x80CEA05A);
    }

    static void drawGestureBar(GuiGraphics g) {
        roundRect(g, 82, 469, 60, 3, 1, 0xB3FFFFFF);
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
        int w = Math.min(206, maxW + 24);
        int h = lines.size() * 10 + 10;
        int x = (SCR_W - w) / 2;
        int y = 456 - h;
        roundRect(g, x, y, w, h, 12, 0xF2111418);
        roundRect(g, x, y + 6, 3, h - 12, 1, noticeError ? 0xFFFF3B30 : 0xFF39FF6A);
        int ty = y + 6;
        for (FormattedCharSequence line : lines) {
            int lw = font.width(line);
            g.drawString(font, line, x + (w - lw) / 2 + 1, ty,
                    noticeError ? 0xFFFF8A80 : 0xFF39FF6A, false);
            ty += 10;
        }
    }

    // ------------------------------------------------------------------- input

    private boolean insideScreen(double mouseX, double mouseY) {
        int lx = (int) Math.floor((mouseX - (originX + SCR_X * uiScale)) / uiScale);
        int ly = (int) Math.floor((mouseY - (originY + SCR_Y * uiScale)) / uiScale);
        return lx >= 0 && ly >= 0 && lx < SCR_W && ly < SCR_H;
    }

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
            if (lx >= 14 && lx < 210 && ly >= 376 && ly < 402) {
                focusField(toField);
                return true;
            }
            if (lx >= 14 && lx < 162 && ly >= 405 && ly < 431) {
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
