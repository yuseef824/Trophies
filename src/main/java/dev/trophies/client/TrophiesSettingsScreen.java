package dev.trophies.client;

import dev.trophies.progress.TrophyDefinition;
import dev.trophies.progress.TrophySettings;
import dev.trophies.progress.TrophySnapshot;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class TrophiesSettingsScreen extends Screen {
    private final Screen parent;
    private final List<ClickableWidget> entries = new ArrayList<>();
    private final List<Integer> baseY = new ArrayList<>();
    private ButtonWidget globalButton;
    private int scroll;
    private int contentHeight;

    public TrophiesSettingsScreen(Screen parent) {
        super(Text.translatable("screen.trophies.settings"));
        this.parent = parent;
    }

    private Text state(String id) {
        return Text.translatable(TrophySettings.isDisabled(id) ? "screen.trophies.state.off" : "screen.trophies.state.on");
    }

    private Text globalLabel() {
        return Text.translatable("screen.trophies.disable_all", state("all"));
    }

    private Text label(TrophyDefinition trophy) {
        return Text.translatable("screen.trophies.toggle_label",
                Text.literal(trophy.title == null ? trophy.id : trophy.title), state(trophy.id));
    }

    @Override
    protected void init() {
        entries.clear();
        baseY.clear();
        int panel = Math.min(1480, width - 40);
        int left = (width - panel) / 2;
        int gap = 18;
        int colW = (panel - 48 - gap) / 2;
        globalButton = addDrawableChild(ButtonWidget.builder(globalLabel(), b -> {
            TrophySettings.toggleAll();
            b.setMessage(globalLabel());
            refreshEntryLabels();
        }).dimensions(left + 24, 92, panel - 48, 36).build());

        TrophySnapshot data = TrophyClientData.get();
        if (data != null && data.trophies != null) {
            for (int i = 0; i < data.trophies.size(); i++) {
                TrophyDefinition trophy = data.trophies.get(i);
                int col = i % 2, row = i / 2;
                int x = left + 24 + col * (colW + gap);
                int y = 148 + row * 43;
                ButtonWidget button = addDrawableChild(ButtonWidget.builder(label(trophy), b -> {
                    TrophySettings.toggle(trophy.id);
                    b.setMessage(label(trophy));
                }).dimensions(x, y, colW, 34).build());
                entries.add(button);
                baseY.add(y);
            }
            contentHeight = ((data.trophies.size() + 1) / 2) * 43;
        } else contentHeight = 0;

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(width / 2 - 100, height - 42, 200, 28).build());
    }

    private void refreshEntryLabels() {
        TrophySnapshot data = TrophyClientData.get();
        if (data == null || data.trophies == null) return;
        for (int i = 0; i < Math.min(entries.size(), data.trophies.size()); i++) {
            ((ButtonWidget) entries.get(i)).setMessage(label(data.trophies.get(i)));
        }
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        int panel = Math.min(1480, width - 40);
        int left = (width - panel) / 2;
        int top = 14, bottom = height - 12;
        c.fill(left, top, left + panel, bottom, 0xF0101723);
        c.fill(left, top, left + panel, top + 4, 0xFFFFC857);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("TrophySettings"), width / 2, 34, 0xFFFFD36B);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Fine-tune your trophy experience"), width / 2, 52, 0xFF9EADBE);
        int contentTop = 140, contentBottom = height - 54;
        int maxScroll = Math.max(0, contentHeight - (contentBottom - contentTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        c.enableScissor(left + 16, contentTop, left + panel - 16, contentBottom);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setY(baseY.get(i) - scroll);
        super.render(c, mouseX, mouseY, delta);
        c.disableScissor();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double amount) {
        int max = Math.max(0, contentHeight - (height - 194));
        scroll = Math.max(0, Math.min(max, scroll + (amount < 0 ? 42 : -42)));
        return true;
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
