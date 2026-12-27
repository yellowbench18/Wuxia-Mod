package com.example.technique.combat.palm;

import com.example.cultivation.CultivationManager;
import com.example.cultivation.CultivationRealm;
import com.example.cultivation.PlayerCultivationState;
import com.example.technique.ProficiencyTier;
import com.example.technique.TechniqueElement;
import com.example.technique.TechniqueState;
import com.example.technique.TechniqueStrategy;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public abstract class AbstractPalmTechnique implements TechniqueStrategy {
    protected abstract ParticleEffect particle();

    @Override
    public final void cast(
            ServerPlayerEntity player,
            ServerWorld world,
            PlayerCultivationState cult,
            TechniqueState tech,
            ProficiencyTier tier,
            boolean allowTerrainDestruction) {
        TechniqueElement element = element();
        float qiCost = qiCost(cult);
        float affinity = element.affinityMultiplier(cult.spiritualRoot);
        float stageBonus = 1.0f + (cult.minorStage - 1) * 0.04f;

        cult.qi -= qiCost;
        tech.setCooldown(element, cooldownTicks(cult, tier));

        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d impact = player.getEyePos().add(look.multiply(5.5));
        BlockPos impactPos = BlockPos.ofFloored(impact);
        double radius = (2.2 + cult.realm.ordinal() * 0.35) * tier.radiusMultiplier;
        float damage = cult.realm.palmDamage()
                * element.baseDamageMultiplier
                * tier.damageMultiplier
                * affinity
                * cult.innateBody.combatPowerMultiplier
                * stageBonus;

        Box area = Box.from(impact).expand(radius);
        int hitCount = 0;
        var src = player.getDamageSources().playerAttack(player);

        for (LivingEntity target : world.getEntitiesByClass(
                LivingEntity.class, area, e -> e != player && e.isAlive() && e.isAttackable())) {
            target.damage(src, damage);
            Vec3d push = target.getPos().subtract(player.getPos()).normalize().multiply(1.1);
            target.addVelocity(push.x, 0.32, push.z);
            target.velocityModified = true;
            onTargetHit(player, world, cult, tier, target, damage);
            hitCount++;
        }

        int blocksBroken = 0;
        if (allowTerrainDestruction && canDestroyTerrain(cult.realm, tier)) {
            blocksBroken = breakTerrain(world, impactPos, destructionRadius(cult, tier));
        }

        int xpGain = 12 + hitCount * 8 + Math.min(20, blocksBroken);
        boolean rankedUp = tech.awardXp(element, xpGain);

        world.spawnParticles(particle(), impact.x, impact.y, impact.z, 24, radius * 0.4, 0.4, radius * 0.4, 0.08);
        spawnImpactEffects(world, impact, impactPos, radius, blocksBroken);
        world.playSound(
                null, impactPos, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.65f, 1.15f);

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

    protected void onTargetHit(
            ServerPlayerEntity caster,
            ServerWorld world,
            PlayerCultivationState cult,
            ProficiencyTier tier,
            LivingEntity target,
            float damage) {}

    private static boolean canDestroyTerrain(CultivationRealm realm, ProficiencyTier tier) {
        return realm.ordinal() >= CultivationRealm.FOUNDATION_ESTABLISHMENT.ordinal()
                && tier.ordinal() >= ProficiencyTier.ADEPT.ordinal();
    }

    private static int breakTerrain(ServerWorld world, BlockPos center, int radius) {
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
}
