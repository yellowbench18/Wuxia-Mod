package com.example.sense;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class DivineSenseFilter {
    public enum Mode {
        ALL,
        RAID_ENTITIES_ONLY,
        BLOCKS_ONLY
    }

    private Mode mode = Mode.ALL;
    private String searchQuery = "";
    private boolean highlightRaiders = true;
    private boolean highlightAllEntities = false;
    private boolean highlightOrePreset = true;
    private boolean highlightChestsAndSpawners = true;
    private boolean showLava = true;
    private final Set<Identifier> selectedBlocks = new LinkedHashSet<>();
    private final Set<Identifier> selectedEntities = new LinkedHashSet<>();

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode == null ? Mode.ALL : mode;
    }

    public String searchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String searchQuery) {
        this.searchQuery = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
    }

    public boolean highlightRaiders() {
        return highlightRaiders;
    }

    public void setHighlightRaiders(boolean highlightRaiders) {
        this.highlightRaiders = highlightRaiders;
    }

    public boolean highlightAllEntities() {
        return highlightAllEntities;
    }

    public void setHighlightAllEntities(boolean highlightAllEntities) {
        this.highlightAllEntities = highlightAllEntities;
    }

    public boolean highlightOrePreset() {
        return highlightOrePreset;
    }

    public void setHighlightOrePreset(boolean highlightOrePreset) {
        this.highlightOrePreset = highlightOrePreset;
    }

    public boolean highlightChestsAndSpawners() {
        return highlightChestsAndSpawners;
    }

    public void setHighlightChestsAndSpawners(boolean highlightChestsAndSpawners) {
        this.highlightChestsAndSpawners = highlightChestsAndSpawners;
    }

    public boolean showLava() {
        return showLava;
    }

    public void setShowLava(boolean showLava) {
        this.showLava = showLava;
    }

    public Set<Identifier> selectedBlocks() {
        return selectedBlocks;
    }

    public Set<Identifier> selectedEntities() {
        return selectedEntities;
    }

    public boolean toggleBlock(Identifier id) {
        if (selectedBlocks.contains(id)) {
            selectedBlocks.remove(id);
            return false;
        }
        selectedBlocks.add(id);
        return true;
    }

    public boolean toggleEntity(Identifier id) {
        if (selectedEntities.contains(id)) {
            selectedEntities.remove(id);
            return false;
        }
        selectedEntities.add(id);
        return true;
    }

    public boolean matchesBlock(Block block, Identifier id) {
        if (mode == Mode.RAID_ENTITIES_ONLY) {
            return false;
        }
        if (showLava && (block == Blocks.LAVA || id.getPath().contains("lava"))) {
            return true;
        }
        if (selectedBlocks.contains(id)) {
            return true;
        }
        if (highlightOrePreset && isOreLike(id)) {
            return true;
        }
        if (highlightChestsAndSpawners && isValuableContainerOrSpawner(block, id)) {
            return true;
        }
        return false;
    }

    public boolean matchesEntity(EntityType<?> type, Identifier id, boolean isRaider) {
        if (mode == Mode.BLOCKS_ONLY) {
            return false;
        }
        if (highlightRaiders && isRaider) {
            return true;
        }
        if (selectedEntities.contains(id)) {
            return true;
        }
        return highlightAllEntities;
    }

    private static boolean isOreLike(Identifier id) {
        String path = id.getPath();
        return path.endsWith("_ore") || path.contains("ancient_debris") || path.contains("spirit_stone");
    }

    private static boolean isValuableContainerOrSpawner(Block block, Identifier id) {
        String path = id.getPath();
        return block == Blocks.CHEST
                || block == Blocks.TRAPPED_CHEST
                || block == Blocks.BARREL
                || block == Blocks.ENDER_CHEST
                || block == Blocks.SPAWNER
                || path.contains("chest")
                || path.contains("vault");
    }

    public static Identifier blockId(Block block) {
        return Registries.BLOCK.getId(block);
    }

    public static Identifier entityId(EntityType<?> type) {
        return Registries.ENTITY_TYPE.getId(type);
    }
}
