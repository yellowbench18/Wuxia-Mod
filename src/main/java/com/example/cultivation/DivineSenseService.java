package com.example.cultivation;

import com.example.config.WuxiaConfig;
import com.example.network.CultivationActionPayload;
import com.example.network.DivineSenseResultPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.chunk.WorldChunk;

public final class DivineSenseService {
    private record BlockScanHit(DivineSenseResultPayload.Entry entry, boolean usedInventoryLookup) {}

    private static final int MAX_MATCHES = 256;
    private static final int MAX_SCANNED_BLOCKS_PER_CAST = 120_000;
    private static final int MAX_QUERY_INVENTORY_LOOKUPS = 64;
    private static final long MIN_SCAN_INTERVAL_MS = 1_500L;

    private static final Map<UUID, Long> LAST_SCAN_MS = new ConcurrentHashMap<>();

    private DivineSenseService() {}

    public static void clearPlayerState(UUID playerId) {
        if (playerId != null) {
            LAST_SCAN_MS.remove(playerId);
        }
    }

    public static void scan(ServerPlayerEntity player, int filterMode, String rawQuery) {
        PlayerCultivationState s = CultivationManager.get(player);
        if (!s.realm.hasDivineSense()) {
            player.sendMessage(Text.literal("Divine Sense requires Foundation Establishment."), true);
            return;
        }
        if (s.senseCooldownTicks > 0) {
            player.sendMessage(Text.literal("Divine Sense is on cooldown."), true);
            return;
        }

        long now = System.currentTimeMillis();
        Long lastScan = LAST_SCAN_MS.get(player.getUuid());
        if (lastScan != null && (now - lastScan) < MIN_SCAN_INTERVAL_MS) {
            player.sendMessage(Text.literal("Divine Sense is stabilizing; try again shortly."), true);
            return;
        }

        double radius;
        float cost;
        float cooldownMult;
        if (s.realm.ordinal() >= CultivationRealm.NASCENT_SOUL.ordinal()) {
            radius = 36.0;
            cost = 35f;
            cooldownMult = 0.85f;
        } else if (s.realm.ordinal() >= CultivationRealm.CORE_FORMATION.ordinal()) {
            radius = 24.0;
            cost = 40f;
            cooldownMult = 1.0f;
        } else {
            radius = 12.0;
            cost = 50f;
            cooldownMult = 1.5f;
        }

        if (s.qi < cost) {
            player.sendMessage(Text.literal("Not enough Qi for Divine Sense (" + (int) cost + " needed)."), true);
            return;
        }

        LAST_SCAN_MS.put(player.getUuid(), now);

        int duration = WuxiaConfig.get().senseDurationTicks;
        s.qi -= cost;
        s.senseCooldownTicks = Math.max(20, Math.round(WuxiaConfig.get().senseCooldownTicks * cooldownMult));
        int r = (int) Math.ceil(radius);
        double radiusSq = radius * radius;
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);

        ServerWorld world = player.getServerWorld();

