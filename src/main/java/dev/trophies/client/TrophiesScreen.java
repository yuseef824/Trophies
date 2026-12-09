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
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class TrophiesScreen extends Screen {
    private static final int CARD_HEIGHT = 108;
    private static final int CARD_GAP = 12;
    private TextFieldWidget search;
    private int scrollRow;
    private boolean unlockedOnly;

    public TrophiesScreen() {
        super(Text.translatable("screen.trophies.title"));
    }

    private TrophySnapshot snapshot() {
        return TrophyClientData.get();
    }

    private int columns() {
        if (width >= 1250) return 3;
        if (width >= 760) return 2;
        return 1;
    }

    private int panelWidth() {
        return Math.max(320, Math.min(1720, width - 40));
    }

    private List<TrophyDefinition> visibleTrophies() {
        TrophySnapshot data = snapshot();
        if (data == null || data.trophies == null) return List.of();
        String query = search == null ? "" : search.getText().toLowerCase(Locale.ROOT).trim();
        Set<String> unlocked = data.progress == null || data.progress.unlocked == null
                ? Set.of() : data.progress.unlocked;
        List<TrophyDefinition> result = new ArrayList<>();
        for (TrophyDefinition trophy : data.trophies) {
            boolean isUnlocked = unlocked.contains(trophy.id);
            if (unlockedOnly && !isUnlocked) continue;
            String title = trophy.title == null ? trophy.id : trophy.title;
            String description = trophy.description == null ? "" : trophy.description;
            if (!query.isBlank()
                    && !title.toLowerCase(Locale.ROOT).contains(query)
                    && !description.toLowerCase(Locale.ROOT).contains(query)
                    && !trophy.id.toLowerCase(Locale.ROOT).contains(query)) continue;
            result.add(trophy);
        }
        return result;
    }

    private String progressLabel(TrophyDefinition trophy, PlayerTrophyProgress progress) {
        if (trophy.conditions != null && !trophy.conditions.isEmpty()) {
            int complete = 0;
            for (int i = 0; i < trophy.conditions.size(); i++) {
                TrophyCondition condition = trophy.conditions.get(i);
                if (condition != null && progress.counters.getOrDefault(trophy.id + ":" + i, 0)
                        >= Math.max(1, condition.goal)) complete++;
            }
            return complete + "/" + trophy.conditions.size() + " "
                    + Text.translatable("screen.trophies.conditions").getString();
        }
        int goal = Math.max(1, trophy.goal);
        return Math.min(progress.counters.getOrDefault(trophy.id, 0), goal) + "/" + goal;
    }

    private void claimAvailableRewards() {
        TrophySnapshot current = snapshot();
        if (current == null || current.progress == null || current.trophies == null
                || current.progress.unlocked == null || client == null || client.player == null) return;
        Set<String> claimed = current.progress.claimed == null ? Set.of() : current.progress.claimed;
        for (TrophyDefinition trophy : current.trophies) {
            if (current.progress.unlocked.contains(trophy.id) && !claimed.contains(trophy.id)) {
                ClientPlayNetworking.send(new TrophyClaimPayload(trophy.id));
            }
        }
    }

    @Override
    protected void init() {
        int panel = panelWidth();
        int left = (width - panel) / 2;
        int inner = panel - 64;
        search = new TextFieldWidget(textRenderer, left + 32, 76, inner, 34,
                Text.translatable("screen.trophies.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.search_hint"));
        search.setMaxLength(80);
        addDrawableChild(search);

        int gap = 10;
        int buttonWidth = (inner - gap * 4) / 5;
        int y = 124;
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.all"), b -> {
            unlockedOnly = false;
            scrollRow = 0;
        }).dimensions(left + 32, y, buttonWidth, 38).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.unlocked"), b -> {
            unlockedOnly = true;
            scrollRow = 0;
        }).dimensions(left + 32 + buttonWidth + gap, y, buttonWidth, 38).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.settings"),
                b -> { if (client != null) client.setScreen(new TrophiesSettingsScreen(this)); })
                .dimensions(left + 32 + 2 * (buttonWidth + gap), y, buttonWidth, 38).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.claim"),
                b -> claimAvailableRewards())
                .dimensions(left + 32 + 3 * (buttonWidth + gap), y, buttonWidth, 38).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.editor.add"),
                b -> { if (client != null) client.setScreen(new TrophyEditorScreen(this)); })
                .dimensions(left + 32 + 4 * (buttonWidth + gap), y, buttonWidth, 38).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(left + panel - 188, height - 52, 156, 32).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panel = panelWidth();
        int left = (width - panel) / 2;
        context.fill(left, 18, left + panel, height - 18, 0xF0141B27);
        context.fill(left, 18, left + panel, 22, 0xFFFFC857);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("screen.trophies.heading"), width / 2, 38, 0xFFFFD76A);
        super.render(context, mouseX, mouseY, delta);

        TrophySnapshot data = snapshot();
        if (data == null || data.trophies == null) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("screen.trophies.waiting"), width / 2, height / 2, 0xFFFFFFFF);
            return;
        }

        PlayerTrophyProgress progress = data.progress == null ? new PlayerTrophyProgress() : data.progress;
        if (progress.unlocked == null) progress.unlocked = Set.of();
        if (progress.claimed == null) progress.claimed = Set.of();
        if (progress.counters == null) progress.counters = Map.of();

        List<TrophyDefinition> trophies = visibleTrophies();
        int cols = columns();
        int innerWidth = panel - 64;
        int cardWidth = (innerWidth - CARD_GAP * (cols - 1)) / cols;
        int startY = 182;
        int bottomLimit = height - 100;
        int visibleRows = Math.max(1, (bottomLimit - startY + CARD_GAP) / (CARD_HEIGHT + CARD_GAP));
        int totalRows = (trophies.size() + cols - 1) / cols;
        scrollRow = Math.max(0, Math.min(scrollRow, Math.max(0, totalRows - visibleRows)));

        int startIndex = scrollRow * cols;
        int endIndex = Math.min(trophies.size(), startIndex + visibleRows * cols);
        for (int index = startIndex; index < endIndex; index++) {
            TrophyDefinition trophy = trophies.get(index);
            int local = index - startIndex;
            int col = local % cols;
            int row = local / cols;
            int x = left + 32 + col * (cardWidth + CARD_GAP);
            int y = startY + row * (CARD_HEIGHT + CARD_GAP);
            boolean unlocked = progress.unlocked.contains(trophy.id);
            boolean claimed = progress.claimed.contains(trophy.id);
            String rarity = trophy.rarity == null ? "BRONZE" : trophy.rarity.toUpperCase(Locale.ROOT);
            int rarityColor = switch (rarity) {
                case "SILVER" -> 0xFFC8D0DA;
                case "GOLD" -> 0xFFFFD34E;
                case "PLATINUM" -> 0xFF76DDE8;
                default -> 0xFFB77A45;
            };
            int background = unlocked ? 0xFF293849 : 0xFF202B39;
            context.fill(x, y, x + cardWidth, y + CARD_HEIGHT, background);
            context.fill(x, y, x + 5, y + CARD_HEIGHT, rarityColor);

            String title = trophy.title == null ? trophy.id : trophy.title;
            String description = trophy.description == null ? "" : trophy.description;
            context.drawTextWithShadow(textRenderer,
                    textRenderer.trimToWidth(title, cardWidth - 64), x + 16, y + 12, rarityColor);
            context.drawText(textRenderer,
                    textRenderer.trimToWidth(description, cardWidth - 30), x + 16, y + 34,
                    0xFFD0D5DE, false);
            context.drawText(textRenderer,
                    Text.translatable("screen.trophies.card_progress",
                            Text.literal(rarity), Text.literal(progressLabel(trophy, progress))),
                    x + 16, y + 58, 0xFF9DA8B8, false);
            String mark = claimed ? "✓" : unlocked ? "!" : "○";
            context.drawTextWithShadow(textRenderer, mark, x + cardWidth - 28, y + 12,
                    claimed ? 0xFF69E39A : unlocked ? 0xFFFFD76A : 0xFF7D8795);
            if (trophy.reward > 0) {
                context.drawText(textRenderer, "+" + trophy.reward + " XP", x + 16, y + 82,
                        0xFFB7C1CF, false);
            }
        }

        if (trophies.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("screen.trophies.none"), width / 2, height / 2, 0xFFFFFFFF);
        }
        if (totalRows > visibleRows) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("screen.trophies.page", scrollRow + 1,
                            Math.max(1, totalRows - visibleRows + 1)),
                    width / 2, height - 68, 0xFF9DA8B8);
        } else {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable(unlockedOnly ? "screen.trophies.unlocked_heading"
                            : "screen.trophies.world_progress"),
                    width / 2, height - 68, 0xFF9DA8B8);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int cols = columns();
        int visibleRows = Math.max(1, (height - 282) / (CARD_HEIGHT + CARD_GAP));
        int rows = (visibleTrophies().size() + cols - 1) / cols;
        int max = Math.max(0, rows - visibleRows);
        scrollRow = Math.max(0, Math.min(max, scrollRow + (verticalAmount < 0 ? 1 : -1)));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
