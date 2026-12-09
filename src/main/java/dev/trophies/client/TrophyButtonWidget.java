package dev.trophies.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class TrophyButtonWidget extends ButtonWidget {
    private TrophyButtonWidget(int x, int y, int width, int height, Text message, PressAction action) {
        super(x, y, width, height, message, action, DEFAULT_NARRATION_SUPPLIER);
    }
    public static Builder trophyBuilder(Text message, PressAction action) { return new Builder(message, action); }

    @Override
    public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        int x=getX(), y=getY(), right=getRight(), bottom=getBottom();
        boolean hover=isHovered();
        int fill=!active?0xFF182330:hover?0xFF34495F:0xFF243447;
        int color=!active?0xFF7E8A99:0xFFF0E8D7;
        context.fill(x,y,right,bottom,fill);
        context.fill(x,y,right,y+2,0xFFFFC857);
        context.fill(x,bottom-1,right,bottom,hover?0xFFFFC857:0xFF40546A);
        context.fill(x,y,x+1,bottom,0xFF40546A);
        context.fill(right-1,y,right,bottom,0xFF40546A);
        context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer,getMessage(),
                x+getWidth()/2,y+(getHeight()-8)/2,color);
        if(isFocused()) context.fill(x+3,y+3,right-3,y+4,0xFFFFD978);
    }

    public static final class Builder {
        private final Text message; private final PressAction action;
        private int x,y,width=150,height=20;
        private Builder(Text message,PressAction action){this.message=message;this.action=action;}
        public Builder dimensions(int x,int y,int width,int height){this.x=x;this.y=y;this.width=width;this.height=height;return this;}
        public TrophyButtonWidget build(){return new TrophyButtonWidget(x,y,width,height,message,action);}
    }
}