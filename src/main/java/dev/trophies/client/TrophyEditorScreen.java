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
import java.util.*;

public final class TrophyEditorScreen extends Screen {
    private static final Gson GSON = new Gson();
    private static final String[] EVENTS = {"block_break", "entity_kill", "world_join"};
    private static final String[] EVENT_NAMES = {"Blocks mined", "Mobs defeated", "World joined"};
    private static final String[] RARITIES = {"BRONZE", "SILVER", "GOLD", "PLATINUM"};

    private final Screen parent;
    private final List<ClickableWidget> content = new ArrayList<>();
    private final List<Integer> baseY = new ArrayList<>();
    private final List<Boolean> baseVisible = new ArrayList<>();
    private TextFieldWidget title, description, reward, target1, goal1, target2, goal2;
    private ClickableWidget event1Button, event2Button, picker1, picker2, logicButton, addConditionButton;
    private TrophyButtonWidget createButton, backButton;
    private int event1, event2, rarity, logic, scroll, contentBottom;
    private boolean second, compact;

    public TrophyEditorScreen(Screen parent) {
        super(Text.translatable("screen.trophies.editor"));
        this.parent = parent;
    }

    private int left() { return TrophyUi.left(this); }
    private int panel() { return TrophyUi.panelWidth(this); }
    private int top() { return Math.max(72, Math.min(94, height / 6)); }
    private int footer() { return height - 48; }

    private <T extends ClickableWidget> T addContent(T w, int y, boolean visible) {
        addDrawableChild(w); content.add(w); baseY.add(y); baseVisible.add(visible); return w;
    }

