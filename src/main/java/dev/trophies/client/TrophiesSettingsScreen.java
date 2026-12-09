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

    private int panelWidth() {
        return Math.max(320, Math.min(1260, width - 48));
    }

    @Override
    protected void init() {
        int panel = panelWidth();
        int left = (width - panel) / 2;
        int gap = 18;
        int colWidth = (panel - gap) / 2;
        int buttonHeight = Math.max(38, Math.min(58, (height - 360) / 4));
        int top = 112;

        addDrawableChild(TrophyButtonWidget.builder(allLabel(), button -> {
            TrophySettings.toggleAll();
            button.setMessage(allLabel());
        }).dimensions(left, top, panel, buttonHeight).build());

        int gridTop = top + buttonHeight + 22;
        for (int i = 0; i < TOGGLES.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int x = left + col * (colWidth + gap);
            int y = gridTop + row * (buttonHeight + 16);
            String id = TOGGLES[i][0];
            String titleKey = TOGGLES[i][1];
            addDrawableChild(TrophyButtonWidget.builder(toggleLabel(id, titleKey), button -> {
                TrophySettings.toggle(id);
                button.setMessage(toggleLabel(id, titleKey));
            }).dimensions(x, y, colWidth, buttonHeight).build());
        }

        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(width / 2 - 110, height - 62, 220, 38).build());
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
        int panel = panelWidth();
        int left = (width - panel) / 2;
        context.fill(left - 8, 18, left + panel + 8, height - 18, 0xE8121824);
        context.fill(left - 8, 18, left + panel + 8, 22, 0xFFFFD76A);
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
