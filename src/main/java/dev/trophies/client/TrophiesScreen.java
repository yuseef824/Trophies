package dev.trophies.client;

import dev.trophies.network.TrophyClaimPayload;
import dev.trophies.progress.PlayerTrophyProgress;
import dev.trophies.progress.TrophyCondition;
import dev.trophies.progress.TrophyDefinition;
import dev.trophies.progress.TrophySnapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import java.util.*;
import java.util.Locale;

public final class TrophiesScreen extends Screen {
    private TextFieldWidget search;
    private int scrollPx;
    private boolean unlockedOnly;
    private boolean compact;

    public TrophiesScreen() { super(Text.translatable("screen.trophies.title")); }
    private TrophySnapshot snapshot() { return TrophyClientData.get(); }

    private List<TrophyDefinition> visibleTrophies() {
        TrophySnapshot d = snapshot();
        if (d == null || d.trophies == null) return List.of();
        String q = search == null ? "" : search.getText().toLowerCase(Locale.ROOT).trim();
        Set<String> done = d.progress == null || d.progress.unlocked == null ? Set.of() : d.progress.unlocked;
        List<TrophyDefinition> out = new ArrayList<>();
        for (TrophyDefinition t : d.trophies) {
            if (unlockedOnly && !done.contains(t.id)) continue;
            String n = t.title == null ? t.id : t.title, desc = t.description == null ? "" : t.description;
            if (!q.isEmpty() && !n.toLowerCase(Locale.ROOT).contains(q)
                    && !desc.toLowerCase(Locale.ROOT).contains(q)
                    && !t.id.toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(t);
        }
        return out;
    }

    private Item iconFor(TrophyDefinition t) {
        String id = t.id == null ? "" : t.id.toLowerCase(Locale.ROOT);
        if (id.contains("diamond")) return Items.DIAMOND;
        if (id.contains("iron")) return Items.IRON_INGOT;
        if (id.contains("gold")) return Items.GOLD_INGOT;
        if (id.contains("wood") || id.contains("log")) return Items.OAK_LOG;
        if (id.contains("stone")) return Items.COBBLESTONE;
        if (id.contains("zombie")) return Items.ZOMBIE_HEAD;
        if (id.contains("skeleton")) return Items.SKELETON_SKULL;
        if (id.contains("creeper")) return Items.CREEPER_HEAD;
        if (id.contains("dragon") || id.contains("end")) return Items.DRAGON_HEAD;
        if (id.contains("nether")) return Items.NETHER_STAR;
        if (id.contains("farm")) return Items.WHEAT;
        if (id.contains("craft")) return Items.CRAFTING_TABLE;
        if (id.contains("enchant")) return Items.ENCHANTING_TABLE;
        if (id.contains("build")) return Items.BRICKS;
        if (id.contains("explor")) return Items.COMPASS;
        return Items.TOTEM_OF_UNDYING;
    }

    private String progressLabel(TrophyDefinition t, PlayerTrophyProgress p) {
        if (t.conditions != null && !t.conditions.isEmpty()) {
            int done = 0;
            for (int i = 0; i < t.conditions.size(); i++) {
                TrophyCondition condition = t.conditions.get(i);
                if (condition != null && p.counters.getOrDefault(t.id + ":" + i, 0) >= Math.max(1, condition.goal)) done++;
            }
            return done + "/" + t.conditions.size() + " conditions";
        }
        int goal = Math.max(1, t.goal);
        return Math.min(p.counters.getOrDefault(t.id, 0), goal) + "/" + goal;
    }

    private void claim() {
        TrophySnapshot d = snapshot();
        if (d == null || d.progress == null || d.trophies == null || client == null || client.player == null) return;
        Set<String> claimed = d.progress.claimed == null ? Set.of() : d.progress.claimed;
        for (TrophyDefinition t : d.trophies)
            if (d.progress.unlocked != null && d.progress.unlocked.contains(t.id) && !claimed.contains(t.id))
                ClientPlayNetworking.send(new TrophyClaimPayload(t.id));
    }

    private void openSettings() { if (client != null) client.setScreen(new TrophiesSettingsScreen(this)); }
    private void openCreate() { if (client != null) client.setScreen(new TrophyEditorScreen(this)); }

    @Override protected void init() {
        clearChildren();
        int l = TrophyUi.left(this) + 20, inner = TrophyUi.panelWidth(this) - 40;
        compact = inner < 800;
        search = new TextFieldWidget(textRenderer, l, 65, inner, 27, Text.translatable("screen.trophies.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.search_hint"));
        search.setMaxLength(80);
        search.setChangedListener(s -> scrollPx = 0);
        addDrawableChild(search);

        if (!compact) {
            int gap = 9, bw = (inner - gap * 4) / 5, y = 105;
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.all"), b -> { unlockedOnly = false; scrollPx = 0; })
                    .dimensions(l, y, bw, 28).build());
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.unlocked"), b -> { unlockedOnly = true; scrollPx = 0; })
                    .dimensions(l + bw + gap, y, bw, 28).build());
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.settings"), b -> openSettings())
                    .dimensions(l + 2 * (bw + gap), y, bw, 28).build());
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.claim"), b -> claim())
                    .dimensions(l + 3 * (bw + gap), y, bw, 28).build());
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.editor.add"), b -> openCreate())
                    .dimensions(l + 4 * (bw + gap), y, bw, 28).build());
        } else {
            int gap = 8, bw = (inner - gap * 2) / 3, y = 101;
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.all"), b -> { unlockedOnly = false; scrollPx = 0; })
                    .dimensions(l, y, bw, 27).build());
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.unlocked"), b -> { unlockedOnly = true; scrollPx = 0; })
                    .dimensions(l + bw + gap, y, bw, 27).build());
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.settings"), b -> openSettings())
                    .dimensions(l + 2 * (bw + gap), y, bw, 27).build());
            int half = (inner - gap) / 2;
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.claim"), b -> claim())
                    .dimensions(l, y + 34, half, 27).build());
            addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.editor.add"), b -> openCreate())
                    .dimensions(l + half + gap, y + 34, half, 27).build());
        }

        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.literal("DONE"), b -> close())
                .dimensions(width / 2 - 82, height - 37, 164, 28).build());
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        TrophyUi.frame(this, c, "TROPHY COLLECTION", "Track your milestones  •  Earn rewards  •  Build your collection");
        super.render(c, mx, my, delta);

        TrophySnapshot d = snapshot();
        if (d == null || d.trophies == null) {
            c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.waiting"), width / 2, height / 2, TrophyUi.TEXT);
            return;
        }
        PlayerTrophyProgress p = d.progress == null ? new PlayerTrophyProgress() : d.progress;
        if (p.unlocked == null) p.unlocked = Set.of();
        if (p.claimed == null) p.claimed = Set.of();
        if (p.counters == null) p.counters = Map.of();

        List<TrophyDefinition> trophies = visibleTrophies();
        int l = TrophyUi.left(this), w = TrophyUi.panelWidth(this), inner = w - 40;
        int cols = inner >= 1300 ? 5 : inner >= 850 ? 4 : inner >= 620 ? 3 : 2;
        int gap = 10, cardW = (inner - gap * (cols - 1)) / cols, cardH = 76;
        int top = compact ? 174 : 145, bottom = height - 76, rowStep = cardH + gap;
        int rows = (trophies.size() + cols - 1) / cols, viewH = Math.max(1, bottom - top);
        int contentH = rows * rowStep, maxScroll = Math.max(0, contentH - viewH);
        scrollPx = Math.max(0, Math.min(scrollPx, maxScroll));

        c.fill(l + 12, top - 8, l + w - 12, bottom + 2, TrophyUi.CARD);
        c.fill(l + 12, top - 8, l + w - 12, top - 6, TrophyUi.EDGE);
        c.enableScissor(l + 12, top, l + w - 12, bottom);
        for (int i = 0; i < trophies.size(); i++) {
            TrophyDefinition t = trophies.get(i);
            int row = i / cols, col = i % cols;
            int y = top + row * rowStep - scrollPx, x = l + 20 + col * (cardW + gap);
            if (y + cardH < top || y > bottom) continue;
            boolean unlocked = p.unlocked.contains(t.id);
            String rarity = t.rarity == null ? "BRONZE" : t.rarity.toUpperCase(Locale.ROOT);
            int rarityColor = switch (rarity) {
                case "SILVER" -> 0xFFC9D5E2;
                case "GOLD" -> 0xFFFFD36B;
                case "PLATINUM" -> 0xFF78DDE8;
                default -> 0xFFCD9360;
            };
            c.fill(x, y, x + cardW, y + cardH, unlocked ? 0xFF20384A : 0xFF18283A);
            c.fill(x, y, x + cardW, y + 3, rarityColor);
            c.fill(x + 7, y + 9, x + 53, y + cardH - 9, 0xFF0C1723);
            c.drawItem(new ItemStack(iconFor(t)), x + 21, y + 29);
            int tx = x + 61, tw = cardW - 70;
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(t.title == null ? t.id : t.title, tw), tx, y + 9, rarityColor);
            c.drawText(textRenderer, textRenderer.trimToWidth(t.description == null ? "" : t.description, tw), tx, y + 24, TrophyUi.TEXT, false);
            c.drawText(textRenderer, rarity + "  •  " + progressLabel(t, p), tx, y + 41, TrophyUi.MUTED, false);
            if (t.reward > 0) c.drawText(textRenderer, "+" + t.reward + " XP", tx, y + 56, TrophyUi.GOLD, false);
            c.drawTextWithShadow(textRenderer, unlocked ? "✓" : "○", x + cardW - 14, y + 7, unlocked ? TrophyUi.TEAL : rarityColor);
        }
        c.disableScissor();

        if (trophies.isEmpty())
            c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.none"), width / 2, (top + bottom) / 2, TrophyUi.MUTED);

        int count = p.unlocked.size(), total = d.trophies.size(), barX = l + 20, barW = inner, barY = height - 57;
        c.fill(barX, barY - 18, barX + barW, barY + 10, TrophyUi.CARD);
        c.drawTextWithShadow(textRenderer, "WORLD PROGRESS", barX + 10, barY - 12, TrophyUi.GOLD);
        String status = count + " / " + total + " UNLOCKED";
        c.drawText(textRenderer, status, barX + barW - textRenderer.getWidth(status) - 10, barY - 12, TrophyUi.TEXT, false);
        c.fill(barX + 10, barY + 2, barX + barW - 10, barY + 6, 0xFF34475B);
        if (total > 0) c.fill(barX + 10, barY + 2,
                barX + 10 + (int) ((barW - 20) * Math.min(1f, count / (float) total)), barY + 6, TrophyUi.GOLD);
        TrophyUi.scrollbar(c, l + w - 16, top, bottom, contentH, viewH, scrollPx);
    }

    @Override public boolean mouseScrolled(double x, double y, double h, double amount) {
        int inner = TrophyUi.panelWidth(this) - 40;
        int cols = inner >= 1300 ? 5 : inner >= 850 ? 4 : inner >= 620 ? 3 : 2;
        int rows = (visibleTrophies().size() + cols - 1) / cols;
        int top = compact ? 174 : 145, bottom = height - 76;
        int max = Math.max(0, rows * 86 - Math.max(1, bottom - top));
        if (y >= top && y <= bottom) {
            scrollPx = Math.max(0, Math.min(max, scrollPx + (amount < 0 ? 32 : -32)));
            return true;
        }
        return super.mouseScrolled(x, y, h, amount);
    }

    @Override public boolean shouldPause() { return false; }
}
