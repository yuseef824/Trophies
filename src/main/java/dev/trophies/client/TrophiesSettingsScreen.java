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

        addToggle(center, 103, "getting_wood", "screen.trophies.setting.getting_wood");
        addToggle(center, 132, "stone_age", "screen.trophies.setting.stone_age");
        addToggle(center, 161, "iron_miner", "screen.trophies.setting.iron_miner");
        addToggle(center, 190, "diamond_miner", "screen.trophies.setting.diamond_miner");
        addToggle(center, 219, "zombie_hunter", "screen.trophies.setting.zombie_hunter");
        addToggle(center, 248, "skeleton_hunter", "screen.trophies.setting.skeleton_hunter");

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(center - 50, height - 34, 100, 20).build());
    }

    private Text stateLabel(String id) {
        return Text.translatable(TrophySettings.isDisabled(id) ? "screen.trophies.state.off" : "screen.trophies.state.on");
    }

    private Text allLabel() {
        return Text.translatable("screen.trophies.disable_all", stateLabel("all"));
    }

    private void addToggle(int center, int y, String id, String titleKey) {
        addDrawableChild(ButtonWidget.builder(toggleLabel(id, titleKey), button -> {
            TrophySettings.toggle(id);
            button.setMessage(toggleLabel(id, titleKey));
        }).dimensions(center - 110, y, 220, 22).build());
    }

    private Text toggleLabel(String id, String titleKey) {
        return Text.translatable("screen.trophies.toggle_label",
                Text.translatable(titleKey), stateLabel(id));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("screen.trophies.settings_heading"), width / 2, 35, 0xFFFFD76A);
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
