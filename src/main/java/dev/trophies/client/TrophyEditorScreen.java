package dev.trophies.client;

import com.google.gson.Gson;
import dev.trophies.network.TrophyCreatePayload;
import dev.trophies.progress.TrophyCondition;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class TrophyEditorScreen extends Screen {
    private static final Gson GSON = new Gson();
    private static final String[] EVENTS = {"block_break", "entity_kill", "world_join"};
    private static final String[] EVENT_LABELS = {"Blocks mined", "Mobs defeated", "World joined"};
    private static final String[] RARITIES = {"BRONZE", "SILVER", "GOLD", "PLATINUM"};
    private static final String[] RARITY_LABELS = {"Bronze", "Silver", "Gold", "Platinum"};

    private final Screen parent;
    private final List<ClickableWidget> contentWidgets = new ArrayList<>();
    private final List<Integer> originalY = new ArrayList<>();
    private TextFieldWidget title, description, reward, target1, goal1, target2, goal2;
    private int event1, event2, rarity, logic, scroll, contentBottom;
    private boolean secondCondition;

    public TrophyEditorScreen(Screen parent) {
        super(Text.translatable("screen.trophies.editor"));
        this.parent = parent;
    }

    private int panelWidth() { return Math.max(320, Math.min(1480, width - 32)); }
    private int panelLeft() { return (width - panelWidth()) / 2; }
    private int contentTop() { return 112; }
    private int footerTop() { return height - 58; }

    private <T extends ClickableWidget> T addContent(T widget, int y) {
        addDrawableChild(widget);
        contentWidgets.add(widget);
        originalY.add(y);
        return widget;
    }

    private TextFieldWidget field(int x, int y, int w, String hint, int maxLength) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 34, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint));
        f.setMaxLength(maxLength);
        return addContent(f, y);
    }

    private void button(int x, int y, int w, int h, Text label, net.minecraft.client.gui.widget.ButtonWidget.PressAction action) {
        addContent(TrophyButtonWidget.trophyBuilder(label, action).dimensions(x, y, w, h).build(), y);
    }

    private Text eventLabel(int index) {
        return Text.literal((index == 0 ? "CONDITION 01  /  " : "CONDITION 02  /  ") + EVENT_LABELS[index == 0 ? event1 : event2]);
    }

    private Text rarityLabel() { return Text.literal("RARITY  /  " + RARITY_LABELS[rarity]); }
    private Text logicLabel() { return Text.literal("LOGIC  /  " + (logic == 0 ? "ALL CONDITIONS (AND)" : "ANY CONDITION (OR)")); }

    @Override
    protected void init() {
        contentWidgets.clear();
        originalY.clear();
        int panel = panelWidth(), left = panelLeft(), inner = panel - 64, gap = 28;
        boolean compact = width < 760;
        int col = compact ? inner : (inner - gap) / 2;
        int x1 = left + 32, x2 = compact ? x1 : x1 + col + gap;
        int y = contentTop();

        title = field(x1, y, col, "Trophy name", 48);
        description = field(x1, y + 58, col, "Short description", 160);
        button(x1, y + 116, col, 38, rarityLabel(), b -> { rarity = (rarity + 1) % RARITIES.length; b.setMessage(rarityLabel()); });
        reward = field(x1, y + 174, col, "XP reward  (0 - 10000)", 6);
        reward.setText("25");

        int rightY = compact ? y + 238 : y;
        button(x2, rightY, col, 38, eventLabel(0), b -> { event1 = (event1 + 1) % EVENTS.length; b.setMessage(eventLabel(0)); updateVisibility(); });
        target1 = field(x2, rightY + 50, col - 126, "Choose a block or mob", 100);
        target1.setEditable(false);
        button(x2 + col - 116, rightY + 50, 116, 34, Text.translatable("screen.trophies.picker.open"), b -> openPicker(0));
        goal1 = field(x2, rightY + 96, col, "Required amount", 7);
        goal1.setText("1");
        button(x2, rightY + 150, col, 38, logicLabel(), b -> { logic = 1 - logic; b.setMessage(logicLabel()); });
        button(x2, rightY + 200, col, 38, Text.translatable("screen.trophies.editor.add_condition"), b -> {
            secondCondition = !secondCondition;
            b.setMessage(Text.translatable(secondCondition ? "screen.trophies.editor.remove_condition" : "screen.trophies.editor.add_condition"));
            updateVisibility();
        });
        button(x2, rightY + 252, col, 38, eventLabel(1), b -> { event2 = (event2 + 1) % EVENTS.length; b.setMessage(eventLabel(1)); updateVisibility(); });
        target2 = field(x2, rightY + 300, col - 126, "Choose a block or mob", 100);
        target2.setEditable(false);
        button(x2 + col - 116, rightY + 300, 116, 34, Text.translatable("screen.trophies.picker.open"), b -> openPicker(1));
        goal2 = field(x2, rightY + 346, col, "Required amount", 7);
        goal2.setText("1");

        int footerY = height - 46, half = (panel - 76) / 2;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.editor.create"), b -> create())
                .dimensions(left + 32, footerY, half, 32).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.back"), b -> close())
                .dimensions(left + 44 + half, footerY, half, 32).build());

        contentBottom = goal2.getY() + goal2.getHeight();
        updateVisibility();
    }

    private void updateVisibility() {
        if (target1 == null) return;
        boolean firstNeedsTarget = event1 != 2;
        target1.visible = firstNeedsTarget;
        ClickableWidget picker1 = contentWidgets.stream().filter(w -> w.getMessage().equals(Text.translatable("screen.trophies.picker.open"))).findFirst().orElse(null);
        if (picker1 != null) picker1.visible = firstNeedsTarget;
        if (event2 < 0) event2 = 0;
        int secondStart = -1;
        for (int i = 0; i < contentWidgets.size(); i++) {
            if (contentWidgets.get(i).getMessage().equals(eventLabel(1))) { secondStart = i; break; }
        }
        if (secondStart >= 0) {
            for (int i = secondStart; i < contentWidgets.size(); i++) contentWidgets.get(i).visible = secondCondition;
        }
        if (secondCondition) contentBottom = goal2.getY() + goal2.getHeight();
        else {
            contentBottom = contentWidgets.stream().filter(w -> w.visible).mapToInt(w -> w.getY() + w.getHeight()).max().orElse(contentTop());
        }
    }

    private void openPicker(int index) {
        if (client == null) return;
        TextFieldWidget target = index == 0 ? target1 : target2;
        client.setScreen(new TrophyTargetPickerScreen(this, target.getText(), id -> target.setText(id)));
    }

    private TrophyCondition condition(int index) {
        TrophyCondition c = new TrophyCondition();
        int selectedEvent = index == 0 ? event1 : event2;
        c.event = EVENTS[selectedEvent];
        c.target = selectedEvent == 2 ? "any" : (index == 0 ? target1 : target2).getText().trim();
        c.goal = Integer.parseInt((index == 0 ? goal1 : goal2).getText().trim());
        return c;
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
                if (c.goal < 1 || c.goal > 100000 || (!c.event.equals("world_join") && c.target.isBlank())) throw new IllegalArgumentException();
            }
            ClientPlayNetworking.send(new TrophyCreatePayload(title.getText().trim(), description.getText().trim(),
                    RARITIES[rarity], xp, logic == 0 ? "AND" : "OR", GSON.toJson(conditions)));
            if (client != null) client.setScreen(parent);
        } catch (RuntimeException ex) {
            if (client != null && client.player != null) client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"), false);
        }
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        int left = panelLeft(), right = left + panelWidth();
        c.fill(left, 12, right, height - 10, 0xF0101723);
        c.fill(left, 12, right, 17, 0xFFFFC857);
        c.fill(left + 18, 26, right - 18, 76, 0xFF182638);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("CREATE CUSTOM TROPHY"), width / 2, 39, 0xFFFFD36B);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Design a trophy, choose its reward and define its conditions"), width / 2, 57, 0xFFB8C4D3);
        int innerLeft = left + 22, colGap = 18, colW = (panelWidth() - 64 - colGap) / 2;
        c.fill(innerLeft, 88, innerLeft + colW, height - 66, 0xFF172333);
        c.fill(innerLeft + colW + colGap, 88, right - 22, height - 66, 0xFF172333);
        c.drawTextWithShadow(textRenderer, Text.literal("TROPHY DETAILS"), innerLeft + 12, 96, 0xFFFFD36B);
        c.drawTextWithShadow(textRenderer, Text.literal("CONDITIONS"), innerLeft + colW + colGap + 12, 96, 0xFFFFD36B);

        int viewportTop = contentTop() - 4, viewportBottom = footerTop();
        int maxScroll = Math.max(0, contentBottom - viewportBottom);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        for (int i = 0; i < contentWidgets.size(); i++) {
            ClickableWidget w = contentWidgets.get(i);
            int y = originalY.get(i) - scroll;
            w.setY(y);
            w.visible = w.visible && y >= viewportTop && y + w.getHeight() <= viewportBottom;
        }
        c.enableScissor(left + 12, viewportTop, right - 12, viewportBottom);
        super.render(c, mouseX, mouseY, delta);
        c.disableScissor();
        c.fill(left + 18, height - 55, right - 18, height - 51, 0xFF34465B);
        c.drawTextWithShadow(textRenderer, Text.literal("SCROLL TO SEE ALL FIELDS"), left + 28, height - 65, 0xFF8FA1B6);
        for (ClickableWidget w : children()) {
            if (!contentWidgets.contains(w) && w.isHovered()) w.render(c, mouseX, mouseY, delta);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double amount) {
        if (x >= panelLeft() && x <= panelLeft() + panelWidth() && y >= contentTop() && y <= footerTop()) {
            scroll = Math.max(0, scroll + (amount < 0 ? 34 : -34));
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, amount);
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}