        Box box = player.getBoundingBox().expand(radius);
        List<LivingEntity> entities = world.getEntitiesByClass(
                LivingEntity.class, box, e -> e != player && e.isAlive());
        for (LivingEntity e : entities) {
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, duration, 0, true, false));
        }

        List<DivineSenseResultPayload.Entry> matches = new ArrayList<>();
        BlockPos origin = player.getBlockPos();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        int minChunkX = (origin.getX() - r) >> 4;
        int maxChunkX = (origin.getX() + r) >> 4;
        int minChunkZ = (origin.getZ() - r) >> 4;
        int maxChunkZ = (origin.getZ() + r) >> 4;
        int minY = Math.max(world.getBottomY(), origin.getY() - r);
        int maxY = Math.min(world.getTopY() - 1, origin.getY() + r);

        int scannedBlocks = 0;
        int queryInventoryLookups = 0;
        boolean budgetExhausted = false;

        outer:
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz, false);
                if (chunk == null) {
                    continue;
                }

                if (filterMode == CultivationActionPayload.FILTER_CONTAINERS) {
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be instanceof Inventory inv && be.getPos().getSquaredDistance(origin) <= radiusSq) {
                            int nonEmpty = 0;
                            for (int i = 0; i < inv.size(); i++) {
                                if (!inv.getStack(i).isEmpty()) nonEmpty++;
                            }
                            String name = be.getCachedState().getBlock().getName().getString() + " (" + nonEmpty + " stacks)";
                            matches.add(new DivineSenseResultPayload.Entry(be.getPos().toImmutable(), 0xFFA500, name));
                            if (matches.size() >= MAX_MATCHES * 2) {
                                budgetExhausted = true;
                                break outer;
                            }
                        }
                    }
                    continue;
                }

                int startX = Math.max(origin.getX() - r, cx << 4);
                int endX = Math.min(origin.getX() + r, (cx << 4) + 15);
                int startZ = Math.max(origin.getZ() - r, cz << 4);
                int endZ = Math.min(origin.getZ() + r, (cz << 4) + 15);

                for (int x = startX; x <= endX; x++) {
                    double dx = x - origin.getX();
                    double dxSq = dx * dx;
                    for (int z = startZ; z <= endZ; z++) {
                        double dz = z - origin.getZ();
                        double horizontalSq = dxSq + dz * dz;
                        if (horizontalSq > radiusSq) {
                            continue;
                        }

                        for (int y = minY; y <= maxY; y++) {
                            if (++scannedBlocks > MAX_SCANNED_BLOCKS_PER_CAST) {
                                budgetExhausted = true;
                                break outer;
                            }
                            double dy = y - origin.getY();
                            if (horizontalSq + dy * dy > radiusSq) {
                                continue;
                            }
                            pos.set(x, y, z);
                            BlockState state = chunk.getBlockState(pos);
                            if (state.isAir()) {
                                continue;
                            }

                            boolean allowInventoryLookup = queryInventoryLookups < MAX_QUERY_INVENTORY_LOOKUPS;
                            BlockScanHit hit = evaluateBlock(
                                    chunk, pos, state, filterMode, query, allowInventoryLookup);
                            if (hit != null) {
                                if (hit.usedInventoryLookup()) {
                                    queryInventoryLookups++;
                                }
                                matches.add(hit.entry());
                                if (matches.size() >= MAX_MATCHES * 2) {
                                    budgetExhausted = true;
                                    break outer;
                                }
                            }
                        }
                    }
                }
            }
        }

        matches.sort(Comparator.comparingDouble(e -> e.pos().getSquaredDistance(origin)));
        if (matches.size() > MAX_MATCHES) {
            matches = new ArrayList<>(matches.subList(0, MAX_MATCHES));
        }

        ServerPlayNetworking.send(player, new DivineSenseResultPayload(duration, true, matches));

        String suffix = budgetExhausted ? " (capped)" : "";
        player.sendMessage(Text.literal(
                "Divine Sense (" + (int) radius + "m): " + entities.size() + " entities, "
                        + matches.size() + " targets detected" + suffix + "."), true);
        CultivationManager.markDirty(player);
        CultivationManager.sync(player);
    }

    private static BlockScanHit evaluateBlock(
            WorldChunk chunk,
            BlockPos pos,
            BlockState state,
            int filterMode,
            String query,
            boolean allowInventoryLookup) {
        if (filterMode == CultivationActionPayload.FILTER_CONTAINERS) {
            BlockEntity be = chunk.getBlockEntity(pos);
            if (be instanceof Inventory inv) {
                int nonEmpty = 0;
                for (int i = 0; i < inv.size(); i++) {
                    if (!inv.getStack(i).isEmpty()) nonEmpty++;
                }
                String name = state.getBlock().getName().getString() + " (" + nonEmpty + " stacks)";
                return new BlockScanHit(
                        new DivineSenseResultPayload.Entry(pos.toImmutable(), 0xFFA500, name), false);
            }
            return null;
        }

        if (filterMode == CultivationActionPayload.FILTER_QUERY) {
            if (query.isEmpty()) return null;

            Identifier blockId = Registries.BLOCK.getId(state.getBlock());
            if (blockId.toString().contains(query)) {
                return new BlockScanHit(
                        new DivineSenseResultPayload.Entry(
                                pos.toImmutable(), 0x00FFAA, state.getBlock().getName().getString()),
                        false);
            }

            if (!allowInventoryLookup) {
                return null;
            }

            BlockEntity be = chunk.getBlockEntity(pos);
            if (be instanceof Inventory inv) {
                for (int i = 0; i < inv.size(); i++) {
                    ItemStack stack = inv.getStack(i);
                    if (!stack.isEmpty()) {
                        Identifier itemId = Registries.ITEM.getId(stack.getItem());
                        if (itemId.toString().contains(query)) {
                            return new BlockScanHit(
                                    new DivineSenseResultPayload.Entry(
                                            pos.toImmutable(), 0xFF55FF, "Container: " + stack.getName().getString()),
                                    true);
                        }
                    }
                }
            }
            return null;
        }

        int color = getOreColor(state, filterMode == CultivationActionPayload.FILTER_VALUABLES);
        if (color != 0) {
            return new BlockScanHit(
                    new DivineSenseResultPayload.Entry(
                            pos.toImmutable(), color, state.getBlock().getName().getString()),
                    false);
        }
        return null;
    }

    private static int getOreColor(BlockState state, boolean valuablesOnly) {
        if (state.isIn(BlockTags.DIAMOND_ORES)) return 0x33EBFF;
        if (state.isIn(BlockTags.EMERALD_ORES)) return 0x17DD62;
        if (state.isIn(BlockTags.GOLD_ORES)) return 0xFFD700;
        if (valuablesOnly) return 0;

        if (state.isIn(BlockTags.IRON_ORES)) return 0xD8AF93;
        if (state.isIn(BlockTags.REDSTONE_ORES)) return 0xFF3333;
        if (state.isIn(BlockTags.LAPIS_ORES)) return 0x26619C;
        if (state.isIn(BlockTags.COPPER_ORES)) return 0xE77C56;
        if (state.isIn(BlockTags.COAL_ORES)) return 0x555555;
        return 0;
    }
}
