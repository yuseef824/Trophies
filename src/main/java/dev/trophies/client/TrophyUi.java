package dev.trophies.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class TrophyUi {
    public static final int GOLD = 0xFFFFC85A;
    public static final int TEXT = 0xFFEAF0F7;
    public static final int MUTED = 0xFF9EADBE;
    public static final int PANEL = 0xF0111A27;
    public static final int CARD = 0xFF1C2939;
    public static final int CARD_ALT = 0xFF202F42;
    public static final int EDGE = 0xFF34465B;

    private TrophyUi() {}

    public static int panelWidth(Screen s) { return Math.max(280, Math.min(1500, s.width - 24)); }
    public static int left(Screen s) { return (s.width - panelWidth(s)) / 2; }
    public static void frame(Screen s, DrawContext c, String title, String subtitle) {
        int l = left(s), r = l + panelWidth(s);
        c.fill(l, 8, r, s.height - 8, PANEL);
        c.fill(l, 8, r, 12, GOLD);
        c.fill(l + 8, 18, r - 8, s.height - 16, 0xFF151F2D);
        c.drawCenteredTextWithShadow(s.textRenderer, Text.literal(title), s.width / 2, 24, GOLD);
        if (subtitle != null && !subtitle.isBlank())
            c.drawCenteredTextWithShadow(s.textRenderer, Text.literal(subtitle), s.width / 2, 42, MUTED);
    }
    public static void section(DrawContext c, int x, int y, int w, int h, String label) {
        c.fill(x, y, x + w, y + h, CARD);
        c.fill(x, y, x + w, y + 2, EDGE);
        c.drawTextWithShadow(net.minecraft.client.MinecraftClient.getInstance().textRenderer,
                Text.literal(label), x + 9, y + 7, GOLD);
    }
}
