package dev.trophies.client;

import com.google.gson.Gson;
import dev.trophies.network.TrophyCreatePayload;
import dev.trophies.progress.TrophyCondition;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class TrophyEditorScreen extends Screen {
    private static final Gson GSON = new Gson();
    private static final String[] EVENTS = {"block_break", "entity_kill", "world_join"};
    private static final String[] EVENT_LABELS = {"Break block", "Defeat mob", "Join world"};
    private static final String[] RARITIES = {"BRONZE", "SILVER", "GOLD", "PLATINUM"};
    private static final String[] RARITY_LABELS = {"Bronze", "Silver", "Gold", "Platinum"};

    private final Screen parent;
    private TextFieldWidget title, description, target1, goal1, target2, goal2, reward;
    private ButtonWidget event1Button, event2Button, target1Button, target2Button, rarityButton, modeButton, addConditionButton;
    private int event1Index, event2Index, rarityIndex, modeIndex;
    private boolean secondCondition;

    public TrophyEditorScreen(Screen parent) {
        super(Text.translatable("screen.trophies.editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearChildren();
        int panel = Math.min(1000, width - 32);
        int left = (width - panel) / 2;
        int gap = 28;
        int col = (panel - 3 * 24 - gap) / 2;
        int x1 = left + 24;
        int x2 = x1 + col + gap;
        int top = Math.max(24, (height - 430) / 2);

        title = field(x1, top + 66, col, "Trophy name", 48);
        description = field(x1, top + 116, col, "Description", 120);
        rarityButton = addDrawableChild(TrophyButtonWidget.builder(rarityText(), b -> {
            rarityIndex = (rarityIndex + 1) % RARITIES.length;
            b.setMessage(rarityText());
        }).dimensions(x1, top + 166, col, 28).build());
        reward = field(x1, top + 216, col, "XP reward (0–10000)", 6);
        reward.setText("25");

        event1Button = addDrawableChild(TrophyButtonWidget.builder(eventText(0), b -> {
            event1Index = (event1Index + 1) % EVENTS.length;
            b.setMessage(eventText(0));
            updateTargetControls();
        }).dimensions(x2, top + 66, col, 28).build());
        target1 = field(x2, top + 102, col - 112, "Selected block / mob", 96);
        target1.setEditable(false);
        target1Button = addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.picker.open"),
                b -> openPicker(0)).dimensions(x2 + col - 104, top + 102, 104, 22).build());
        goal1 = field(x2, top + 134, col, "Goal", 6);
        goal1.setText("1");

        modeButton = addDrawableChild(TrophyButtonWidget.builder(modeText(), b -> {
            modeIndex = 1 - modeIndex;
            b.setMessage(modeText());
        }).dimensions(x2, top + 170, col, 28).build());

        addConditionButton = addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.editor.add_condition"), b -> {
            secondCondition = !secondCondition;
            b.setMessage(Text.translatable(secondCondition
                    ? "screen.trophies.editor.remove_condition" : "screen.trophies.editor.add_condition"));
            updateTargetControls();
        }).dimensions(x2, top + 204, col, 28).build());

        event2Button = addDrawableChild(TrophyButtonWidget.builder(eventText(1), b -> {
            event2Index = (event2Index + 1) % EVENTS.length;
            b.setMessage(eventText(1));
            updateTargetControls();
        }).dimensions(x2, top + 240, col, 28).build());
        target2 = field(x2, top + 276, col - 112, "Selected block / mob", 96);
        target2.setEditable(false);
        target2Button = addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.picker.open"),
                b -> openPicker(1)).dimensions(x2 + col - 104, top + 276, 104, 22).build());
        goal2 = field(x2, top + 308, col, "Goal", 6);
        goal2.setText("1");

        int footerY = Math.min(height - 42, top + 366);
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.editor.create"), b -> create())
                .dimensions(x1, footerY, col, 30).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("gui.back"), b -> close())
                .dimensions(x2, footerY, col, 30).build());

        updateTargetControls();
    }

    private TextFieldWidget field(int x, int y, int w, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 24, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint));
        f.setMaxLength(max);
        addDrawableChild(f);
        return f;
    }

    private Text eventText(int i) {
        int index = i == 0 ? event1Index : event2Index;
        return Text.literal((i == 0 ? "CONDITION 1  ·  " : "CONDITION 2  ·  ") + EVENT_LABELS[index]);
    }

    private Text rarityText() { return Text.literal("RARITY  ·  " + RARITY_LABELS[rarityIndex]); }
    private Text modeText() { return Text.literal("LOGIC  ·  " + (modeIndex == 0 ? "ALL (AND)" : "ANY (OR)")); }

    private void updateTargetControls() {
        if (target1 == null) return;
        boolean firstNeedsTarget = event1Index != 2;
        target1.visible = firstNeedsTarget;
        target1Button.visible = firstNeedsTarget;
        goal1.visible = true;
        if (event2Button != null) {
            event2Button.visible = secondCondition;
            target2.visible = secondCondition && event2Index != 2;
            target2Button.visible = secondCondition && event2Index != 2;
            goal2.visible = secondCondition;
        }
    }

    private void openPicker(int condition) {
        if (client == null) return;
        TextFieldWidget field = condition == 0 ? target1 : target2;
        client.setScreen(new TrophyTargetPickerScreen(this, field.getText(), id -> field.setText(id)));
    }

    private TrophyCondition condition(int index) {
        TrophyCondition c = new TrophyCondition();
        int event = index == 0 ? event1Index : event2Index;
        c.event = EVENTS[event];
        c.target = event == 2 ? "any" : (index == 0 ? target1 : target2).getText().trim();
        c.goal = Integer.parseInt((index == 0 ? goal1 : goal2).getText().trim());
        return c;
    }

    private void create() {
        try {
            if (title.getText().isBlank() || description.getText().isBlank()) throw new IllegalArgumentException();
            int xp = Integer.parseInt(reward.getText().trim());
            List<TrophyCondition> conditions = new ArrayList<>();
            conditions.add(condition(0));
            if (secondCondition) conditions.add(condition(1));
            for (TrophyCondition c : conditions) {
                if (c.goal < 1 || c.goal > 100000
                        || (!c.event.equals("world_join") && c.target.isBlank())) throw new IllegalArgumentException();
            }
            ClientPlayNetworking.send(new TrophyCreatePayload(title.getText().trim(), description.getText().trim(),
                    RARITIES[rarityIndex], xp, modeIndex == 0 ? "AND" : "OR", GSON.toJson(conditions)));
            if (client != null) client.setScreen(parent);
        } catch (RuntimeException ex) {
            if (client != null && client.player != null) {
                client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"), false);
            }
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        int panel = Math.min(1000, width - 32);
        int left = (width - panel) / 2;
        int top = Math.max(24, (height - 430) / 2);
        c.fill(left, top, left + panel, Math.min(height - 18, top + 414), 0xF0141B27);
        c.fill(left, top, left + panel, top + 3, 0xFFB99A62);
        c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.editor.heading"),
                width / 2, top + 14, 0xFFE8D7B0);
        c.drawTextWithShadow(textRenderer, Text.literal("TROPHY DETAILS"), left + 24, top + 46, 0xFFB7C1CF);
        c.drawTextWithShadow(textRenderer, Text.literal("CONDITIONS"), left + panel / 2 + 14, top + 46, 0xFFB7C1CF);
        super.render(c, mx, my, delta);
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
