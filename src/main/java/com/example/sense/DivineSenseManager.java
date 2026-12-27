package com.example.sense;

import com.example.cultivation.CultivationRealm;
import com.example.cultivation.PlayerCultivationState;
import com.example.network.CultivationActionPayload;
import com.example.network.DivineSenseResultPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class DivineSenseManager {
    private static final int MAX_BLOCK_ENTRIES = 256;
    private static final int MAX_LAVA_ENTRIES = 64;
    private static final int MAX_ENTITY_ENTRIES = 64;

    private DivineSenseManager() {}

    public static ScanOutput scan(
            ServerPlayerEntity player,
            ServerWorld world,
            PlayerCultivationState cult,
            int filterMode,
            String query,
            DivineSenseFilter filter) {
        CultivationRealm realm = cult.realm;
        int radius = 16 + realm.ordinal() * 6;
        int durationTicks = 100 + realm.ordinal() * 40;
        boolean fullbright = realm.ordinal() >= CultivationRealm.FOUNDATION_ESTABLISHMENT.ordinal();

        BlockPos center = player.getBlockPos();
        int rSq = radius * radius;
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        List<DivineSenseResultPayload.Entry> entries = new ArrayList<>();

        // 1. Blocks: keep exact BlockPos, prioritize non-lava targets over lava budget
        List<BlockCandidate> targetCandidates = new ArrayList<>();
        List<BlockCandidate> lavaCandidates = new ArrayList<>();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > rSq) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState state = world.getBlockState(cursor);
                    if (state.isAir()) continue;

                    Identifier id = DivineSenseFilter.blockId(state.getBlock());
                    boolean isLava = state.getBlock() == Blocks.LAVA || id.getPath().contains("lava");
                    if (isLava) {
                        if (filter.showLava()) {
                            lavaCandidates.add(new BlockCandidate(cursor.toImmutable(), 0xFF5500, true));
                        }
                        continue;
                    }

                    int color = classifyBlockColor(state, id, filterMode, query, filter);
                    if (color != 0) {
                        targetCandidates.add(new BlockCandidate(cursor.toImmutable(), color, false));
                    }
                }
            }
        }

        targetCandidates.sort(Comparator.comparingDouble(c -> c.pos.getSquaredDistance(center)));
        lavaCandidates.sort(Comparator.comparingDouble(c -> c.pos.getSquaredDistance(center)));

        int lavaBudget = filter.showLava() ? Math.min(MAX_LAVA_ENTRIES, lavaCandidates.size()) : 0;
        int targetLimit = Math.max(0, MAX_BLOCK_ENTRIES - lavaBudget);

        int addedTargets = 0;
        for (BlockCandidate c : targetCandidates) {
            if (addedTargets >= targetLimit) break;
            entries.add(new DivineSenseResultPayload.Entry(c.pos, c.colorRgb, "block"));
            addedTargets++;
        }

        // Fill any unused block slots with extra targets before adding lava
        if (addedTargets < MAX_BLOCK_ENTRIES && targetCandidates.size() > addedTargets) {
            for (int i = addedTargets; i < targetCandidates.size() && entries.size() < MAX_BLOCK_ENTRIES; i++) {
                BlockCandidate c = targetCandidates.get(i);
                entries.add(new DivineSenseResultPayload.Entry(c.pos, c.colorRgb, "block"));
            }
        }

        int addedLava = 0;
        for (BlockCandidate c : lavaCandidates) {
            if (addedLava >= MAX_LAVA_ENTRIES || entries.size() >= MAX_BLOCK_ENTRIES + MAX_LAVA_ENTRIES) break;
            entries.add(new DivineSenseResultPayload.Entry(c.pos, c.colorRgb, "lava"));
            addedLava++;
        }

        // 2. Raid stragglers & living entities
        if (filter.highlightRaiders() || filter.highlightAllEntities() || !filter.selectedEntities().isEmpty()) {
            Box area = new Box(center).expand(radius);
            List<LivingEntity> entities = world.getEntitiesByClass(
                    LivingEntity.class, area, e -> e != player && e.isAlive() && !e.isSpectator());
            entities.sort(Comparator
                    .comparing((LivingEntity e) -> !(e instanceof RaiderEntity))
                    .thenComparingDouble(e -> e.squaredDistanceTo(player)));

            int entityAdded = 0;
            for (LivingEntity entity : entities) {
                if (entityAdded >= MAX_ENTITY_ENTRIES) break;
                boolean isRaider = entity instanceof RaiderEntity;
                Identifier id = DivineSenseFilter.entityId(entity.getType());
                if (!filter.matchesEntity(entity.getType(), id, isRaider)) continue;

                int color = isRaider ? 0xFF3B3B : (filter.selectedEntities().contains(id) ? 0x33EBFF : 0xFACC15);
                String label = isRaider ? "raider:" + id : id.toString();
                entries.add(new DivineSenseResultPayload.Entry(entity.getBlockPos(), color, label));
                entityAdded++;
            }
        }

        return new ScanOutput(entries, durationTicks, fullbright);
    }

    private static int classifyBlockColor(
            BlockState state, Identifier id, int filterMode, String query, DivineSenseFilter filter) {
        if (filter.selectedBlocks().contains(id)) {
            return 0x22D3EE;
        }

        String normalizedQuery = query == null ? "" : query.trim().toLowerCase();
        if (filterMode == CultivationActionPayload.FILTER_QUERY && !normalizedQuery.isEmpty()) {
            return id.toString().toLowerCase().contains(normalizedQuery) ? 0xC084FC : 0;
        }

        return switch (filterMode) {
            case CultivationActionPayload.FILTER_CONTAINERS ->
                    filter.matchesBlock(state.getBlock(), id) && isContainer(id) ? 0xFBBF24 : 0;
            case CultivationActionPayload.FILTER_VALUABLES ->
                    isOre(id) ? 0x34D399 : (isContainer(id) ? 0xFBBF24 : 0);
            default -> isOre(id) ? 0x34D399 : 0;
        };
    }

    private static boolean isOre(Identifier id) {
        String p = id.getPath();
        return p.endsWith("_ore") || p.contains("ancient_debris") || p.contains("spirit_stone");
    }

    private static boolean isContainer(Identifier id) {
        String p = id.getPath();
        return p.contains("chest") || p.contains("barrel") || p.contains("spawner") || p.contains("vault");
    }

    private record BlockCandidate(BlockPos pos, int colorRgb, boolean isLava) {}

    public record ScanOutput(List<DivineSenseResultPayload.Entry> entries, int durationTicks, boolean fullbright) {}
}
