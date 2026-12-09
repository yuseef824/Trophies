package dev.trophies.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class TrophyButtonWidget extends ButtonWidget {
    private TrophyButtonWidget(int x, int y, int width, int height, Text message, PressAction action) {
        super(x, y, width, height, message, action, DEFAULT_NARRATION_SUPPLIER);
    }

    @Override public void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
        int x = getX(), y = getY(), r = getRight(), b = getBottom();
        boolean hover = isHovered() && active;
        int fill = !active ? 0xFF172231 : hover ? 0xFF30465D : 0xFF203247;
        c.fill(x, y, r, b, fill);
        c.fill(x, y, r, y + 2, hover ? TrophyUi.GOLD_SOFT : 0xFF40566D);
        c.fill(x, b - 2, r, b, 0xFF0B1420);
        c.fill(x, y + 2, x + 3, b - 2, hover ? TrophyUi.GOLD : 0xFF38516A);
        if (isFocused()) {
            c.fill(x + 1, y + 1, r - 1, y + 2, TrophyUi.GOLD_SOFT);
            c.fill(x + 1, b - 2, r - 1, b - 1, TrophyUi.GOLD_SOFT);
        }
        int color = active ? (hover ? TrophyUi.GOLD_SOFT : TrophyUi.TEXT) : 0xFF78889A;
        String label = getMessage().getString();
        var renderer = MinecraftClient.getInstance().textRenderer;
        label = renderer.trimToWidth(label, Math.max(12, getWidth() - 16));
        c.drawCenteredTextWithShadow(renderer, Text.literal(label), x + getWidth() / 2,
                y + (getHeight() - 8) / 2, color);
    }

    public static Builder trophyBuilder(Text message, PressAction action) { return new Builder(message, action); }

    public static final class Builder {
        private final Text message;
        private final PressAction action;
        private int x, y, width = 120, height = 26;
        private Builder(Text message, PressAction action) { this.message = message; this.action = action; }
        public Builder dimensions(int x, int y, int width, int height) {
            this.x = x; this.y = y; this.width = width; this.height = height; return this;
        }
        public TrophyButtonWidget build() { return new TrophyButtonWidget(x, y, width, height, message, action); }
    }
}
