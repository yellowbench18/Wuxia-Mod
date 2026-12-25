package com.example.cultivation;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;

public final class BareHandMining {
    private BareHandMining() {}

    public static int realmOrdinal(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            return CultivationManager.get(serverPlayer).realm.ordinal();
        }
        // Client-side: wire this to your synced client realm ordinal from CultivationSyncPayload
        return ClientRealmCache.getRealmOrdinal();
    }

    public static boolean canHarvestBareHand(PlayerEntity player, BlockState state) {
        if (!player.getMainHandStack().isEmpty()) return false;
        int tier = realmOrdinal(player);

        if (state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.PLANKS)) {
            return tier >= 1;
        }
        if (state.isIn(BlockTags.COAL_ORES) || state.isIn(BlockTags.COPPER_ORES)) {
            return tier >= 3;
        }
        if (state.isIn(BlockTags.IRON_ORES)
                || state.isIn(BlockTags.GOLD_ORES)
                || state.isIn(BlockTags.REDSTONE_ORES)
                || state.isIn(BlockTags.LAPIS_ORES)
                || state.isIn(BlockTags.DIAMOND_ORES)
                || state.isIn(BlockTags.EMERALD_ORES)) {
            return tier >= 5;
        }
        return false;
    }

    public static float modifyBreakingSpeed(PlayerEntity player, BlockState state, float currentSpeed) {
        if (!player.getMainHandStack().isEmpty()) return currentSpeed;
        int tier = realmOrdinal(player);
        if (tier <= 0) return currentSpeed;

        float multiplier = 1.0f + (tier * 1.35f);
        if (state.isIn(BlockTags.LOGS)) {
            multiplier *= 1.5f;
        }
        return Math.max(currentSpeed, currentSpeed * multiplier);
    }

    public static final class ClientRealmCache {
        private static volatile int realmOrdinal = 0;
        private ClientRealmCache() {}
        public static void setRealmOrdinal(int ordinal) { realmOrdinal = Math.max(0, ordinal); }
        public static int getRealmOrdinal() { return realmOrdinal; }
    }
}
