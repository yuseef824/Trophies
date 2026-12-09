package dev.trophies.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class TrophyTargetPickerScreen extends Screen {
    private enum Category { BLOCKS, MOBS, ITEMS }
    private record Entry(String id, String label, ItemStack icon, EntityType<?> entityType) {}
    private final Screen parent;
    private final Consumer<String> selection;
    private Category category = Category.BLOCKS;
    private TextFieldWidget search;
    private String selectedId;
    private int scroll, gridX, gridY, tileWidth, columns, rowsVisible, tileHeight;
    private List<Entry> current = List.of();
    private final Map<String, LivingEntity> mobModels = new HashMap<>();

    public TrophyTargetPickerScreen(Screen parent, String initial, Consumer<String> selection) {
        super(Text.translatable("screen.trophies.picker.title"));
        this.parent = parent;
        this.selectedId = initial == null ? "" : initial;
        this.selection = selection;
    }

    private int panelWidth() { return Math.max(320, Math.min(1480, width - 32)); }
    private int panelLeft() { return (width - panelWidth()) / 2; }

    @Override
    protected void init() {
        clearChildren();
        int left = panelLeft(), panel = panelWidth();
        search = new TextFieldWidget(textRenderer, left + 28, 82, panel - 56, 34, Text.translatable("screen.trophies.picker.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.picker.search_hint"));
        search.setChangedListener(s -> { scroll = 0; rebuildEntries(); });
        addDrawableChild(search);
        int gap = 14, tabW = (panel - 56 - gap * 2) / 3, tabY = 132;
        addTab(left + 28, tabY, tabW, Text.translatable("screen.trophies.picker.blocks"), Category.BLOCKS);
        addTab(left + 28 + tabW + gap, tabY, tabW, Text.translatable("screen.trophies.picker.mobs"), Category.MOBS);
        addTab(left + 28 + 2 * (tabW + gap), tabY, tabW, Text.translatable("screen.trophies.picker.items"), Category.ITEMS);
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.cancel"), b -> back())
                .dimensions(width / 2 - 190, height - 48, 170, 34).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.select"), b -> choose())
                .dimensions(width / 2 + 20, height - 48, 170, 34).build());
        rebuildEntries();
    }

    private void addTab(int x, int y, int w, Text label, Category value) {
        addDrawableChild(TrophyButtonWidget.trophyBuilder(label, b -> setCategory(value)).dimensions(x, y, w, 36).build());
    }

    private void setCategory(Category value) {
        category = value;
        scroll = 0;
        mobModels.clear();
        rebuildEntries();
    }

    private void rebuildEntries() {
        String query = search == null ? "" : search.getText().toLowerCase(Locale.ROOT).trim();
        List<Entry> entries = new ArrayList<>();
        if (category == Category.BLOCKS) {
            for (Identifier id : Registries.BLOCK.getIds()) {
                var block = Registries.BLOCK.get(id);
                Item item = block.asItem();
                if (item == Items.AIR) continue;
                String label = block.getName().getString();
                if (matches(id, label, query)) entries.add(new Entry(id.toString(), label, new ItemStack(item), null));
            }
        } else if (category == Category.ITEMS) {
            for (Identifier id : Registries.ITEM.getIds()) {
                Item item = Registries.ITEM.get(id);
                if (item == Items.AIR) continue;
                String label = item.getName().getString();
                if (matches(id, label, query)) entries.add(new Entry(id.toString(), label, new ItemStack(item), null));
            }
        } else {
            for (Identifier id : Registries.ENTITY_TYPE.getIds()) {
                EntityType<?> type = Registries.ENTITY_TYPE.get(id);
                if (type.getSpawnGroup() == SpawnGroup.MISC) continue;
                String label = type.getName().getString();
                if (matches(id, label, query)) entries.add(new Entry(id.toString(), label, ItemStack.EMPTY, type));
            }
        }
        entries.sort(Comparator.comparing(Entry::label, String.CASE_INSENSITIVE_ORDER));
        current = entries;
    }

    private boolean matches(Identifier id, String label, String query) {
        return query.isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(query)
                || id.getPath().toLowerCase(Locale.ROOT).contains(query)
                || label.toLowerCase(Locale.ROOT).contains(query);
    }

    private void choose() {
        if (selectedId == null || selectedId.isBlank()) return;
        selection.accept(selectedId);
        back();
    }

    private void back() { if (client != null) client.setScreen(parent); }

    private LivingEntity modelFor(Entry entry) {
        if (client == null || client.world == null || entry.entityType == null) return null;
        if (mobModels.containsKey(entry.id)) return mobModels.get(entry.id);
        try {
            Entity entity = entry.entityType.create(client.world, SpawnReason.COMMAND);
            if (entity instanceof LivingEntity living) {
                living.setYaw(0);
                living.setPitch(0);
                living.setHeadYaw(0);
                mobModels.put(entry.id, living);
                return living;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        int left = panelLeft(), panel = panelWidth(), right = left + panel;
        c.fill(left, 12, right, height - 10, 0xF0101723);
        c.fill(left, 12, right, 17, 0xFFFFC857);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("CHOOSE A BLOCK, MOB OR ITEM"), width / 2, 32, 0xFFFFD36B);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Search by any part of its name, then select an icon"), width / 2, 52, 0xFFB8C4D3);
        super.render(c, mouseX, mouseY, delta);

        int inner = panel - 56;
        columns = Math.max(2, Math.min(width >= 1250 ? 5 : width >= 850 ? 4 : 2, inner / 170));
        tileWidth = (inner - (columns - 1) * 12) / columns;
        gridX = left + 28;
        gridY = 184;
        tileHeight = 82;
        int gapY = 10;
        rowsVisible = Math.max(1, (height - gridY - 70) / (tileHeight + gapY));
        int totalRows = (current.size() + columns - 1) / columns;
        int maxScroll = Math.max(0, totalRows - rowsVisible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int start = scroll * columns, end = Math.min(current.size(), start + columns * rowsVisible);
        c.enableScissor(left + 18, gridY - 2, right - 18, height - 62);
        for (int i = start; i < end; i++) {
            Entry e = current.get(i);
            int local = i - start;
            int x = gridX + (local % columns) * (tileWidth + 12);
            int y = gridY + (local / columns) * (tileHeight + gapY);
            boolean selected = e.id.equals(selectedId);
            c.fill(x, y, x + tileWidth, y + tileHeight, selected ? 0xFF34475B : 0xFF202D3D);
            c.fill(x, y, x + tileWidth, y + 3, selected ? 0xFFFFC857 : 0xFF40546B);
            c.fill(x + 8, y + 10, x + 66, y + 70, 0xFF111B28);
            if (category == Category.MOBS) {
                LivingEntity mob = modelFor(e);
                if (mob != null) {
                    c.enableScissor(x + 8, y + 8, x + 66, y + 72);
                    InventoryScreen.drawEntity(c, x + 8, y + 8, x + 66, y + 72, 48, 0.0F, mouseX, mouseY, mob);
                    c.disableScissor();
                } else {
                    SpawnEggItem egg = SpawnEggItem.forEntity(e.entityType);
                    c.drawItem(egg == null ? new ItemStack(Items.PLAYER_HEAD) : new ItemStack(egg), x + 28, y + 30);
                }
            } else {
                c.drawItem(e.icon, x + 28, y + 30);
            }
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(e.label, tileWidth - 78), x + 76, y + 35, 0xFFE7EDF5);
            if (selected) c.drawTextWithShadow(textRenderer, "✓", x + tileWidth - 15, y + 8, 0xFFFFD36B);
        }
        c.disableScissor();
        if (current.isEmpty()) c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.picker.empty"), width / 2, height / 2, 0xFFD0D5DE);
        c.drawText(textRenderer, Text.translatable("screen.trophies.picker.count", current.size()), left + 28, height - 52, 0xFF9EADBE, false);
        if (selectedId != null && !selectedId.isBlank()) {
            String selectedName = selectedId;
            c.drawText(textRenderer, Text.literal("Selected: " + selectedName), width / 2 - 100, height - 52, 0xFFFFD36B, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && tileWidth > 0 && rowsVisible > 0) {
            int perPage = columns * rowsVisible, start = scroll * columns;
            int end = Math.min(current.size(), start + perPage);
            for (int i = start; i < end; i++) {
                int local = i - start;
                int x = gridX + (local % columns) * (tileWidth + 12);
                int y = gridY + (local / columns) * (tileHeight + 10);
                if (mouseX >= x && mouseX <= x + tileWidth && mouseY >= y && mouseY <= y + tileHeight) {
                    selectedId = current.get(i).id;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double amount) {
        if (x >= panelLeft() && x <= panelLeft() + panelWidth() && y >= gridY && y < height - 60) {
            int max = Math.max(0, (current.size() + Math.max(1, columns) - 1) / Math.max(1, columns) - rowsVisible);
            scroll = Math.max(0, Math.min(max, scroll + (amount < 0 ? 1 : -1)));
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, amount);
    }

    @Override public boolean shouldPause() { return false; }
}