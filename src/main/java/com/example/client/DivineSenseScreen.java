package com.example.client;

import com.example.sense.DivineSenseFilter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class DivineSenseScreen extends Screen {
    private enum Tab {
        BLOCKS,
        ENTITIES
    }

    private final Screen parent;
    private final DivineSenseFilter filter;
    private Tab tab = Tab.BLOCKS;
    private TextFieldWidget searchBox;
    private final List<Identifier> results = new ArrayList<>();
    private final List<ButtonWidget> rowButtons = new ArrayList<>();
    private int scrollOffset = 0;

    public DivineSenseScreen(Screen parent, DivineSenseFilter filter) {
        super(Text.literal("Divine Sense Filter"));
        this.parent = parent;
        this.filter = filter;
    }

    @Override
    protected void init() {
        rowButtons.clear();

        int left = 16;
        int top = 24;

        addDrawableChild(ButtonWidget.builder(
                        Text.literal("Jade Manual").formatted(Formatting.AQUA),
                        btn -> {
                            if (client != null) {
                                client.setScreen(new JadeManualScreen(this));
                            }
                        })
                .dimensions(width - 106, 4, 90, 18)
                .build());

        searchBox = new TextFieldWidget(textRenderer, left, top, 240, 20, Text.literal("Search ore, block, or entity"));
        searchBox.setText(filter.searchQuery());
        searchBox.setChangedListener(value -> {
            filter.setSearchQuery(value);
            scrollOffset = 0;
            refreshResults();
        });
        addDrawableChild(searchBox);

        addDrawableChild(ButtonWidget.builder(Text.literal("Use Query"), btn -> {
            WuxiaClient.setCustomSenseQuery(searchBox.getText());
            close();
        }).dimensions(left + 244, top, 76, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Tab: Blocks"), btn -> {
            tab = tab == Tab.BLOCKS ? Tab.ENTITIES : Tab.BLOCKS;
            btn.setMessage(Text.literal(tab == Tab.BLOCKS ? "Tab: Blocks" : "Tab: Entities"));
            scrollOffset = 0;
            refreshResults();
        }).dimensions(left + 324, top, 96, 20).build());

        int toggleY = top + 26;
        addDrawableChild(toggleButton(left, toggleY, 92, "Raiders", filter.highlightRaiders(),
                v -> filter.setHighlightRaiders(v)));
        addDrawableChild(toggleButton(left + 96, toggleY, 82, "Ores", filter.highlightOrePreset(),
                v -> filter.setHighlightOrePreset(v)));
        addDrawableChild(toggleButton(left + 182, toggleY, 110, "Chests/Spawners", filter.highlightChestsAndSpawners(),
                v -> filter.setHighlightChestsAndSpawners(v)));
        addDrawableChild(toggleButton(left + 296, toggleY, 96, "Lava", filter.showLava(),
                v -> filter.setShowLava(v)));

        int listTop = toggleY + 32;
        int visibleRows = Math.max(4, (height - listTop - 44) / 22);
        for (int i = 0; i < visibleRows; i++) {
            final int row = i;
            ButtonWidget rowBtn = ButtonWidget.builder(Text.empty(), btn -> {
                int idx = scrollOffset + row;
                if (idx >= 0 && idx < results.size()) {
                    Identifier id = results.get(idx);
                    if (tab == Tab.BLOCKS) {
                        filter.toggleBlock(id);
                    } else {
                        filter.toggleEntity(id);
                    }
                    refreshRowLabels();
                }
            }).dimensions(left, listTop + i * 22, width - 32, 20).build();
            rowButtons.add(rowBtn);
            addDrawableChild(rowBtn);
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Prev"), btn -> {
            scrollOffset = Math.max(0, scrollOffset - visibleRows);
            refreshRowLabels();
        }).dimensions(left, height - 28, 60, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Next"), btn -> {
            scrollOffset = Math.min(Math.max(0, results.size() - visibleRows), scrollOffset + visibleRows);
            refreshRowLabels();
        }).dimensions(left + 66, height - 28, 60, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), btn -> close())
                .dimensions(width - 96, height - 28, 80, 20).build());

        refreshResults();
    }

    private ButtonWidget toggleButton(int x, int y, int w, String label, boolean initial, java.util.function.Consumer<Boolean> setter) {
        final boolean[] state = {initial};
        return ButtonWidget.builder(Text.literal(label + ": " + (state[0] ? "ON" : "OFF")), btn -> {
            state[0] = !state[0];
            setter.accept(state[0]);
            btn.setMessage(Text.literal(label + ": " + (state[0] ? "ON" : "OFF")));
        }).dimensions(x, y, w, 20).build();
    }

    private void refreshResults() {
        String q = filter.searchQuery().toLowerCase(Locale.ROOT);
        var registry = tab == Tab.BLOCKS ? Registries.BLOCK.getIds() : Registries.ENTITY_TYPE.getIds();
        results.clear();
        registry.stream()
                .filter(id -> q.isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(Identifier::toString))
                .limit(200)
                .forEach(results::add);
        refreshRowLabels();
    }

    private void refreshRowLabels() {
        for (int row = 0; row < rowButtons.size(); row++) {
            ButtonWidget btn = rowButtons.get(row);
            int idx = scrollOffset + row;
            if (idx < results.size()) {
                Identifier id = results.get(idx);
                boolean selected = tab == Tab.BLOCKS
                        ? filter.selectedBlocks().contains(id)
                        : filter.selectedEntities().contains(id);
                btn.visible = true;
                btn.setMessage(Text.literal((selected ? "[x] " : "[ ] ") + id));
            } else {
                btn.visible = false;
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xE6090D14);
        context.fill(10, 2, width - 10, height - 2, 0xCC0F172A);
        context.drawBorder(10, 2, width - 10, height - 4, 0xFF334155);
        context.drawTextWithShadow(textRenderer, title, 16, 10, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
