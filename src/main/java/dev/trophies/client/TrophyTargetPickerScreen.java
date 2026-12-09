package dev.trophies.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
    private int scroll, gridX, gridY, tileWidth, columns, rowsVisible;
    private List<Entry> current = List.of();
    private final Map<String, LivingEntity> mobModels = new HashMap<>();

    public TrophyTargetPickerScreen(Screen parent, String initial, Consumer<String> selection) {
        super(Text.translatable("screen.trophies.picker.title"));
        this.parent = parent;
        this.selectedId = initial == null ? "" : initial;
        this.selection = selection;
    }

    @Override
    protected void init() {
        clearChildren();
        int panel = Math.min(1480, width - 40), left = (width - panel) / 2;
        search = new TextFieldWidget(textRenderer, left + 28, 72, panel - 56, 32, Text.translatable("screen.trophies.picker.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.picker.search_hint"));
        search.setChangedListener(s -> { scroll = 0; rebuildEntries(); });
        addDrawableChild(search);
        int gap = 14, tabW = (panel - 56 - gap * 2) / 3, tabY = 116;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.blocks"), b -> setCategory(Category.BLOCKS))
                .dimensions(left + 28, tabY, tabW, 34).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.mobs"), b -> setCategory(Category.MOBS))
                .dimensions(left + 28 + tabW + gap, tabY, tabW, 34).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.items"), b -> setCategory(Category.ITEMS))
                .dimensions(left + 28 + 2 * (tabW + gap), tabY, tabW, 34).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.cancel"), b -> back())
                .dimensions(width / 2 - 180, height - 46, 160, 32).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.select"), b -> choose())
                .dimensions(width / 2 + 20, height - 46, 160, 32).build());
        rebuildEntries();
    }

    private void setCategory(Category value) { category = value; scroll = 0; mobModels.clear(); rebuildEntries(); }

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
        entries.sort(Comparator.comparing(Entry::id));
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
        return mobModels.computeIfAbsent(entry.id, id -> {
            try {
                Entity entity = entry.entityType.create(client.world, SpawnReason.COMMAND);
                return entity instanceof LivingEntity living ? living : null;
            } catch (Throwable ignored) { return null; }
        });
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        int panel = Math.min(1480, width - 40), left = (width - panel) / 2;
        c.fill(left, 14, left + panel, height - 12, 0xF0101723);
        c.fill(left, 14, left + panel, 18, 0xFFFFC857);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("ChooseBlockOrMob"), width / 2, 32, 0xFFFFD36B);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Search across blocks, mobs and items"), width / 2, 50, 0xFF9EADBE);
        super.render(c, mouseX, mouseY, delta);

        int inner = panel - 56;
        columns = Math.max(2, Math.min(5, inner / 190));
        tileWidth = (inner - (columns - 1) * 12) / columns;
        gridX = left + 28;
        gridY = 164;
        int tileHeight = 62, gapY = 10;
        rowsVisible = Math.max(1, (height - gridY - 62) / (tileHeight + gapY));
        int maxScroll = Math.max(0, (current.size() + columns - 1) / columns - rowsVisible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int start = scroll * columns, end = Math.min(current.size(), start + columns * rowsVisible);
        c.enableScissor(left + 18, gridY - 2, left + panel - 18, height - 58);
        for (int i = start; i < end; i++) {
            Entry e = current.get(i);
            int local = i - start, x = gridX + (local % columns) * (tileWidth + 12);
            int y = gridY + (local / columns) * (tileHeight + gapY);
            boolean selected = e.id.equals(selectedId);
            c.fill(x, y, x + tileWidth, y + tileHeight, selected ? 0xFF34475B : 0xFF202D3D);
            c.fill(x, y, x + tileWidth, y + 3, selected ? 0xFFFFC857 : 0xFF40546B);
            if (category == Category.MOBS) {
                LivingEntity mob = modelFor(e);
                if (mob != null) {
                    c.enableScissor(x + 4, y + 4, x + 58, y + 43);
                    InventoryScreen.drawEntity(c, x + 4, y - 5, x + 58, y + 60, 32, 0.0F, 0.0F, 0.0F, mob);
                    c.disableScissor();
                } else c.drawItem(new ItemStack(Items.BARRIER), x + 18, y + 22);
            } else c.drawItem(e.icon, x + 18, y + 22);
            int textX = x + 68;
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(e.label, tileWidth - 78), textX, y + 23, 0xFFE7EDF5);
            if (selected) c.drawTextWithShadow(textRenderer, "✓", x + tileWidth - 15, y + 8, 0xFFFFD36B);
        }
        c.disableScissor();
        if (current.isEmpty()) c.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trophies.picker.empty"), width / 2, height / 2, 0xFFD0D5DE);
        c.drawText(textRenderer, Text.translatable("screen.trophies.picker.count", current.size()), left + 28, height - 50, 0xFF9EADBE, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && tileWidth > 0 && rowsVisible > 0) {
            int perPage = columns * rowsVisible, start = scroll * columns;
            int end = Math.min(current.size(), start + perPage);
            for (int i = start; i < end; i++) {
                int local = i - start, x = gridX + (local % columns) * (tileWidth + 12);
                int y = gridY + (local / columns) * 72;
                if (mouseX >= x && mouseX <= x + tileWidth && mouseY >= y && mouseY <= y + 62) {
                    selectedId = current.get(i).id;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double amount) {
        int max = Math.max(0, (current.size() + Math.max(1, columns) - 1) / Math.max(1, columns) - rowsVisible);
        scroll = Math.max(0, Math.min(max, scroll + (amount < 0 ? 1 : -1)));
        return true;
    }
    @Override public void tick() { super.tick(); }
    @Override public boolean shouldPause() { return false; }
}
