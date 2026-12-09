package dev.trophies.client;

import dev.trophies.progress.TrophyDefinition;
import dev.trophies.progress.TrophySettings;
import dev.trophies.progress.TrophySnapshot;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import java.util.*;

public final class TrophiesSettingsScreen extends Screen {
    private final Screen parent;
    private final List<ClickableWidget> entries = new ArrayList<>();
    private final List<Integer> baseY = new ArrayList<>();
    private int scroll;

    public TrophiesSettingsScreen(Screen parent) {
        super(Text.translatable("screen.trophies.settings"));
        this.parent = parent;
    }

    private Text state(String id) {
        boolean off = "all".equals(id) ? TrophySettings.isDisabledAll() : TrophySettings.isDisabled(id);
        return Text.literal(off ? "OFF" : "ON");
    }
    private Text global() { return Text.literal("GLOBAL TROPHIES  •  " + state("all").getString()); }
    private Text label(TrophyDefinition t) {
        String name = t.title == null || t.title.isBlank() ? t.id : t.title;
        return Text.literal(name + "   •   " + state(t.id).getString());
    }

    @Override protected void init() {
        clearChildren(); entries.clear(); baseY.clear();
        int l = TrophyUi.left(this) + 20, inner = TrophyUi.panelWidth(this) - 40;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(global(), b -> {
            TrophySettings.toggleAll(); b.setMessage(global()); refresh();
        }).dimensions(l, 72, inner, 30).build());

        TrophySnapshot snapshot = TrophyClientData.get();
        if (snapshot != null && snapshot.trophies != null) {
            int gap = 12, cw = (inner - gap) / 2, top = 142, step = 39;
            for (int i = 0; i < snapshot.trophies.size(); i++) {
                TrophyDefinition t = snapshot.trophies.get(i);
                int x = l + (i % 2) * (cw + gap), y = top + (i / 2) * step;
                TrophyButtonWidget b = TrophyButtonWidget.trophyBuilder(label(t), btn -> {
                    TrophySettings.toggle(t.id);
                    btn.setMessage(label(t));
                }).dimensions(x, y, cw, 31).build();
                addDrawableChild(b); entries.add(b); baseY.add(y);
            }
        }

        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.literal("BACK"), b -> close())
                .dimensions(width / 2 - 90, height - 38, 180, 28).build());
    }

    private void refresh() {
        TrophySnapshot snapshot = TrophyClientData.get();
        if (snapshot == null || snapshot.trophies == null) return;
        for (int i = 0; i < Math.min(entries.size(), snapshot.trophies.size()); i++)
            ((TrophyButtonWidget) entries.get(i)).setMessage(label(snapshot.trophies.get(i)));
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        TrophyUi.frame(this, c, "TROPHY SETTINGS", "Choose which trophies are active in this world");
        int l = TrophyUi.left(this) + 12, r = TrophyUi.left(this) + TrophyUi.panelWidth(this) - 12;
        int top = 142, bottom = height - 55;
        c.fill(l, 62, r, 111, TrophyUi.CARD);
        c.drawTextWithShadow(textRenderer, "GLOBAL CONTROL", l + 12, 66, TrophyUi.GOLD);
        c.drawTextWithShadow(textRenderer, "INDIVIDUAL TROPHIES", l + 10, 123, TrophyUi.GOLD);

        int rows = (entries.size() + 1) / 2, content = rows * 39;
        int max = Math.max(0, content - (bottom - top));
        scroll = Math.max(0, Math.min(scroll, max));
        c.enableScissor(l + 3, top, r - 3, bottom);
        for (int i = 0; i < entries.size(); i++) {
            ClickableWidget b = entries.get(i);
            int y = baseY.get(i) - scroll;
            b.setY(y);
            b.visible = y >= top && y + b.getHeight() <= bottom;
            b.active = b.visible;
        }
        super.render(c, mx, my, delta);
        c.disableScissor();
        TrophyUi.scrollbar(c, r - 5, top, bottom, content, bottom - top, scroll);
    }

    @Override public boolean mouseScrolled(double x, double y, double h, double amount) {
        if (y >= 142 && y < height - 50) {
            scroll = Math.max(0, scroll + (amount < 0 ? 36 : -36));
            return true;
        }
        return super.mouseScrolled(x, y, h, amount);
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
