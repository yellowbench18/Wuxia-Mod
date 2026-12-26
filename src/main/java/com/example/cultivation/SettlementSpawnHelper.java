package com.example.cultivation;

import com.example.config.WuxiaConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

public final class SettlementSpawnHelper {
    private SettlementSpawnHelper() {}

    public static void handleInitialSpawn(ServerPlayerEntity player, PlayerCultivationState state) {
        if (state.joinedBefore) return;
        state.joinedBefore = true;
        CultivationManager.markDirty(player);

        WuxiaConfig cfg = WuxiaConfig.get();
        if (!cfg.teleportNewPlayersToSettlement || cfg.settlementSpawnMode == WuxiaConfig.SettlementSpawnMode.VANILLA_SPAWN) {
            return;
        }

        ServerWorld world = player.getServerWorld();
        BlockPos origin = player.getBlockPos();
        BlockPos target = resolveSettlementPos(world, origin, cfg);

        if (target != null) {
            world.getChunk(target);
            int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, target.getX(), target.getZ());
            player.teleport(world, target.getX() + 0.5, Math.max(topY + 1, world.getSeaLevel() + 1), target.getZ() + 0.5,
                    player.getYaw(), player.getPitch());
            player.sendMessage(Text.literal("Your cultivation journey begins at a nearby settlement.")
                    .formatted(Formatting.GOLD), false);
        }
    }

    private static BlockPos resolveSettlementPos(ServerWorld world, BlockPos origin, WuxiaConfig cfg) {
        boolean townsModLoaded = FabricLoader.getInstance().isModLoaded(cfg.futureTownsModId);

        if (cfg.settlementSpawnMode == WuxiaConfig.SettlementSpawnMode.TOWNS_AND_TOWERS_IF_PRESENT && townsModLoaded) {
            // Future hook: add custom structure tag lookup for yangs_towers_and_towns here when integrated
        }

        return world.locateStructure(StructureTags.VILLAGE, origin, cfg.settlementSearchRadiusChunks, false);
    }
}
