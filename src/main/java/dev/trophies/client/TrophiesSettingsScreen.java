package dev.trophies.client;

import dev.trophies.progress.TrophySettings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class TrophiesSettingsScreen extends Screen {
    private final Screen parent;

    public TrophiesSettingsScreen(Screen parent) {
        super(Text.translatable("screen.trophies.settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        addDrawableChild(ButtonWidget.builder(allLabel(), button -> {
            TrophySettings.toggleAll();
            button.setMessage(allLabel());
        }).dimensions(center - 110, 65, 220, 24).build());

        addToggle(center, 103, "getting_wood", "Getting Wood");
        addToggle(center, 132, "stone_age", "Stone Age");
        addToggle(center, 161, "iron_miner", "Into the Iron Age");
        addToggle(center, 190, "diamond_miner", "Shiny!");
        addToggle(center, 219, "zombie_hunter", "Zombie Hunter");
        addToggle(center, 248, "skeleton_hunter", "Bone Collector");

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(center - 50, height - 34, 100, 20).build());
    }

    private Text allLabel() {
        return Text.literal("Disable all trophies: " + (TrophySettings.isDisabledAll() ? "ON" : "OFF"));
    }

    private void addToggle(int center, int y, String id, String title) {
        addDrawableChild(ButtonWidget.builder(
                Text.literal(title + ": " + (TrophySettings.isDisabled(id) ? "OFF" : "ON")),
                button -> {
                    TrophySettings.toggle(id);
                    button.setMessage(Text.literal(title + ": " + (TrophySettings.isDisabled(id) ? "OFF" : "ON")));
                }).dimensions(center - 110, y, 220, 22).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "TROPHY SETTINGS", width / 2, 35, 0xFFFFD76A);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
