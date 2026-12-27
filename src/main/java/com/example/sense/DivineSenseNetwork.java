package com.example.sense;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.network.ServerPlayerEntity;

public final class DivineSenseNetwork {
    private static final Map<UUID, DivineSenseFilter> PLAYER_FILTERS = new ConcurrentHashMap<>();

    private DivineSenseNetwork() {}

    public static DivineSenseFilter getFilter(ServerPlayerEntity player) {
        return PLAYER_FILTERS.computeIfAbsent(player.getUuid(), id -> new DivineSenseFilter());
    }

    public static void clear(UUID playerId) {
        PLAYER_FILTERS.remove(playerId);
    }

    public static void updateFilter(
            ServerPlayerEntity player,
            boolean showLava,
            boolean highlightRaiders,
            boolean highlightOrePreset,
            boolean highlightChestsAndSpawners,
            String query) {
        DivineSenseFilter filter = getFilter(player);
        filter.setShowLava(showLava);
        filter.setHighlightRaiders(highlightRaiders);
        filter.setHighlightOrePreset(highlightOrePreset);
        filter.setHighlightChestsAndSpawners(highlightChestsAndSpawners);
        filter.setSearchQuery(query);
    }
}
