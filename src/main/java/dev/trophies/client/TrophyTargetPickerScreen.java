package dev.trophies.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.*;
import java.util.function.Consumer;

public final class TrophyTargetPickerScreen extends Screen {
    private enum Category { BLOCKS, MOBS, ITEMS }
    private record Entry(String id, String label, ItemStack icon, EntityType<?> type) {}

    private final Screen parent;
    private final Consumer<String> selection;
    private Category category = Category.BLOCKS;
    private TextFieldWidget search;
    private String selectedId;
    private int scrollPx, gridX, gridY, tileW, cols, tileH;
    private List<Entry> current = List.of();
    private final Map<String, LivingEntity> models = new HashMap<>();

    public TrophyTargetPickerScreen(Screen parent, String initial, Consumer<String> selection) {
        super(Text.translatable("screen.trophies.picker.title"));
        this.parent = parent;
        this.selectedId = initial == null ? "" : initial;
        this.selection = selection;
    }

    @Override protected void init() {
        clearChildren();
        int l = TrophyUi.left(this) + 20, inner = TrophyUi.panelWidth(this) - 40;
        search = new TextFieldWidget(textRenderer, l, 68, inner, 26, Text.translatable("screen.trophies.picker.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.picker.search_hint"));
        search.setChangedListener(s -> { scrollPx = 0; rebuild(); });
        addDrawableChild(search);
        int gap = 9, bw = (inner - gap * 2) / 3, y = 103;
        tab(l, y, bw, "BLOCKS", Category.BLOCKS);
        tab(l + bw + gap, y, bw, "MOBS", Category.MOBS);
        tab(l + 2 * (bw + gap), y, bw, "ITEMS", Category.ITEMS);
        int footerY = height - 38, buttonW = Math.min(170, (inner - 14) / 2);
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.literal("CANCEL"), b -> back())
                .dimensions(width / 2 - buttonW - 7, footerY, buttonW, 28).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.select"), b -> choose())
                .dimensions(width / 2 + 7, footerY, buttonW, 28).build());
        rebuild();
    }

    private void tab(int x, int y, int w, String label, Category cat) {
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.literal(label), b -> setCategory(cat))
                .dimensions(x, y, w, 27).build());
    }

    private void setCategory(Category next) {
        category = next;
        scrollPx = 0;
        models.clear();
        rebuild();
    }

    private boolean matches(Identifier id, String label, String q) {
        if (q.isEmpty()) return true;
        String query = q.toLowerCase(Locale.ROOT);
        return id.toString().toLowerCase(Locale.ROOT).contains(query)
                || id.getPath().toLowerCase(Locale.ROOT).contains(query)
                || label.toLowerCase(Locale.ROOT).contains(query);
    }

    private void rebuild() {
        String q = search == null ? "" : search.getText().toLowerCase(Locale.ROOT).trim();
        List<Entry> out = new ArrayList<>();
        if (category == Category.BLOCKS) {
            for (Identifier id : Registries.BLOCK.getIds()) {
                var block = Registries.BLOCK.get(id);
                Item item = block.asItem();
                if (item == Items.AIR) continue;
                String label = block.getName().getString();
                if (matches(id, label, q)) out.add(new Entry(id.toString(), label, new ItemStack(item), null));
            }
        } else if (category == Category.ITEMS) {
            for (Identifier id : Registries.ITEM.getIds()) {
                Item item = Registries.ITEM.get(id);
                if (item == Items.AIR) continue;
                String label = item.getName().getString();
                if (matches(id, label, q)) out.add(new Entry(id.toString(), label, new ItemStack(item), null));
            }
        } else {
            for (Identifier id : Registries.ENTITY_TYPE.getIds()) {
                EntityType<?> type = Registries.ENTITY_TYPE.get(id);
                if (type.getSpawnGroup() == SpawnGroup.MISC) continue;
                String label = type.getName().getString();
                if (matches(id, label, q)) out.add(new Entry(id.toString(), label, ItemStack.EMPTY, type));
            }
        }
        out.sort(Comparator.comparing(Entry::label, String.CASE_INSENSITIVE_ORDER));
        current = out;
    }

    private void choose() {
        if (selectedId != null && !selectedId.isBlank()) {
            selection.accept(selectedId);
            back();
        }
    }

    private void back() { if (client != null) client.setScreen(parent); }

    private LivingEntity model(Entry entry) {
        if (models.containsKey(entry.id)) return models.get(entry.id);
        if (client == null || client.world == null || entry.type == null) return null;
        try {
            Entity raw = entry.type.create(client.world, SpawnReason.SPAWN_EGG);
            if (raw instanceof LivingEntity living) {
                living.setYaw(-25);
                living.setPitch(0);
                living.setHeadYaw(-25);
                models.put(entry.id, living);
                return living;
            }
        } catch (Throwable ignored) { }
        return null;
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        TrophyUi.frame(this, c, "CHOOSE BLOCK OR MOB", "Search by part of a name • Results update as you type");
        super.render(c, mx, my, delta);

        int l = TrophyUi.left(this), w = TrophyUi.panelWidth(this), inner = w - 40;
        cols = Math.max(2, Math.min(8, inner / 150));
        int gap = 8;
        tileW = (inner - gap * (cols - 1)) / cols;
        gridX = l + 20;
        gridY = 143;
        tileH = 66;
        int rowStep = tileH + gap, bottom = height - 55;
        int rows = (current.size() + cols - 1) / cols;
        int max = Math.max(0, rows * rowStep - (bottom - gridY));
        scrollPx = Math.max(0, Math.min(scrollPx, max));

        c.fill(l + 12, 60, l + w - 12, 136, TrophyUi.CARD);
        c.fill(l + 12, 60, l + w - 12, 62, TrophyUi.EDGE);
        c.enableScissor(l + 12, gridY, l + w - 12, bottom);
        for (int i = 0; i < current.size(); i++) {
            Entry e = current.get(i);
            int row = i / cols, col = i % cols;
            int x = gridX + col * (tileW + gap), y = gridY + row * rowStep - scrollPx;
            if (y + tileH < gridY || y > bottom) continue;
            boolean selected = e.id.equals(selectedId);
            c.fill(x, y, x + tileW, y + tileH, selected ? 0xFF2C465B : TrophyUi.CARD);
            c.fill(x, y, x + tileW, y + 2, selected ? TrophyUi.GOLD : TrophyUi.EDGE);
            c.fill(x + 7, y + 7, x + 57, y + tileH - 7, 0xFF0D1723);
            if (category == Category.MOBS) {
                LivingEntity mob = model(e);
                if (mob != null) {
                    c.enableScissor(x + 7, y + 5, x + 57, y + tileH - 5);
                    InventoryScreen.drawEntity(c, x + 7, y + 4, x + 57, y + tileH - 4, 42, 0.0F, mx, my, mob);
                    c.disableScissor();
                } else {
                    SpawnEggItem egg = SpawnEggItem.forEntity(e.type);
                    c.drawItem(egg == null ? new ItemStack(Items.BARRIER) : new ItemStack(egg), x + 22, y + 24);
                }
            } else {
                c.drawItem(e.icon, x + 23, y + 24);
            }
            String label = textRenderer.trimToWidth(e.label, Math.max(30, tileW - 72));
            c.drawTextWithShadow(textRenderer, label, x + 65, y + 28, selected ? TrophyUi.GOLD : TrophyUi.TEXT);
            if (selected) c.drawTextWithShadow(textRenderer, "✓", x + tileW - 13, y + 6, TrophyUi.GOLD);
        }
        c.disableScissor();

        if (current.isEmpty())
            c.drawCenteredTextWithShadow(textRenderer, "No matching results", width / 2, (gridY + bottom) / 2, TrophyUi.MUTED);
        c.drawText(textRenderer, current.size() + " RESULTS", l + 20, height - 29, TrophyUi.MUTED, false);
        if (selectedId != null && !selectedId.isBlank())
            c.drawText(textRenderer, textRenderer.trimToWidth("SELECTED  •  " + selectedId, Math.max(80, w / 2)),
                    width / 2 - 55, height - 29, TrophyUi.GOLD, false);
        TrophyUi.scrollbar(c, l + w - 16, gridY, bottom, rows * rowStep, bottom - gridY, scrollPx);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && tileW > 0 && my >= gridY && my < height - 55) {
            int gap = 8, rowStep = tileH + gap;
            for (int i = 0; i < current.size(); i++) {
                int row = i / cols, col = i % cols;
                int x = gridX + col * (tileW + gap), y = gridY + row * rowStep - scrollPx;
                if (mx >= x && mx <= x + tileW && my >= y && my <= y + tileH) {
                    selectedId = current.get(i).id;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double h, double amount) {
        if (y >= gridY && y < height - 55) {
            int rows = (current.size() + Math.max(1, cols) - 1) / Math.max(1, cols);
            int max = Math.max(0, rows * (tileH + 8) - (height - 55 - gridY));
            scrollPx = Math.max(0, Math.min(max, scrollPx + (amount < 0 ? 36 : -36)));
            return true;
        }
        return super.mouseScrolled(x, y, h, amount);
    }

    @Override public boolean shouldPause() { return false; }
}
