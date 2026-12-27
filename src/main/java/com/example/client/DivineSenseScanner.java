package com.example.sense.client;

import com.example.sense.DivineSenseFilter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class DivineSenseScanner {
    public enum BlockKind {
        LAVA,
        SELECTED,
        ORE,
        CONTAINER_OR_SPAWNER
    }

    public record BlockHit(BlockPos pos, BlockKind kind) {}

    public record EntityHit(Entity entity, boolean isRaider, boolean isSelected) {}

    public record ScanSnapshot(List<BlockHit> blocks, List<EntityHit> entities) {
        public static final ScanSnapshot EMPTY = new ScanSnapshot(List.of(), List.of());
    }

    private static final int MAX_BLOCK_HITS = 512;
    private static final int MAX_ENTITY_HITS = 128;

    private int tickCounter = 0;
    private ScanSnapshot latest = ScanSnapshot.EMPTY;

    public ScanSnapshot latest() {
        return latest;
    }

    public void tick(ClientWorld world, Vec3d origin, int radius, int intervalTicks, DivineSenseFilter filter) {
        if (world == null || origin == null || radius <= 0) {
            latest = ScanSnapshot.EMPTY;
            return;
        }
        if (++tickCounter < Math.max(1, intervalTicks)) {
            return;
        }
        tickCounter = 0;

        List<BlockHit> blocks = scanBlocks(world, origin, radius, filter);
        List<EntityHit> entities = scanEntities(world, origin, radius, filter);
        latest = new ScanSnapshot(blocks, entities);
    }

    private static List<BlockHit> scanBlocks(ClientWorld world, Vec3d origin, int radius, DivineSenseFilter filter) {
        BlockPos center = BlockPos.ofFloored(origin);
        int rSq = radius * radius;
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        List<BlockHit> hits = new ArrayList<>();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > rSq) {
                        continue;
                    }
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState state = world.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }

                    Identifier id = DivineSenseFilter.blockId(state.getBlock());
                    if (!filter.matchesBlock(state.getBlock(), id)) {
                        continue;
                    }

                    BlockKind kind = classifyBlock(state, id, filter);
                    hits.add(new BlockHit(cursor.toImmutable(), kind));
                }
            }
        }

        if (hits.size() > MAX_BLOCK_HITS) {
            hits.sort(Comparator.comparingDouble(h -> h.pos().getSquaredDistance(origin.x, origin.y, origin.z)));
            // Keep lava hazards visible even in dense caves when trimming
            List<BlockHit> trimmed = new ArrayList<>(MAX_BLOCK_HITS);
            for (BlockHit hit : hits) {
                if (hit.kind() == BlockKind.LAVA && trimmed.size() < MAX_BLOCK_HITS / 2) {
                    trimmed.add(hit);
                }
            }
            for (BlockHit hit : hits) {
                if (trimmed.size() >= MAX_BLOCK_HITS) break;
                if (hit.kind() != BlockKind.LAVA) {
                    trimmed.add(hit);
                }
            }
            return trimmed;
        }
        return hits;
    }

    private static BlockKind classifyBlock(BlockState state, Identifier id, DivineSenseFilter filter) {
        if (filter.showLava() && (state.getBlock() == Blocks.LAVA || id.getPath().contains("lava"))) {
            return BlockKind.LAVA;
        }
        if (filter.selectedBlocks().contains(id)) {
            return BlockKind.SELECTED;
        }
        String path = id.getPath();
        if (path.endsWith("_ore") || path.contains("ancient_debris") || path.contains("spirit_stone")) {
            return BlockKind.ORE;
        }
        return BlockKind.CONTAINER_OR_SPAWNER;
    }

    private static List<EntityHit> scanEntities(ClientWorld world, Vec3d origin, int radius, DivineSenseFilter filter) {
        Box box = Box.from(origin).expand(radius);
        List<EntityHit> hits = new ArrayList<>();

        for (LivingEntity entity : world.getEntitiesByClass(LivingEntity.class, box, e -> e.isAlive() && !e.isSpectator())) {
            if (entity.squaredDistanceTo(origin) > (double) radius * radius) {
                continue;
            }
            Identifier id = DivineSenseFilter.entityId(entity.getType());
            boolean isRaider = entity instanceof RaiderEntity;
            boolean isSelected = filter.selectedEntities().contains(id);

            if (filter.matchesEntity(entity.getType(), id, isRaider)) {
                hits.add(new EntityHit(entity, isRaider, isSelected));
                if (hits.size() >= MAX_ENTITY_HITS) {
                    break;
                }
            }
        }

        // Raiders first so raid stragglers are never drowned out
        hits.sort((a, b) -> Boolean.compare(b.isRaider(), a.isRaider()));
        return hits;
    }
}
