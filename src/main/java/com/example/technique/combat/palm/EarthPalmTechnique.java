package com.example.technique.combat.palm;

import com.example.cultivation.PlayerCultivationState;
import com.example.technique.ProficiencyTier;
import com.example.technique.TechniqueElement;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class EarthPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.EARTH;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.POOF;
    }

    @Override
    protected void onTargetHit(
            ServerPlayerEntity caster,
            ServerWorld world,
            PlayerCultivationState cult,
            ProficiencyTier tier,
            LivingEntity target,
            float damage) {
        Vec3d lift = target.getPos().subtract(caster.getPos()).normalize().multiply(0.45);
        target.addVelocity(lift.x, 0.22 + tier.ordinal() * 0.05, lift.z);
        target.velocityModified = true;
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 40 + tier.ordinal() * 15, 0, false, true));
    }

    @Override
    public void spawnImpactEffects(
            ServerWorld world, Vec3d impact, BlockPos center, double radius, int blocksBroken) {
        int dustCount = 14 + Math.min(20, blocksBroken * 2);
        world.spawnParticles(
                ParticleTypes.CAMPFIRE_COSY_SMOKE, impact.x, impact.y, impact.z, dustCount, radius * 0.45, 0.25, radius * 0.45, 0.03);
        world.playSound(
                null, center, SoundEvents.BLOCK_STONE_BREAK, SoundCategory.PLAYERS, 0.9f, 0.7f);
    }
}
