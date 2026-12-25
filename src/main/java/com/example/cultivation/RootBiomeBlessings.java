package com.example.cultivation;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

public final class RootBiomeBlessings {
    private RootBiomeBlessings() {
    }

    public static void tickSecond(ServerPlayerEntity player, PlayerCultivationState state) {
        if (state.spiritualRoot == SpiritualRoot.NONE) {
            state.activeBiomeBlessing = false;
            return;
        }

        boolean matched = matchesEnvironment(player, state.spiritualRoot);
        state.activeBiomeBlessing = matched;

        if (!matched) {
            return;
        }

        // Refresh 2-second subtle passive effects every 20 ticks
        switch (state.spiritualRoot) {
            case FIRE -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 45, 0, true, false));
            case WATER -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 45, 0, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 45, 0, true, false));
            }
            case WOOD -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 45, 0, true, false));
            case EARTH -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 45, 0, true, false));
            case METAL -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 45, 0, true, false));
            case HEAVENLY -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 45, 0, true, false));
            default -> {
            }
        }
    }

    public static boolean matchesEnvironment(ServerPlayerEntity player, SpiritualRoot root) {
        ServerWorld world = player.getServerWorld();
        BlockPos pos = player.getBlockPos();
        RegistryEntry<Biome> biome = world.getBiome(pos);

        return switch (root) {
            case FIRE -> biome.isIn(BiomeTags.IS_BADLANDS)
                    || biome.isIn(BiomeTags.IS_NETHER)
                    || biome.matchesKey(BiomeKeys.DESERT)
                    || isNearHeatSource(world, pos);
            case WATER -> player.isTouchingWaterOrRain()
                    || biome.isIn(BiomeTags.IS_OCEAN)
                    || biome.isIn(BiomeTags.IS_RIVER)
                    || biome.isIn(BiomeTags.IS_BEACH);
            case WOOD -> biome.isIn(BiomeTags.IS_FOREST)
                    || biome.isIn(BiomeTags.IS_JUNGLE)
                    || biome.isIn(BiomeTags.IS_TAIGA);
            case EARTH -> biome.isIn(BiomeTags.IS_MOUNTAIN)
                    || biome.isIn(BiomeTags.IS_HILL)
                    || pos.getY() >= 95;
            case METAL -> pos.getY() < 32 || isNearOreOrMetal(world, pos);
            case HEAVENLY -> true;
            case NONE -> false;
        };
    }

    private static boolean isNearHeatSource(ServerWorld world, BlockPos center) {
        for (BlockPos p : BlockPos.iterateOutwards(center, 3, 2, 3)) {
            BlockState s = world.getBlockState(p);
            if (s.isOf(Blocks.LAVA) || s.isOf(Blocks.MAGMA_BLOCK) || s.isOf(Blocks.FIRE)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNearOreOrMetal(ServerWorld world, BlockPos center) {
        for (BlockPos p : BlockPos.iterateOutwards(center, 2, 2, 2)) {
            BlockState s = world.getBlockState(p);
            if (s.isIn(ConventionalBlockTags.ORES) || s.isOf(Blocks.IRON_BLOCK) || s.isOf(Blocks.GOLD_BLOCK)) {
                return true;
            }
        }
        return false;
    }
}
