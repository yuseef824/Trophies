package dev.trophies.client;

import com.google.gson.Gson;
import dev.trophies.network.TrophyCreatePayload;
import dev.trophies.progress.TrophyCondition;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class TrophyEditorScreen extends Screen {
    private static final Gson GSON = new Gson();
    private static final String[] EVENTS = {"block_break", "entity_kill", "world_join"};
    private static final String[] EVENT_LABELS = {"Blocks Mined", "Mobs Defeated", "World Joined"};
    private static final String[] RARITIES = {"BRONZE", "SILVER", "GOLD", "PLATINUM"};
    private static final String[] RARITY_LABELS = {"Bronze", "Silver", "Gold", "Platinum"};
    private final Screen parent;
    private final List<ClickableWidget> scrolling = new ArrayList<>();
    private final List<Integer> baseY = new ArrayList<>();
    private TextFieldWidget title, description, reward, target1, goal1, target2, goal2;
    private ButtonWidget event1Button, event2Button, target1Button, target2Button, rarityButton, modeButton, addConditionButton;
    private int event1Index, event2Index, rarityIndex, modeIndex, scroll;
    private boolean secondCondition;
    private int contentHeight;

    public TrophyEditorScreen(Screen parent) {
        super(Text.translatable("screen.trophies.editor"));
        this.parent = parent;
    }

    private int panelWidth() { return Math.min(1480, width - 40); }

    private <T extends ClickableWidget> T addScroll(T widget, int y) {
        addDrawableChild(widget);
        scrolling.add(widget);
        baseY.add(y);
        return widget;
    }

    private TextFieldWidget field(int x, int y, int w, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 30, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint));
        f.setMaxLength(max);
        return addScroll(f, y);
    }

    private Text eventText(int index) {
        int event = index == 0 ? event1Index : event2Index;
        return Text.literal((index == 0 ? "CONDITION 01  /  " : "CONDITION 02  /  ") + EVENT_LABELS[event]);
    }
    private Text rarityText() { return Text.literal("RARITY  /  " + RARITY_LABELS[rarityIndex]); }
    private Text modeText() { return Text.literal("LOGIC  /  " + (modeIndex == 0 ? "ALL CONDITIONS (AND)" : "ANY CONDITION (OR)")); }

    @Override
    protected void init() {
        scrolling.clear();
        baseY.clear();
        int panel = panelWidth(), left = (width - panel) / 2;
        int inner = panel - 64, gap = 34, col = (inner - gap) / 2;
        int x1 = left + 32, x2 = x1 + col + gap;
        int y = 126;

        title = field(x1, y, col, "Trophy name", 48);
        description = field(x1, y + 76, col, "Short description", 160);
        rarityButton = addScroll(ButtonWidget.builder(rarityText(), b -> {
            rarityIndex = (rarityIndex + 1) % RARITIES.length;
            b.setMessage(rarityText());
        }).dimensions(x1, y + 152, col, 38).build(), y + 152);
        reward = field(x1, y + 228, col, "XP Reward (0 - 10000)", 6);
        reward.setText("25");

        event1Button = addScroll(ButtonWidget.builder(eventText(0), b -> {
            event1Index = (event1Index + 1) % EVENTS.length;
            b.setMessage(eventText(0));
            updateTargetVisibility();
        }).dimensions(x2, y, col, 38).build(), y);
        target1 = field(x2, y + 52, col - 132, "Selected block / mob", 100);
        target1.setEditable(false);
        target1Button = addScroll(ButtonWidget.builder(Text.translatable("screen.trophies.picker.open"), b -> openPicker(0))
                .dimensions(x2 + col - 122, y + 52, 122, 30).build(), y + 52);
        goal1 = field(x2, y + 96, col, "Goal", 7);
        goal1.setText("1");
        modeButton = addScroll(ButtonWidget.builder(modeText(), b -> {
            modeIndex = 1 - modeIndex;
            b.setMessage(modeText());
        }).dimensions(x2, y + 146, col, 38).build(), y + 146);
        addConditionButton = addScroll(ButtonWidget.builder(Text.translatable("screen.trophies.editor.add_condition"), b -> {
            secondCondition = !secondCondition;
            b.setMessage(Text.translatable(secondCondition ? "screen.trophies.editor.remove_condition" : "screen.trophies.editor.add_condition"));
            updateTargetVisibility();
        }).dimensions(x2, y + 196, col, 38).build(), y + 196);

        event2Button = addScroll(ButtonWidget.builder(eventText(1), b -> {
            event2Index = (event2Index + 1) % EVENTS.length;
            b.setMessage(eventText(1));
            updateTargetVisibility();
        }).dimensions(x2, y + 258, col, 38).build(), y + 258);
        target2 = field(x2, y + 310, col - 132, "Selected block / mob", 100);
        target2.setEditable(false);
        target2Button = addScroll(ButtonWidget.builder(Text.translatable("screen.trophies.picker.open"), b -> openPicker(1))
                .dimensions(x2 + col - 122, y + 310, 122, 30).build(), y + 310);
        goal2 = field(x2, y + 354, col, "Goal", 7);
        goal2.setText("1");

        int footerY = height - 44;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.editor.create"), b -> create())
                .dimensions(left + 32, footerY, col, 32).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.back"), b -> close())
                .dimensions(x2, footerY, col, 32).build());

        contentHeight = 126 + (secondCondition ? 430 : 280);
        updateTargetVisibility();
    }

    private void updateTargetVisibility() {
        if (target1 == null) return;
        boolean firstNeeds = event1Index != 2;
        target1.visible = firstNeeds;
        target1Button.visible = firstNeeds;
        if (event2Button != null) {
            event2Button.visible = secondCondition;
            boolean secondNeeds = secondCondition && event2Index != 2;
            target2.visible = secondNeeds;
            target2Button.visible = secondNeeds;
            goal2.visible = secondCondition;
        }
        if (addConditionButton != null) addConditionButton.setMessage(Text.translatable(
                secondCondition ? "screen.trophies.editor.remove_condition" : "screen.trophies.editor.add_condition"));
        contentHeight = secondCondition ? 590 : 390;
    }

    private void openPicker(int index) {
        if (client == null) return;
        TextFieldWidget field = index == 0 ? target1 : target2;
        client.setScreen(new TrophyTargetPickerScreen(this, field.getText(), id -> field.setText(id)));
    }

    private TrophyCondition condition(int index) {
        TrophyCondition condition = new TrophyCondition();
        int event = index == 0 ? event1Index : event2Index;
        condition.event = EVENTS[event];
        condition.target = event == 2 ? "any" : (index == 0 ? target1 : target2).getText().trim();
        condition.goal = Integer.parseInt((index == 0 ? goal1 : goal2).getText().trim());
        return condition;
    }

    private void create() {
        try {
            if (title.getText().isBlank() || description.getText().isBlank()) throw new IllegalArgumentException();
            int xp = Integer.parseInt(reward.getText().trim());
            if (xp < 0 || xp > 10000) throw new IllegalArgumentException();
            List<TrophyCondition> conditions = new ArrayList<>();
            conditions.add(condition(0));
            if (secondCondition) conditions.add(condition(1));
            for (TrophyCondition c : conditions) {
                if (c.goal < 1 || c.goal > 100000 || (!c.event.equals("world_join") && c.target.isBlank()))
                    throw new IllegalArgumentException();
            }
            ClientPlayNetworking.send(new TrophyCreatePayload(title.getText().trim(), description.getText().trim(),
                    RARITIES[rarityIndex], xp, modeIndex == 0 ? "AND" : "OR", GSON.toJson(conditions)));
            if (client != null) client.setScreen(parent);
        } catch (RuntimeException ex) {
            if (client != null && client.player != null)
                client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"), false);
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        int panel = panelWidth(), left = (width - panel) / 2;
        int top = 14, bottom = height - 10, footerY = height - 44;
        c.fill(left, top, left + panel, bottom, 0xF0101723);
        c.fill(left, top, left + panel, top + 4, 0xFFFFC857);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("CreateCustomTrophy"), width / 2, 30, 0xFFFFD36B);
        c.drawTextWithShadow(textRenderer, Text.literal("TROPHY DETAILS"), left + 32, 92, 0xFFB8C4D3);
        c.drawTextWithShadow(textRenderer, Text.literal("CONDITIONS"), left + panel / 2 + 20, 92, 0xFFB8C4D3);

        int contentTop = 116, contentBottom = footerY - 12;
        int maxScroll = Math.max(0, contentHeight - (contentBottom - contentTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        c.enableScissor(left + 20, contentTop, left + panel - 20, contentBottom);
        for (int i = 0; i < scrolling.size(); i++) scrolling.get(i).setY(baseY.get(i) - scroll);
        super.render(c, mx, my, delta);
        c.disableScissor();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double amount) {
        int panel = panelWidth(), left = (width - panel) / 2;
        if (x >= left && x <= left + panel && y >= 110 && y <= height - 56) {
            scroll = Math.max(0, scroll + (amount < 0 ? 36 : -36));
            return true;
        }
        return super.mouseScrolled(x, y, h, amount);
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
