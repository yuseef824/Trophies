package dev.trophies.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class TrophyTargetPickerScreen extends Screen {
    private enum Category { BLOCKS, MOBS, ITEMS }
    private record Entry(String id, String label, ItemStack icon) {}

    private final Screen parent;
    private final Consumer<String> selection;
    private Category category = Category.BLOCKS;
    private TextFieldWidget search;
    private String selectedId;
    private int scroll;
    private int gridX, gridY, tileWidth, columns, rowsVisible;
    private List<Entry> current = List.of();

    public TrophyTargetPickerScreen(Screen parent, String initial, Consumer<String> selection) {
        super(Text.translatable("screen.trophies.picker.title"));
        this.parent = parent;
        this.selectedId = initial == null ? "" : initial;
        this.selection = selection;
    }

    @Override
    protected void init() {
        clearChildren();
        int panel = Math.min(1120, width - 32);
        int left = (width - panel) / 2;
        search = new TextFieldWidget(textRenderer, left + 24, 72, panel - 48, 26,
                Text.translatable("screen.trophies.picker.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.picker.search_hint"));
        search.setChangedListener(s -> scroll = 0);
        addDrawableChild(search);

        int tabY = 108;
        int tabW = (panel - 60) / 3;
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.picker.blocks"),
                b -> setCategory(Category.BLOCKS)).dimensions(left + 24, tabY, tabW, 26).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.picker.mobs"),
                b -> setCategory(Category.MOBS)).dimensions(left + 30 + tabW, tabY, tabW, 26).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.picker.items"),
                b -> setCategory(Category.ITEMS)).dimensions(left + 36 + tabW * 2, tabY, tabW, 26).build());

        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("gui.cancel"), b -> back())
                .dimensions(width / 2 - 170, height - 42, 150, 28).build());
        addDrawableChild(TrophyButtonWidget.builder(Text.translatable("screen.trophies.picker.select"), b -> choose())
                .dimensions(width / 2 + 20, height - 42, 150, 28).build());
        rebuildEntries();
    }

    private void setCategory(Category value) {
        category = value;
        scroll = 0;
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
                if (matches(id, label, query)) entries.add(new Entry(id.toString(), label, new ItemStack(item)));
            }
        } else if (category == Category.ITEMS) {
            for (Identifier id : Registries.ITEM.getIds()) {
                Item item = Registries.ITEM.get(id);
                if (item == Items.AIR) continue;
                String label = item.getName().getString();
                if (matches(id, label, query)) entries.add(new Entry(id.toString(), label, new ItemStack(item)));
            }
        } else {
            for (Identifier id : Registries.ENTITY_TYPE.getIds()) {
                var entity = Registries.ENTITY_TYPE.get(id);
                String label = entity.getName().getString();
                if (matches(id, label, query)) entries.add(new Entry(id.toString(), label, new ItemStack(Items.EGG)));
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

    private void back() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panel = Math.min(1120, width - 32);
        int left = (width - panel) / 2;
        int top = 18;
        context.fill(left, top, left + panel, height - 18, 0xF0141B27);
        context.fill(left, top, left + panel, top + 3, 0xFFB99A62);
        context.drawCenteredTextWithShadow(textRenderer, getTitle(), width / 2, 32, 0xFFE8D7B0);
        super.render(context, mouseX, mouseY, delta);

        int inner = panel - 48;
        columns = Math.max(2, Math.min(7, inner / 126));
        tileWidth = (inner - (columns - 1) * 8) / columns;
        gridX = left + 24;
        gridY = 148;
        int tileHeight = 48;
        rowsVisible = Math.max(1, (height - gridY - 58) / (tileHeight + 7));
        int perPage = columns * rowsVisible;
        int maxScroll = Math.max(0, (current.size() + columns - 1) / columns - rowsVisible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int start = scroll * columns;
        int end = Math.min(current.size(), start + perPage);
        for (int i = start; i < end; i++) {
            Entry entry = current.get(i);
            int local = i - start;
            int x = gridX + (local % columns) * (tileWidth + 8);
            int y = gridY + (local / columns) * 55;
            boolean selected = entry.id.equals(selectedId);
            context.fill(x, y, x + tileWidth, y + 48, selected ? 0xFF4B493C : 0xFF252F3C);
            context.fill(x, y, x + tileWidth, y + (selected ? 3 : 1), selected ? 0xFFE1BD72 : 0xFF465466);
            context.drawItem(entry.icon, x + 7, y + 15);
            context.drawTextWithShadow(textRenderer,
                    textRenderer.trimToWidth(entry.label, tileWidth - 36),
                    x + 31, y + 19, 0xFFE8EDF5);
            if (mouseX >= x && mouseX <= x + tileWidth && mouseY >= y && mouseY <= y + 48)
                context.fill(x, y + 46, x + tileWidth, y + 48, 0xFFE1BD72);
        }
        if (current.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("screen.trophies.picker.empty"), width / 2, height / 2, 0xFFD0D5DE);
        }
        context.drawText(textRenderer, Text.translatable("screen.trophies.picker.count", current.size()),
                left + 24, height - 54, 0xFF9DA8B8, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && gridY > 0) {
            int tileHeight = 48;
            int perPage = columns * rowsVisible;
            int start = scroll * columns;
            int end = Math.min(current.size(), start + perPage);
            for (int i = start; i < end; i++) {
                int local = i - start;
                int x = gridX + (local % columns) * (tileWidth + 8);
                int y = gridY + (local / columns) * 55;
                if (mouseX >= x && mouseX <= x + tileWidth && mouseY >= y && mouseY <= y + tileHeight) {
                    selectedId = current.get(i).id;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int max = Math.max(0, (current.size() + columns - 1) / columns - rowsVisible);
        scroll = Math.max(0, Math.min(max, scroll + (verticalAmount < 0 ? 1 : -1)));
        return true;
    }

    @Override public void tick() { super.tick(); rebuildEntries(); }
    @Override public boolean shouldPause() { return false; }
}
