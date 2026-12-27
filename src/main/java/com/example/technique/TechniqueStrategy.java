package com.example.technique;

import com.example.cultivation.PlayerCultivationState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public interface TechniqueStrategy {
    TechniqueElement element();

    default float qiCost(PlayerCultivationState cult) {
        return Math.max(12f, cult.realm.palmCost() * 1.15f);
    }

    default int cooldownTicks(PlayerCultivationState cult, ProficiencyTier tier) {
        int baseCooldownTicks = 40 + cult.realm.ordinal() * 4;
        return Math.max(12, Math.round(baseCooldownTicks * tier.cooldownMultiplier));
    }

    default int destructionRadius(PlayerCultivationState cult, ProficiencyTier tier) {
        int base = switch (tier) {
            case INITIATE -> 0;
            case ADEPT -> 1;
            case MASTER -> 2;
            case GRANDMASTER -> 3;
        };
        int realmBonus = cult.realm.ordinal() >= com.example.cultivation.CultivationRealm.CORE_FORMATION.ordinal() ? 1 : 0;
        return Math.min(5, Math.round((base + realmBonus) * (0.6f + element().baseDestructionWeight)));
    }

    void cast(
            ServerPlayerEntity player,
            ServerWorld world,
            PlayerCultivationState cult,
            TechniqueState tech,
            ProficiencyTier tier,
            boolean allowTerrainDestruction);

    default void spawnImpactEffects(ServerWorld world, Vec3d impact, BlockPos center, double radius, int blocksBroken) {}
}
