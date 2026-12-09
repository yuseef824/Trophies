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
    private int scroll, contentBottom;

    public TrophiesSettingsScreen(Screen parent) {
        super(Text.translatable("screen.trophies.settings"));
        this.parent = parent;
    }

    private Text state(String id) {
        boolean disabled = "all".equals(id) ? TrophySettings.isDisabledAll() : TrophySettings.isDisabled(id);
        return Text.translatable(disabled ? "screen.trophies.state.off" : "screen.trophies.state.on");
    }

    private Text globalLabel() { return Text.translatable("screen.trophies.disable_all", state("all")); }
    private Text label(TrophyDefinition t) {
        return Text.translatable("screen.trophies.toggle_label", Text.literal(t.title == null ? t.id : t.title), state(t.id));
    }

    @Override
    protected void init() {
        entries.clear();
        baseY.clear();
        int panel = Math.max(320, Math.min(1480, width - 32)), left = (width - panel) / 2;
        int inner = panel - 56, gap = 16, colW = (inner - gap) / 2;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(globalLabel(), b -> {
            TrophySettings.toggleAll();
            b.setMessage(globalLabel());
            refreshEntryLabels();
        }).dimensions(left + 28, 112, inner, 40).build());

        TrophySnapshot data = TrophyClientData.get();
        if (data != null && data.trophies != null) {
            for (int i = 0; i < data.trophies.size(); i++) {
                TrophyDefinition t = data.trophies.get(i);
                int col = i % 2, row = i / 2;
                int x = left + 28 + col * (colW + gap), y = 174 + row * 48;
                ButtonWidget b = addDrawableChild(TrophyButtonWidget.trophyBuilder(label(t), btn -> {
                    TrophySettings.toggle(t.id);
                    btn.setMessage(label(t));
                }).dimensions(x, y, colW, 38).build());
                entries.add(b);
                baseY.add(y);
            }
            contentBottom = 174 + ((data.trophies.size() + 1) / 2) * 48;
        } else {
            contentBottom = 174;
        }
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.done"), b -> close())
                .dimensions(width / 2 - 100, height - 46, 200, 34).build());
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
        int panel = Math.max(320, Math.min(1480, width - 32)), left = (width - panel) / 2;
        c.fill(left, 12, left + panel, height - 10, 0xF0101723);
        c.fill(left, 12, left + panel, 17, 0xFFFFC857);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("TROPHY SETTINGS"), width / 2, 34, 0xFFFFD36B);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Enable or disable the full collection or individual trophies"), width / 2, 54, 0xFFB8C4D3);
        c.fill(left + 20, 82, left + panel - 20, 160, 0xFF172333);
        c.drawTextWithShadow(textRenderer, Text.literal("GLOBAL SETTINGS"), left + 34, 91, 0xFFFFD36B);
        int top = 174, bottom = height - 60;
        int maxScroll = Math.max(0, contentBottom - bottom);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        for (int i = 0; i < entries.size(); i++) {
            ClickableWidget w = entries.get(i);
            int y = baseY.get(i) - scroll;
            w.setY(y);
            w.visible = y >= top && y + w.getHeight() <= bottom;
        }
        c.enableScissor(left + 18, top, left + panel - 18, bottom);
        super.render(c, mouseX, mouseY, delta);
        c.disableScissor();
        c.drawTextWithShadow(textRenderer, Text.literal("INDIVIDUAL TROPHIES"), left + 28, 164, 0xFFFFD36B);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double amount) {
        if (y >= 174 && y < height - 58) {
            scroll = Math.max(0, scroll + (amount < 0 ? 44 : -44));
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, amount);
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}