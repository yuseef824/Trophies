package dev.trophies.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TrophiesScreen extends Screen {
    private final List<Trophy> trophies = new ArrayList<>();
    private TextFieldWidget search;
    private int scroll;
    private String status = "Your journey starts here";

    public TrophiesScreen() {
        super(Text.translatable("screen.trophies.title"));
        trophies.add(new Trophy("first_steps", "First Steps", "Join a world for the first time.", Trophy.Rarity.BRONZE, 5, true));
        trophies.add(new Trophy("wood", "Getting Wood", "Break your first log.", Trophy.Rarity.BRONZE, 10, false));
        trophies.add(new Trophy("stone", "Stone Age", "Mine stone with a pickaxe.", Trophy.Rarity.BRONZE, 15, false));
        trophies.add(new Trophy("iron", "Acquire Hardware", "Smelt an iron ingot.", Trophy.Rarity.SILVER, 25, false));
        trophies.add(new Trophy("diamonds", "DIAMONDS!", "Find your first diamond.", Trophy.Rarity.GOLD, 50, false));
        trophies.add(new Trophy("dragon", "The End?", "Enter the End dimension.", Trophy.Rarity.GOLD, 100, false));
        trophies.add(new Trophy("complete", "A New Beginning", "Unlock every other built-in trophy.", Trophy.Rarity.PLATINUM, 250, false));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(360, this.width - 30);
        int left = (this.width - panelWidth) / 2;
        search = new TextFieldWidget(textRenderer, left + 16, 48, panelWidth - 32, 20, Text.literal("Search"));
        search.setPlaceholder(Text.literal("Search trophies..."));
        addDrawableChild(search);
        addDrawableChild(ButtonWidget.builder(Text.literal("All"), b -> scroll = 0)
                .dimensions(left + 16, 74, 76, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Unlocked"), b -> status = "Showing unlocked trophies")
                .dimensions(left + 98, 74, 90, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), b -> {
            if (client != null) client.setScreen(new TrophiesSettingsScreen(this));
        }).dimensions(left + 194, 74, 72, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> close())
                .dimensions(left + panelWidth - 92, this.height - 34, 76, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelWidth = Math.min(360, this.width - 30);
        int left = (this.width - panelWidth) / 2;
        context.fill(left, 20, left + panelWidth, this.height - 20, 0xEE151923);
        context.drawCenteredTextWithShadow(textRenderer, "TROPHIES", this.width / 2, 27, 0xFFFFD76A);
        super.render(context, mouseX, mouseY, delta);

        String query = search == null ? "" : search.getText().toLowerCase(Locale.ROOT);
        int y = 106;
        int shown = 0;
        for (Trophy trophy : trophies) {
            if (!query.isBlank() && !(trophy.title().toLowerCase(Locale.ROOT).contains(query)
                    || trophy.description().toLowerCase(Locale.ROOT).contains(query))) continue;
            if (shown++ < scroll) continue;
            if (y > this.height - 64) break;
            int color = switch (trophy.rarity()) {
                case BRONZE -> 0xFFB77A45;
                case SILVER -> 0xFFC8D0DA;
                case GOLD -> 0xFFFFD34E;
                case PLATINUM -> 0xFF76DDE8;
            };
            context.fill(left + 14, y - 4, left + panelWidth - 14, y + 43, 0xFF252D3B);
            context.fill(left + 14, y - 4, left + 19, y + 43, color);
            context.drawTextWithShadow(textRenderer, trophy.title(), left + 27, y, color);
            context.drawText(textRenderer, trophy.description(), left + 27, y + 13, 0xFFD0D5DE, false);
            context.drawText(textRenderer, trophy.rarity().name() + "  •  +" + trophy.reward() + " XP",
                    left + 27, y + 28, 0xFF9DA8B8, false);
            context.drawTextWithShadow(textRenderer, trophy.unlocked() ? "✓" : "○",
                    left + panelWidth - 34, y + 10, trophy.unlocked() ? 0xFF69E39A : 0xFF7D8795);
            y += 51;
        }
        if (shown == 0) context.drawCenteredTextWithShadow(textRenderer, "No trophies found", this.width / 2, 125, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, status, this.width / 2, this.height - 49, 0xFF9DA8B8);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, Math.min(trophies.size() - 1, scroll + (verticalAmount < 0 ? 1 : -1)));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
