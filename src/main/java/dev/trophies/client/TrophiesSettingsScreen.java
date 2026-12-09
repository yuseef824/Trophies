package dev.trophies.client;

import dev.trophies.progress.TrophySettings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class TrophiesSettingsScreen extends Screen {
    private final Screen parent;
    private static final String[][] TOGGLES = {
            {"getting_wood", "screen.trophies.setting.getting_wood"},
            {"stone_age", "screen.trophies.setting.stone_age"},
            {"iron_miner", "screen.trophies.setting.iron_miner"},
            {"diamond_miner", "screen.trophies.setting.diamond_miner"},
            {"zombie_hunter", "screen.trophies.setting.zombie_hunter"},
            {"skeleton_hunter", "screen.trophies.setting.skeleton_hunter"}
    };

    public TrophiesSettingsScreen(Screen parent) {
        super(Text.translatable("screen.trophies.settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(1120, width - 48);
        int left = (width - panelWidth) / 2;
        int gap = 16;
        int colWidth = (panelWidth - gap) / 2;
        int buttonHeight = Math.max(26, Math.min(42, (height - 220) / 4));
        int top = 82;

        addDrawableChild(ButtonWidget.builder(allLabel(), button -> {
            TrophySettings.toggleAll();
            button.setMessage(allLabel());
        }).dimensions(left, top, panelWidth, buttonHeight).build());

        for (int i = 0; i < TOGGLES.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int x = left + col * (colWidth + gap);
            int y = top + buttonHeight + 16 + row * (buttonHeight + 12);
            String id = TOGGLES[i][0];
            String titleKey = TOGGLES[i][1];
            addDrawableChild(ButtonWidget.builder(toggleLabel(id, titleKey), button -> {
                TrophySettings.toggle(id);
                button.setMessage(toggleLabel(id, titleKey));
            }).dimensions(x, y, colWidth, buttonHeight).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(width / 2 - 100, height - 52, 200, 32).build());
    }

    private Text stateLabel(String id) {
        return Text.translatable(TrophySettings.isDisabled(id)
                ? "screen.trophies.state.off" : "screen.trophies.state.on");
    }

    private Text allLabel() {
        return Text.translatable("screen.trophies.disable_all", stateLabel("all"));
    }

    private Text toggleLabel(String id, String titleKey) {
        return Text.translatable("screen.trophies.toggle_label",
                Text.translatable(titleKey), stateLabel(id));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelWidth = Math.min(1160, width - 32);
        int left = (width - panelWidth) / 2;
        context.fill(left - 8, 18, left + panelWidth + 8, height - 18, 0xE8121824);
        context.fill(left - 8, 18, left + panelWidth + 8, 22, 0xFFFFD76A);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("screen.trophies.settings_heading"), width / 2, 42, 0xFFFFD76A);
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