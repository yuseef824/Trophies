package dev.trophies.client;

import dev.trophies.network.TrophyClaimPayload;
import dev.trophies.progress.PlayerTrophyProgress;
import dev.trophies.progress.TrophyCondition;
import dev.trophies.progress.TrophyDefinition;
import dev.trophies.progress.TrophySnapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class TrophiesScreen extends Screen {
    private TextFieldWidget search;
    private int scrollRow;
    private boolean unlockedOnly;

    public TrophiesScreen() { super(Text.translatable("screen.trophies.title")); }

    private TrophySnapshot snapshot() { return TrophyClientData.get(); }

    private int panelWidth() { return Math.max(300, Math.min(1560, width - 36)); }

    private List<TrophyDefinition> visibleTrophies() {
        TrophySnapshot data = snapshot();
        if (data == null || data.trophies == null) return List.of();
        String query = search == null ? "" : search.getText().toLowerCase(Locale.ROOT).trim();
        Set<String> unlocked = data.progress == null || data.progress.unlocked == null ? Set.of() : data.progress.unlocked;
        List<TrophyDefinition> result = new ArrayList<>();
        for (TrophyDefinition trophy : data.trophies) {
            boolean done = unlocked.contains(trophy.id);
            if (unlockedOnly && !done) continue;
            String title = trophy.title == null ? trophy.id : trophy.title;
            String desc = trophy.description == null ? "" : trophy.description;
            if (!query.isBlank() && !title.toLowerCase(Locale.ROOT).contains(query)
                    && !desc.toLowerCase(Locale.ROOT).contains(query)
                    && !trophy.id.toLowerCase(Locale.ROOT).contains(query)) continue;
            result.add(trophy);
        }
        return result;
    }

    private Item iconFor(TrophyDefinition trophy) {
        String id = trophy.id == null ? "" : trophy.id.toLowerCase(Locale.ROOT);
        if (id.contains("diamond")) return Items.DIAMOND;
        if (id.contains("iron")) return Items.IRON_INGOT;
        if (id.contains("gold")) return Items.GOLD_INGOT;
        if (id.contains("wood") || id.contains("log")) return Items.OAK_LOG;
        if (id.contains("stone") || id.contains("cobble")) return Items.COBBLESTONE;
        if (id.contains("zombie")) return Items.ZOMBIE_HEAD;
        if (id.contains("skeleton") || id.contains("bone")) return Items.SKELETON_SKULL;
        if (id.contains("creeper")) return Items.CREEPER_HEAD;
        if (id.contains("dragon") || id.contains("end")) return Items.DRAGON_HEAD;
        if (id.contains("nether")) return Items.NETHER_STAR;
        if (id.contains("farm") || id.contains("crop")) return Items.WHEAT;
        if (id.contains("craft")) return Items.CRAFTING_TABLE;
        if (id.contains("enchant")) return Items.ENCHANTING_TABLE;
        if (id.contains("build")) return Items.BRICKS;
        if (id.contains("explor")) return Items.COMPASS;
        if (id.contains("fish")) return Items.FISHING_ROD;
        return Items.TOTEM_OF_UNDYING;
    }

    private String progressLabel(TrophyDefinition trophy, PlayerTrophyProgress progress) {
        if (trophy.conditions != null && !trophy.conditions.isEmpty()) {
            int complete = 0;
            for (int i = 0; i < trophy.conditions.size(); i++) {
                TrophyCondition condition = trophy.conditions.get(i);
                if (condition != null && progress.counters.getOrDefault(trophy.id + ":" + i, 0) >= Math.max(1, condition.goal)) complete++;
            }
            return complete + "/" + trophy.conditions.size() + " " + Text.translatable("screen.trophies.conditions").getString();
        }
        int goal = Math.max(1, trophy.goal);
        return Math.min(progress.counters.getOrDefault(trophy.id, 0), goal) + "/" + goal;
    }

    private void claimAvailableRewards() {
        TrophySnapshot data = snapshot();
        if (data == null || data.progress == null || data.trophies == null || data.progress.unlocked == null || client == null || client.player == null) return;
        Set<String> claimed = data.progress.claimed == null ? Set.of() : data.progress.claimed;
        for (TrophyDefinition trophy : data.trophies) {
            if (data.progress.unlocked.contains(trophy.id) && !claimed.contains(trophy.id)) ClientPlayNetworking.send(new TrophyClaimPayload(trophy.id));
        }
    }

    @Override
    protected void init() {
        int panel = panelWidth();
        int left = (width - panel) / 2;
        int inner = panel - 48;
        search = new TextFieldWidget(textRenderer, left + 24, 72, inner, 30, Text.translatable("screen.trophies.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.search_hint"));
        search.setMaxLength(80);
        search.setChangedListener(s -> scrollRow = 0);
        addDrawableChild(search);

        int gap = 10;
        int actionW = (inner - gap * 2) / 3;
        int y = 112;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.settings"),
                b -> { if (client != null) client.setScreen(new TrophiesSettingsScreen(this)); })
                .dimensions(left + 24, y, actionW, 32).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.claim"), b -> claimAvailableRewards())
                .dimensions(left + 24 + actionW + gap, y, actionW, 32).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.editor.add"),
                b -> { if (client != null) client.setScreen(new TrophyEditorScreen(this)); })
                .dimensions(left + 24 + 2 * (actionW + gap), y, actionW, 32).build());

        int filterY = 150;
        int filterW = (inner - gap) / 2;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.all"), b -> { unlockedOnly = false; scrollRow = 0; })
                .dimensions(left + 24, filterY, filterW, 26).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.unlocked"), b -> { unlockedOnly = true; scrollRow = 0; })
                .dimensions(left + 24 + filterW + gap, filterY, filterW, 26).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.done"), b -> close())
                .dimensions(width / 2 - 82, height - 42, 164, 28).build());
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        int panel = panelWidth(), left = (width - panel) / 2;
        c.fill(left, 14, left + panel, height - 12, 0xF0101723);
        c.fill(left, 14, left + panel, 18, 0xFFFFC857);
        c.fill(left + 18, 20, left + panel - 18, height - 58, 0xFF151F2D);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("TrophyCollection"), width / 2, 30, 0xFFFFD36B);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Track, earn and show what you've achieved"), width / 2, 47, 0xFF9EADBE);
        super.render(c, mouseX, mouseY, delta);

        TrophySnapshot data = snapshot();
        if (data == null || data.trophies == null) {
            c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.waiting"), width / 2, height / 2, 0xFFFFFFFF);
            return;
        }
        PlayerTrophyProgress progress = data.progress == null ? new PlayerTrophyProgress() : data.progress;
        if (progress.unlocked == null) progress.unlocked = Set.of();
        if (progress.claimed == null) progress.claimed = Set.of();
        if (progress.counters == null) progress.counters = Map.of();

        List<TrophyDefinition> trophies = visibleTrophies();
        int inner = panel - 48, gap = 12;
        int cols = width >= 900 ? 3 : width >= 720 ? 2 : 1;
        int cardW = (inner - gap * (cols - 1)) / cols;
        int cardH = Math.max(66, Math.min(88, (height - 270) / 3));
        int startY = 190, bottom = height - 88;
        int rowsVisible = Math.max(1, (bottom - startY + gap) / (cardH + gap));
        int totalRows = (trophies.size() + cols - 1) / cols;
        scrollRow = Math.max(0, Math.min(scrollRow, Math.max(0, totalRows - rowsVisible)));
        int start = scrollRow * cols, end = Math.min(trophies.size(), start + rowsVisible * cols);

        c.enableScissor(left + 20, startY - 2, left + panel - 20, bottom);
        for (int i = start; i < end; i++) {
            TrophyDefinition t = trophies.get(i);
            int local = i - start, col = local % cols, row = local / cols;
            int x = left + 24 + col * (cardW + gap), y = startY + row * (cardH + gap);
            boolean unlocked = progress.unlocked.contains(t.id);
            boolean claimed = progress.claimed.contains(t.id);
            String rarity = t.rarity == null ? "BRONZE" : t.rarity.toUpperCase(Locale.ROOT);
            int rarityColor = switch (rarity) {
                case "SILVER" -> 0xFFC9D2DE;
                case "GOLD" -> 0xFFFFD36B;
                case "PLATINUM" -> 0xFF75DCE7;
                default -> 0xFFB77A45;
            };
            c.fill(x, y, x + cardW, y + cardH, unlocked ? 0xFF24364A : 0xFF1B2939);
            c.fill(x, y, x + 4, y + cardH, rarityColor);
            c.fill(x + 10, y + 9, x + 54, y + cardH - 9, 0xFF111B28);
            c.drawItem(new ItemStack(iconFor(t)), x + 22, y + (cardH - 16) / 2);
            int tx = x + 64, textW = cardW - 76;
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(t.title == null ? t.id : t.title, textW), tx, y + 9, rarityColor);
            c.drawText(textRenderer, textRenderer.trimToWidth(t.description == null ? "" : t.description, textW), tx, y + 26, 0xFFD0D8E3, false);
            c.drawText(textRenderer, Text.literal(rarity + "  •  " + progressLabel(t, progress)), tx, y + 43, 0xFF9EADBE, false);
            if (t.reward > 0) c.drawText(textRenderer, "+" + t.reward + " XP", tx, y + cardH - 17, 0xFFFFD36B, false);
            c.drawTextWithShadow(textRenderer, claimed ? "✓" : unlocked ? "★" : "○", x + cardW - 17, y + 8, claimed ? 0xFF70E0A0 : rarityColor);
        }
        c.disableScissor();
        if (trophies.isEmpty()) c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.none"), width / 2, height / 2, 0xFFFFFFFF);

        int unlockedCount = progress.unlocked.size();
        int total = data.trophies.size();
        float pct = total == 0 ? 0 : Math.min(1f, unlockedCount / (float) total);
        int barX = left + 28, barW = panel - 56, barY = height - 73;
        c.drawTextWithShadow(textRenderer, Text.translatable("screen.trophies.world_progress"), barX, barY - 14, 0xFFE8D7B0);
        c.drawText(textRenderer, unlockedCount + " / " + total + " Trophies Unlocked", barX + barW - 190, barY - 14, 0xFFB8C4D3, false);
        c.fill(barX, barY, barX + barW, barY + 7, 0xFF344253);
        c.fill(barX, barY, barX + Math.round(barW * pct), barY + 7, 0xFFFFC857);
    }

    @Override public boolean mouseScrolled(double x, double y, double h, double amount) {
        int cols = width >= 900 ? 3 : width >= 720 ? 2 : 1;
        int cardH = Math.max(66, Math.min(88, (height - 270) / 3));
        int visible = Math.max(1, (height - 278) / (cardH + 12));
        int rows = (visibleTrophies().size() + cols - 1) / cols;
        scrollRow = Math.max(0, Math.min(Math.max(0, rows - visible), scrollRow + (amount < 0 ? 1 : -1)));
        return true;
    }
    @Override public boolean shouldPause() { return false; }
}
