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
    private TextFieldWidget search;
    private int scroll;
    private boolean unlockedOnly;

    public TrophiesScreen() { super(Text.translatable("screen.trophies.title")); }
    private TrophySnapshot snapshot() { return TrophyClientData.get(); }

    private List<TrophyDefinition> visibleTrophies() {
        TrophySnapshot snapshot = snapshot();
        if (snapshot == null || snapshot.trophies == null) return List.of();
        String query = search == null ? "" : search.getText().toLowerCase(Locale.ROOT);
        Set<String> unlocked = snapshot.progress == null || snapshot.progress.unlocked == null ? Set.of() : snapshot.progress.unlocked;
        List<TrophyDefinition> result = new ArrayList<>();
        for (TrophyDefinition trophy : snapshot.trophies) {
            boolean isUnlocked = unlocked.contains(trophy.id);
            if (unlockedOnly && !isUnlocked) continue;
            String title = trophy.title == null ? trophy.id : trophy.title;
            String description = trophy.description == null ? "" : trophy.description;
            if (!query.isBlank() && !title.toLowerCase(Locale.ROOT).contains(query)
                    && !description.toLowerCase(Locale.ROOT).contains(query)) continue;
            result.add(trophy);
        }
        return result;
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
        TrophySnapshot current = snapshot();
        if (current == null || current.progress == null || current.trophies == null
                || current.progress.unlocked == null || client == null || client.player == null) return;
        Set<String> claimed = current.progress.claimed == null ? Set.of() : current.progress.claimed;
        for (TrophyDefinition trophy : current.trophies)
            if (current.progress.unlocked.contains(trophy.id) && !claimed.contains(trophy.id))
                ClientPlayNetworking.send(new TrophyClaimPayload(trophy.id));
    }

    @Override protected void init() {
        int panelWidth = Math.min(1440, this.width - 48);
        int left = (this.width - panelWidth) / 2;
        search = new TextFieldWidget(textRenderer, left + 32, 70, panelWidth - 64, 28, Text.translatable("screen.trophies.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.search_hint"));
        addDrawableChild(search);
        int buttonGap = 10;
        int buttonY = 112;
        int buttonWidth = (panelWidth - 64 - buttonGap * 4) / 5;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.all"), b -> { unlockedOnly = false; scroll = 0; })
                .dimensions(left + 32, buttonY, buttonWidth, 30).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.unlocked"), b -> { unlockedOnly = true; scroll = 0; })
                .dimensions(left + 32 + (buttonWidth + buttonGap), buttonY, buttonWidth, 30).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.settings"),
                b -> { if (client != null) client.setScreen(new TrophiesSettingsScreen(this)); })
                .dimensions(left + 32 + 2 * (buttonWidth + buttonGap), buttonY, buttonWidth, 30).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.claim"), b -> claimAvailableRewards())
                .dimensions(left + 32 + 3 * (buttonWidth + buttonGap), buttonY, buttonWidth, 30).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.editor.add"),
                b -> { if (client != null) client.setScreen(new TrophyEditorScreen(this)); })
                .dimensions(left + 32 + 4 * (buttonWidth + buttonGap), buttonY, buttonWidth, 30).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(left + panelWidth - 180, this.height - 48, 148, 30).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelWidth = Math.min(1440, this.width - 48);
        int left = (this.width - panelWidth) / 2;
        context.fill(left, 20, left + panelWidth, this.height - 20, 0xF0141B27);
        context.fill(left, 20, left + panelWidth, 23, 0xFFFFC857);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.heading"), this.width / 2, 34, 0xFFFFD76A);
        super.render(context, mouseX, mouseY, delta);
        TrophySnapshot snapshot = snapshot();
        if (snapshot == null) {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.waiting"), this.width / 2, 125, 0xFFFFFFFF);
            return;
        }
        PlayerTrophyProgress progress = snapshot.progress == null ? new PlayerTrophyProgress() : snapshot.progress;
        if (progress.unlocked == null) progress.unlocked = Set.of();
        if (progress.claimed == null) progress.claimed = Set.of();
        if (progress.counters == null) progress.counters = Map.of();
        List<TrophyDefinition> trophies = visibleTrophies();
        int y = 170, shown = 0;
        for (int i = scroll; i < trophies.size(); i++) {
            TrophyDefinition trophy = trophies.get(i);
            if (y > this.height - 112) break;
            boolean unlocked = progress.unlocked.contains(trophy.id);
            boolean claimed = progress.claimed.contains(trophy.id);
            String rarity = trophy.rarity == null ? "BRONZE" : trophy.rarity.toUpperCase(Locale.ROOT);
            int color = switch (rarity) {
                case "SILVER" -> 0xFFC8D0DA; case "GOLD" -> 0xFFFFD34E; case "PLATINUM" -> 0xFF76DDE8; default -> 0xFFB77A45;
            };
            context.fill(left + 24, y - 6, left + panelWidth - 24, y + 62, 0xFF222C3A);
            context.fill(left + 24, y - 6, left + 29, y + 62, color);
            context.drawTextWithShadow(textRenderer, trophy.title == null ? trophy.id : trophy.title, left + 40, y + 2, color);
            context.drawText(textRenderer, trophy.description == null ? "" : trophy.description, left + 40, y + 20, 0xFFD0D5DE, false);
            context.drawText(textRenderer, Text.translatable("screen.trophies.row", Text.literal(rarity),
                    Text.literal(progressLabel(trophy, progress)), Text.literal(String.valueOf(trophy.reward))),
                    left + 40, y + 40, 0xFF9DA8B8, false);
            String mark = claimed ? "â" : unlocked ? "!" : "â";
            context.drawTextWithShadow(textRenderer, mark, left + panelWidth - 52, y + 18,
                    claimed ? 0xFF69E39A : unlocked ? 0xFFFFD76A : 0xFF7D8795);
            y += 72; shown++;
        }
        if (shown == 0) context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.none"), this.width / 2, 125, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable(unlockedOnly ? "screen.trophies.unlocked_heading" : "screen.trophies.world_progress"),
                this.width / 2, this.height - 68, 0xFF9DA8B8);
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int max = Math.max(0, visibleTrophies().size() - Math.max(1, (this.height - 270) / 72));
        scroll = Math.max(0, Math.min(max, scroll + (verticalAmount < 0 ? 1 : -1)));
        return true;
    }
    @Override public boolean shouldPause() { return false; }
}
