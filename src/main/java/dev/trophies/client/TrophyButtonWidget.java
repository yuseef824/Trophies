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
        boolean hover = isHovered();
        int fill = !active ? 0xFF202936 : hover ? 0xFF35485D : 0xFF263649;
        c.fill(x, y, r, b, fill);
        c.fill(x, y, r, y + 2, hover ? 0xFFFFD878 : 0xFF64758A);
        c.fill(x, b - 1, r, b, 0xFF111A26);
        int color = active ? (hover ? 0xFFFFD878 : 0xFFE7EDF5) : 0xFF788596;
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                x + getWidth() / 2, y + (getHeight() - 8) / 2, color);
    }
    public static Builder trophyBuilder(Text message, PressAction action) { return new Builder(message, action); }
    public static final class Builder {
        private final Text message; private final PressAction action;
        private int x, y, width = 120, height = 26;
        private Builder(Text message, PressAction action) { this.message = message; this.action = action; }
        public Builder dimensions(int x, int y, int width, int height) {
            this.x=x; this.y=y; this.width=width; this.height=height; return this;
        }
        public TrophyButtonWidget build() { return new TrophyButtonWidget(x,y,width,height,message,action); }
    }
}
