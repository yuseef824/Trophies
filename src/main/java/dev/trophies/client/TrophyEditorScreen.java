package dev.trophies.client;

import com.google.gson.Gson;
import dev.trophies.network.TrophyCreatePayload;
import dev.trophies.progress.TrophyCondition;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TrophyEditorScreen extends Screen {
    private static final Gson GSON = new Gson();
    private static final String[] EVENTS = {"block_break", "entity_kill", "world_join"};
    private static final String[] EVENT_LABELS = {"Break block", "Defeat mob", "Join world"};
    private static final String[] RARITIES = {"BRONZE", "SILVER", "GOLD", "PLATINUM"};
    private static final String[] RARITY_LABELS = {"Bronze", "Silver", "Gold", "Platinum"};
    private final Screen parent;
    private TextFieldWidget title, description, target1, goal1, target2, goal2, reward;
    private ButtonWidget event1Button, event2Button, rarityButton, modeButton;
    private int event1Index, event2Index, rarityIndex, modeIndex;
    private boolean secondCondition;
    private TextFieldWidget activeTarget;
    private List<String> suggestions = List.of();
    private int suggestionX, suggestionY, suggestionWidth;

    public TrophyEditorScreen(Screen parent) {
        super(Text.translatable("screen.trophies.editor"));
        this.parent = parent;
    }

    @Override protected void init() {
        clearChildren();
        int panel = Math.min(900, width - 40);
        int left = (width - panel) / 2;
        int col = (panel - 54) / 2;
        int x1 = left + 27, x2 = x1 + col + 24;
        int top = Math.max(42, height / 2 - 220);

        title = field(x1, top + 36, col, "Trophy name", 48);
        description = field(x1, top + 96, col, "Description", 120);
        reward = field(x1, top + 156, col, "XP reward (0–10000)", 6);
        reward.setText("25");

        event1Button = addDrawableChild(ButtonWidget.builder(eventText(0), b -> {
            event1Index = (event1Index + 1) % EVENTS.length;
            b.setMessage(eventText(0)); refreshSuggestions();
        }).dimensions(x2, top + 36, col, 24).build());
        target1 = field(x2, top + 94, col, "Search block / mob name…", 80);
        target1.setChangedListener(s -> { activeTarget = target1; refreshSuggestions(); });
        goal1 = field(x2, top + 154, 110, "Goal", 6);
        goal1.setText("1");
        addDrawableChild(ButtonWidget.builder(Text.literal("+ Add another condition"), b -> {
            secondCondition = !secondCondition;
            b.setMessage(Text.literal(secondCondition ? "− Remove condition 2" : "+ Add another condition"));
            updateSecondVisibility();
        }).dimensions(x2, top + 190, col, 24).build());
        event2Button = addDrawableChild(ButtonWidget.builder(eventText(1), b -> {
            event2Index = (event2Index + 1) % EVENTS.length;
            b.setMessage(eventText(1)); refreshSuggestions();
        }).dimensions(x2, top + 226, col, 24).build());
        target2 = field(x2, top + 258, col, "Search block / mob name…", 80);
        target2.setChangedListener(s -> { activeTarget = target2; refreshSuggestions(); });
        goal2 = field(x2, top + 290, 110, "Goal", 6);
        goal2.setText("1");
        rarityButton = addDrawableChild(ButtonWidget.builder(rarityText(), b -> {
            rarityIndex = (rarityIndex + 1) % RARITIES.length; b.setMessage(rarityText());
        }).dimensions(x1, top + 214, col, 24).build());
        modeButton = addDrawableChild(ButtonWidget.builder(modeText(), b -> {
            modeIndex = 1 - modeIndex; b.setMessage(modeText());
        }).dimensions(x1, top + 250, col, 24).build());
        updateSecondVisibility();

        int bottom = Math.min(height - 38, top + 350);
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.editor.create"), b -> create())
                .dimensions(x1, bottom, col, 28).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.back"), b -> close())
                .dimensions(x2, bottom, col, 28).build());
    }

    private TextFieldWidget field(int x, int y, int w, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 22, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint)); f.setMaxLength(max); addDrawableChild(f); return f;
    }
    private Text eventText(int i) { return Text.literal((i == 0 ? "CONDITION 1  ·  " : "CONDITION 2  ·  ") + EVENT_LABELS[i == 0 ? event1Index : event2Index]); }
    private Text rarityText() { return Text.literal("RARITY  ·  " + RARITY_LABELS[rarityIndex]); }
    private Text modeText() { return Text.literal("LOGIC  ·  " + (modeIndex == 0 ? "ALL conditions (AND)" : "ANY condition (OR)")); }

    private void updateSecondVisibility() {
        if (event2Button == null) return;
        event2Button.visible = secondCondition; target2.visible = secondCondition; goal2.visible = secondCondition;
    }

    private void refreshSuggestions() {
        if (activeTarget == null || activeTarget.getText().isBlank()) { suggestions = List.of(); return; }
        String q = activeTarget.getText().toLowerCase(Locale.ROOT);
        boolean blocks = activeTarget == target1 ? event1Index == 0 : event2Index == 0;
        boolean entities = activeTarget == target1 ? event1Index == 1 : event2Index == 1;
        if (!blocks && !entities) { suggestions = List.of(); return; }
        Iterable<Identifier> ids = blocks ? Registries.BLOCK.getIds() : Registries.ENTITY_TYPE.getIds();
        List<String> found = new ArrayList<>();
        for (Identifier id : ids) {
            String full = id.toString();
            if (full.toLowerCase(Locale.ROOT).contains(q) || id.getPath().toLowerCase(Locale.ROOT).contains(q)) {
                found.add(full); if (found.size() == 7) break;
            }
        }
        suggestions = found;
        suggestionX = activeTarget.getX(); suggestionY = activeTarget.getY() + 24; suggestionWidth = activeTarget.getWidth();
    }

    @Override public void tick() { super.tick(); if (activeTarget != null && !activeTarget.isFocused()) activeTarget = null; }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        int panel = Math.min(900, width - 40), left = (width - panel) / 2;
        int top = Math.max(42, height / 2 - 220);
        c.fill(left, top, left + panel, Math.min(height - 18, top + 398), 0xF0141B27);
        c.fill(left, top, left + panel, top + 3, 0xFFFFC857);
        c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.editor.heading"), width / 2, top + 12, 0xFFFFD76A);
        c.drawTextWithShadow(textRenderer, Text.literal("TROPHY DETAILS"), left + 27, top + 25, 0xFF9EABC0);
        c.drawTextWithShadow(textRenderer, Text.literal("CONDITIONS"), left + panel / 2 + 12, top + 25, 0xFF9EABC0);
        super.render(c, mx, my, delta);
        if (!suggestions.isEmpty() && activeTarget != null && activeTarget.isFocused()) {
            int h = suggestions.size() * 20;
            c.fill(suggestionX, suggestionY, suggestionX + suggestionWidth, suggestionY + h, 0xFF101722);
            c.fill(suggestionX, suggestionY, suggestionX + 2, suggestionY + h, 0xFFFFC857);
            for (int i = 0; i < suggestions.size(); i++) {
                int y = suggestionY + i * 20;
                if (mx >= suggestionX && mx <= suggestionX + suggestionWidth && my >= y && my < y + 20)
                    c.fill(suggestionX + 2, y, suggestionX + suggestionWidth, y + 20, 0xFF35445A);
                c.drawTextWithShadow(textRenderer, Text.literal(suggestions.get(i)), suggestionX + 9, y + 6, 0xFFE8EDF5);
            }
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && activeTarget != null && activeTarget.isFocused() && !suggestions.isEmpty()) {
            for (int i = 0; i < suggestions.size(); i++) {
                int y = suggestionY + i * 20;
                if (mouseX >= suggestionX && mouseX <= suggestionX + suggestionWidth && mouseY >= y && mouseY < y + 20) {
                    activeTarget.setText(suggestions.get(i)); suggestions = List.of(); return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private TrophyCondition condition(int i) {
        TrophyCondition c = new TrophyCondition();
        int event = i == 0 ? event1Index : event2Index;
        c.event = EVENTS[event];
        c.target = event == 2 ? "any" : (i == 0 ? target1 : target2).getText().trim();
        c.goal = Integer.parseInt((i == 0 ? goal1 : goal2).getText());
        return c;
    }

    private void create() {
        try {
            if (title.getText().isBlank() || description.getText().isBlank()) throw new IllegalArgumentException();
            int xp = Integer.parseInt(reward.getText());
            List<TrophyCondition> conditions = new ArrayList<>(); conditions.add(condition(0));
            if (secondCondition) conditions.add(condition(1));
            for (TrophyCondition c : conditions) if (c.goal < 1 || c.goal > 100000 || (c.event.equals("world_join") == false && c.target.isBlank())) throw new IllegalArgumentException();
            ClientPlayNetworking.send(new TrophyCreatePayload(title.getText().trim(), description.getText().trim(), RARITIES[rarityIndex], xp,
                    modeIndex == 0 ? "AND" : "OR", GSON.toJson(conditions)));
            if (client != null) client.setScreen(parent);
        } catch (RuntimeException ex) {
            if (client != null && client.player != null) client.player.sendMessage(Text.literal("Check the title, description, target and numeric goals."), false);
        }
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
