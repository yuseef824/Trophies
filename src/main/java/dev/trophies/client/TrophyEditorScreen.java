package dev.trophies.client;

import dev.trophies.network.TrophyCreatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class TrophyEditorScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget title, description, target, reward, goal;
    private int eventIndex, rarityIndex;
    private static final String[] EVENTS = {"block_break", "entity_kill", "world_join"};
    private static final String[] EVENT_LABELS = {"Block broken", "Mob defeated", "World joined"};
    private static final String[] RARITIES = {"BRONZE", "SILVER", "GOLD", "PLATINUM"};
    private static final String[] RARITY_LABELS = {"Bronze", "Silver", "Gold", "Platinum"};
    private ButtonWidget eventButton, rarityButton;

    public TrophyEditorScreen(Screen parent) {
        super(Text.translatable("screen.trophies.editor"));
        this.parent = parent;
    }

    @Override protected void init() {
        int x = width / 2 - 145;
        int y = 48;
        title = field(x, y, "Trophy title", 40); y += 31;
        description = field(x, y, "Description", 100); y += 31;
        target = field(x, y, "Target ID (e.g. minecraft:diamond_ore)", 80); y += 31;
        reward = field(x, y, "XP reward (0-10000)", 6); reward.setText("25");
        goal = field(x, y + 31, "Required count (1-100000)", 6); goal.setText("1");
        eventButton = addDrawableChild(ButtonWidget.builder(eventText(), b -> {
            eventIndex = (eventIndex + 1) % EVENTS.length; b.setMessage(eventText());
        }).dimensions(x, y + 64, 140, 22).build());
        rarityButton = addDrawableChild(ButtonWidget.builder(rarityText(), b -> {
            rarityIndex = (rarityIndex + 1) % RARITIES.length; b.setMessage(rarityText());
        }).dimensions(x + 150, y + 64, 140, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.editor.create"), b -> create())
                .dimensions(x, y + 96, 140, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cancel"), b -> close())
                .dimensions(x + 150, y + 96, 140, 22).build());
    }

    private TextFieldWidget field(int x, int y, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, 290, 20, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint)); f.setMaxLength(max); addDrawableChild(f); return f;
    }
    private Text eventText() { return Text.literal("Event: " + EVENT_LABELS[eventIndex]); }
    private Text rarityText() { return Text.literal("Rarity: " + RARITY_LABELS[rarityIndex]); }

    private void create() {
        try {
            int xp = Integer.parseInt(reward.getText());
            int count = Integer.parseInt(goal.getText());
            String selectedTarget = target.getText().trim();
            if (EVENTS[eventIndex].equals("world_join")) selectedTarget = "any";
            ClientPlayNetworking.send(new TrophyCreatePayload(title.getText(), description.getText(),
                    RARITIES[rarityIndex], xp, EVENTS[eventIndex], selectedTarget, count));
            if (client != null) client.setScreen(parent);
        } catch (NumberFormatException ignored) {
            if (client != null && client.player != null)
                client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"), false);
        }
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.editor.heading"),
                width / 2, 25, 0xFFFFD76A);
        super.render(context, mouseX, mouseY, delta);
    }
    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
