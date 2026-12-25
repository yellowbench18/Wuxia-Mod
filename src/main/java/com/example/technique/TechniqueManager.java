package com.example.technique;

import com.example.cultivation.CultivationManager;
import com.example.cultivation.CultivationRealm;
import com.example.cultivation.PlayerCultivationState;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class TechniqueManager {
    private TechniqueManager() {}

    public static TechniqueState get(ServerPlayerEntity player) {
        return CultivationManager.get(player).techniqueState;
    }

    public static void tick(ServerPlayerEntity player) {
        get(player).tickCooldowns();
    }

    public static void castElementalSpell(ServerPlayerEntity player, TechniqueElement element, boolean allowTerrainDestruction) {
        PlayerCultivationState cult = CultivationManager.get(player);
        TechniqueState tech = get(player);
        tech.selectedElement = element;

        int cd = tech.getCooldown(element);
        if (cd > 0) {
            player.sendMessage(Text.literal(element.title + " technique cooling down (" + (cd / 20 + 1) + "s).")
                    .formatted(Formatting.GRAY), true);
            return;
        }

        float qiCost = Math.max(12f, cult.realm.palmCost() * 1.15f);
        if (cult.qi < qiCost) {
            player.sendMessage(Text.literal("Not enough Qi for " + element.title + " spell (" + (int) qiCost + " needed).")
                    .formatted(Formatting.RED), true);
            return;
        }

        ProficiencyTier tier = tech.getTier(element);
        float affinity = element.affinityMultiplier(cult.spiritualRoot);
        float stageBonus = 1.0f + (cult.minorStage - 1) * 0.04f;

        cult.qi -= qiCost;
        int baseCooldownTicks = 40 + cult.realm.ordinal() * 4;
        int finalCooldown = Math.max(12, Math.round(baseCooldownTicks * tier.cooldownMultiplier));
        tech.setCooldown(element, finalCooldown);

        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d impact = player.getEyePos().add(look.multiply(5.5));
        double radius = (2.2 + cult.realm.ordinal() * 0.35) * tier.radiusMultiplier;
        float damage = cult.realm.palmDamage()
                * element.baseDamageMultiplier
                * tier.damageMultiplier
                * affinity
                * cult.innateBody.combatPowerMultiplier
                * stageBonus;

        ServerWorld world = player.getServerWorld();
        Box area = Box.from(impact).expand(radius);
        int hitCount = 0;
        var src = player.getDamageSources().playerAttack(player);

        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> e != player && e.isAlive() && e.isAttackable())) {
            target.damage(src, damage);
            Vec3d push = target.getPos().subtract(player.getPos()).normalize().multiply(1.1);
            target.addVelocity(push.x, 0.32, push.z);
            target.velocityModified = true;
            hitCount++;
        }

        int blocksBroken = 0;
        if (allowTerrainDestruction && canDestroyTerrain(cult.realm, tier)) {
            blocksBroken = applyScaledDestruction(world, BlockPos.ofFloored(impact), computeDestructionRadius(cult.realm, tier, element));
        }

        int xpGain = 12 + hitCount * 8 + Math.min(20, blocksBroken);
        boolean rankedUp = tech.awardXp(element, xpGain);

        spawnSpellParticles(world, impact, element, radius);
        world.playSound(null, BlockPos.ofFloored(impact), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.65f, 1.15f);


        CultivationManager.markDirty(player);
        CultivationManager.sync(player);

        player.sendMessage(Text.literal(
                element.title + " Palm [" + tier.title + "] -> " + String.format("%.1f", damage) + " dmg"
                        + (blocksBroken > 0 ? " | " + blocksBroken + " blocks shattered" : "")
                        + " (+" + xpGain + " XP)")
                .formatted(Formatting.AQUA), true);

        if (rankedUp) {
            ProficiencyTier newTier = tech.getTier(element);
            player.sendMessage(Text.literal("Technique Mastery! " + element.title + " reached " + newTier.title + "!")
                    .formatted(Formatting.GOLD, Formatting.BOLD), false);
        }
    }

    private static boolean canDestroyTerrain(CultivationRealm realm, ProficiencyTier tier) {
        return realm.ordinal() >= CultivationRealm.FOUNDATION_ESTABLISHMENT.ordinal()
                && tier.ordinal() >= ProficiencyTier.ADEPT.ordinal();
    }

    private static int computeDestructionRadius(CultivationRealm realm, ProficiencyTier tier, TechniqueElement element) {
        int base = switch (tier) {
            case INITIATE -> 0;
            case ADEPT -> 1;
            case MASTER -> 2;
            case GRANDMASTER -> 3;
        };
        int realmBonus = realm.ordinal() >= CultivationRealm.CORE_FORMATION.ordinal() ? 1 : 0;
        return Math.min(5, Math.round((base + realmBonus) * (0.6f + element.baseDestructionWeight)));
    }

    private static int applyScaledDestruction(ServerWorld world, BlockPos center, int radius) {
        if (radius <= 0) return 0;
        int broken = 0;
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -1; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState state = world.getBlockState(cursor);
                    if (state.isAir() || state.getHardness(world, cursor) < 0f || state.getHardness(world, cursor) > 4.0f) {
                        continue;
                    }
                    world.breakBlock(cursor, true);
                    broken++;
                }
            }
        }
        return broken;
    }

    private static void spawnSpellParticles(ServerWorld world, Vec3d pos, TechniqueElement element, double radius) {
        var particle = switch (element) {
            case FIRE -> ParticleTypes.FLAME;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case WATER -> ParticleTypes.SPLASH;
            case WOOD -> ParticleTypes.HAPPY_VILLAGER;
            case EARTH -> ParticleTypes.POOF;
            default -> ParticleTypes.SWEEP_ATTACK;
        };
        world.spawnParticles(particle, pos.x, pos.y, pos.z, 24, radius * 0.4, 0.4, radius * 0.4, 0.08);
    }
}