    private TextFieldWidget field(int x, int y, int w, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 25, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint));
        f.setMaxLength(max);
        return addContent(f, y, true);
    }

    private TrophyButtonWidget contentButton(int x, int y, int w, String label,
            net.minecraft.client.gui.widget.ButtonWidget.PressAction action, boolean visible) {
        return addContent(TrophyButtonWidget.trophyBuilder(Text.literal(label), action)
                .dimensions(x, y, w, 25).build(), y, visible);
    }

    private void pinnedButtons() {
        int l = left() + 20, inner = panel() - 40, gap = 12, bw = (inner - gap) / 2, y = height - 37;
        createButton = TrophyButtonWidget.trophyBuilder(Text.literal("CREATE TROPHY"), b -> create())
                .dimensions(l, y, bw, 27).build();
        backButton = TrophyButtonWidget.trophyBuilder(Text.literal("BACK"), b -> close())
                .dimensions(l + bw + gap, y, bw, 27).build();
        addDrawableChild(createButton);
        addDrawableChild(backButton);
    }

    @Override protected void init() {
        clearChildren(); content.clear(); baseY.clear(); baseVisible.clear();
        int l = left() + 20, inner = panel() - 40, gap = 14;
        compact = inner < 700;
        int y = top() + 20;
        if (!compact) {
            int cw = (inner - gap) / 2, x2 = l + cw + gap;
            title = field(l, y, cw, "Trophy name", 64);
            description = field(l, y + 42, cw, "Description", 180);
            contentButton(l, y + 84, cw, "RARITY  •  " + RARITIES[rarity], b -> {
                rarity = (rarity + 1) % RARITIES.length;
                b.setMessage(Text.literal("RARITY  •  " + RARITIES[rarity]));
            }, true);
            reward = field(l, y + 126, cw, "XP reward (0–10000)", 6);
            reward.setText("25");

            event1Button = contentButton(x2, y, cw, "CONDITION 1  •  " + EVENT_NAMES[event1], b -> cycleEvent(0, b), true);
            target1 = field(x2, y + 42, cw - 96, "Choose a block or mob", 100);
            target1.setEditable(false);
            picker1 = contentButton(x2 + cw - 88, y + 42, 88, "BROWSE", b -> openPicker(0), true);
            goal1 = field(x2, y + 84, cw, "Required amount", 7);
            goal1.setText("1");
            logicButton = contentButton(x2, y + 126, cw, "LOGIC  •  ALL (AND)", b -> {
                logic = 1 - logic;
                b.setMessage(Text.literal("LOGIC  •  " + (logic == 0 ? "ALL (AND)" : "ANY (OR)")));
            }, true);
            addConditionButton = contentButton(x2, y + 168, cw, "+ ADD CONDITION", b -> {
                second = !second;
                b.setMessage(Text.literal(second ? "− REMOVE CONDITION" : "+ ADD CONDITION"));
                updateVisibility();
            }, true);
            event2Button = contentButton(x2, y + 210, cw, "CONDITION 2  •  " + EVENT_NAMES[event2], b -> cycleEvent(1, b), false);
            target2 = field(x2, y + 252, cw - 96, "Choose a second block or mob", 100);
            target2.setEditable(false);
            picker2 = contentButton(x2 + cw - 88, y + 252, 88, "BROWSE", b -> openPicker(1), false);
            goal2 = field(x2, y + 294, cw, "Second required amount", 7);
            goal2.setText("1");
        } else {
            int cw = inner, browseW = Math.min(104, Math.max(76, cw / 5)), targetW = cw - browseW - 10;
            title = field(l, y, cw, "Trophy name", 64);
            description = field(l, y + 42, cw, "Description", 180);
            contentButton(l, y + 84, cw, "RARITY  •  " + RARITIES[rarity], b -> {
                rarity = (rarity + 1) % RARITIES.length;
                b.setMessage(Text.literal("RARITY  •  " + RARITIES[rarity]));
            }, true);
            reward = field(l, y + 126, cw, "XP reward (0–10000)", 6);
            reward.setText("25");
            event1Button = contentButton(l, y + 168, cw, "CONDITION 1  •  " + EVENT_NAMES[event1], b -> cycleEvent(0, b), true);
            target1 = field(l, y + 210, targetW, "Choose a block or mob", 100);
            target1.setEditable(false);
            picker1 = contentButton(l + targetW + 10, y + 210, browseW, "BROWSE", b -> openPicker(0), true);
            goal1 = field(l, y + 252, cw, "Required amount", 7);
            goal1.setText("1");
            logicButton = contentButton(l, y + 294, cw, "LOGIC  •  ALL (AND)", b -> {
                logic = 1 - logic;
                b.setMessage(Text.literal("LOGIC  •  " + (logic == 0 ? "ALL (AND)" : "ANY (OR)")));
            }, true);
            addConditionButton = contentButton(l, y + 336, cw, "+ ADD CONDITION", b -> {
                second = !second;
                b.setMessage(Text.literal(second ? "− REMOVE CONDITION" : "+ ADD CONDITION"));
                updateVisibility();
            }, true);
            event2Button = contentButton(l, y + 378, cw, "CONDITION 2  •  " + EVENT_NAMES[event2], b -> cycleEvent(1, b), false);
            target2 = field(l, y + 420, targetW, "Choose a second block or mob", 100);
            target2.setEditable(false);
            picker2 = contentButton(l + targetW + 10, y + 420, browseW, "BROWSE", b -> openPicker(1), false);
            goal2 = field(l, y + 462, cw, "Second required amount", 7);
            goal2.setText("1");
        }
        pinnedButtons();
        updateVisibility();
    }

    private void cycleEvent(int index, ClickableWidget button) {
        if (index == 0) event1 = (event1 + 1) % EVENTS.length;
        else event2 = (event2 + 1) % EVENTS.length;
        button.setMessage(Text.literal((index == 0 ? "CONDITION 1  •  " : "CONDITION 2  •  ") + EVENT_NAMES[index == 0 ? event1 : event2]));
        updateVisibility();
    }

    private void setVisible(ClickableWidget w, boolean visible) {
        int i = content.indexOf(w);
        if (i >= 0) baseVisible.set(i, visible);
    }

    private void updateVisibility() {
        if (target1 == null) return;
        boolean firstTarget = event1 != 2;
        boolean secondVisible = second;
        boolean secondTarget = second && event2 != 2;
        setVisible(target1, firstTarget);
        setVisible(picker1, firstTarget);
        setVisible(goal1, true);
        setVisible(event2Button, secondVisible);
        setVisible(target2, secondTarget);
        setVisible(picker2, secondTarget);
        setVisible(goal2, secondVisible);
        contentBottom = top() + 20;
        for (int i = 0; i < content.size(); i++) {
            if (baseVisible.get(i))
                contentBottom = Math.max(contentBottom, baseY.get(i) + content.get(i).getHeight());
        }
    }

    private void openPicker(int index) {
        if (client == null) return;
        TextFieldWidget f = index == 0 ? target1 : target2;
        client.setScreen(new TrophyTargetPickerScreen(this, f.getText(), f::setText));
    }

    private TrophyCondition condition(int i) {
        TrophyCondition c = new TrophyCondition();
        int e = i == 0 ? event1 : event2;
        c.event = EVENTS[e];
        c.target = e == 2 ? "any" : (i == 0 ? target1 : target2).getText().trim();
        c.goal = Integer.parseInt((i == 0 ? goal1 : goal2).getText().trim());
        return c;
    }

    private void create() {
        try {
            if (title.getText().isBlank() || description.getText().isBlank()) throw new IllegalArgumentException();
            int xp = Integer.parseInt(reward.getText().trim());
            if (xp < 0 || xp > 10000) throw new IllegalArgumentException();
            List<TrophyCondition> conditions = new ArrayList<>();
            conditions.add(condition(0));
            if (second) conditions.add(condition(1));
            for (TrophyCondition c : conditions) {
                if (c.goal < 1 || c.goal > 100000 || (!c.event.equals("world_join") && c.target.isBlank()))
                    throw new IllegalArgumentException();
            }
            ClientPlayNetworking.send(new TrophyCreatePayload(title.getText().trim(), description.getText().trim(),
                    RARITIES[rarity], xp, logic == 0 ? "AND" : "OR", GSON.toJson(conditions)));
            if (client != null) client.setScreen(parent);
        } catch (RuntimeException e) {
            if (client != null && client.player != null)
                client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"), false);
        }
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        TrophyUi.frame(this, c, "CREATE CUSTOM TROPHY", "Build a trophy with custom conditions and rewards");
        int l = left() + 12, r = left() + panel() - 12, top = top() + 12, bottom = footer() - 7;
        if (!compact) {
            int mid = (l + r) / 2;
            c.fill(l, top, mid - 7, bottom, TrophyUi.CARD);
            c.fill(mid + 7, top, r, bottom, TrophyUi.CARD);
            c.drawTextWithShadow(textRenderer, "TROPHY DETAILS", l + 12, top + 8, TrophyUi.GOLD);
            c.drawTextWithShadow(textRenderer, "CONDITIONS", mid + 19, top + 8, TrophyUi.GOLD);
        } else {
            c.fill(l, top, r, bottom, TrophyUi.CARD);
            c.drawTextWithShadow(textRenderer, "TROPHY DETAILS  /  CONDITIONS", l + 12, top + 8, TrophyUi.GOLD);
        }
        int viewTop = top() + 20, viewBottom = footer() - 8;
        int maxScroll = Math.max(0, contentBottom - viewBottom);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        c.enableScissor(l + 3, viewTop, r - 3, viewBottom);
        for (int i = 0; i < content.size(); i++) {
            ClickableWidget w = content.get(i);
            int yy = baseY.get(i) - scroll;
            w.setY(yy);
            w.visible = baseVisible.get(i) && yy >= viewTop && yy + w.getHeight() <= viewBottom;
            w.active = w.visible;
        }
        super.render(c, mx, my, delta);
        c.disableScissor();
        TrophyUi.scrollbar(c, r - 5, viewTop, viewBottom, contentBottom - (top() + 20), viewBottom - viewTop, scroll);
        c.fill(left() + 12, footer() - 5, left() + panel() - 12, footer() - 3, TrophyUi.EDGE);
    }

    @Override public boolean mouseScrolled(double x, double y, double h, double amount) {
        if (x >= left() && x <= left() + panel() && y >= top() && y < footer()) {
            scroll = Math.max(0, scroll + (amount < 0 ? 28 : -28));
            return true;
        }
        return super.mouseScrolled(x, y, h, amount);
    }

    @Override public void close() { if (client != null) client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
