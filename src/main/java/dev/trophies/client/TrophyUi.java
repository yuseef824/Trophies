package dev.trophies.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class TrophyUi {
    public static final int GOLD = 0xFFFFC65C;
    public static final int GOLD_SOFT = 0xFFFFD98A;
    public static final int TEXT = 0xFFF1F5FA;
    public static final int MUTED = 0xFF9AAABD;
    public static final int PANEL = 0xF00B1320;
    public static final int CARD = 0xFF172638;
    public static final int CARD_ALT = 0xFF20354B;
    public static final int EDGE = 0xFF344B63;
    public static final int TEAL = 0xFF59D6BD;

    private TrophyUi() {}

    public static int panelWidth(Screen s) {
        return Math.max(280, Math.min(1560, s.width - Math.max(24, s.width / 28)));
    }
    public static int left(Screen s) { return (s.width - panelWidth(s)) / 2; }

    public static void frame(Screen s, DrawContext c, String title, String subtitle) {
        int l = left(s), r = l + panelWidth(s);
        c.fill(0, 0, s.width, s.height, 0xA9070D16);
        c.fill(l, 8, r, s.height - 8, PANEL);
        c.fill(l, 8, r, 12, GOLD);
        c.fill(l + 7, 18, r - 7, s.height - 16, 0xFF101B29);
        c.fill(l + 7, 18, l + 10, s.height - 16, 0xFF26394E);
        c.fill(l + 10, 18, r - 10, 19, EDGE);
        var renderer = MinecraftClient.getInstance().textRenderer;
        c.drawCenteredTextWithShadow(renderer, Text.literal(title), s.width / 2, 25, GOLD);
        if (subtitle != null && !subtitle.isBlank())
            c.drawCenteredTextWithShadow(renderer, Text.literal(subtitle), s.width / 2, 43, MUTED);
    }

    public static void section(DrawContext c, int x, int y, int w, int h, String label) {
        c.fill(x, y, x + w, y + h, CARD);
        c.fill(x, y, x + w, y + 2, EDGE);
        c.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, Text.literal(label), x + 9, y + 7, GOLD);
    }

    public static void scrollbar(DrawContext c, int x, int top, int bottom, int content, int viewport, int scroll) {
        if (content <= viewport || viewport <= 0) return;
        int track = bottom - top;
        int thumb = Math.max(22, track * viewport / content);
        int range = Math.max(1, content - viewport);
        int y = top + (track - thumb) * scroll / range;
        c.fill(x, top, x + 3, bottom, 0xFF26384B);
        c.fill(x, y, x + 3, y + thumb, GOLD);
    }
}
