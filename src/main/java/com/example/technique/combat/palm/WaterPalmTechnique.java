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

public final class WaterPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.WATER;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.SPLASH;
    }

    @Override
    protected void onTargetHit(
            ServerPlayerEntity caster,
            ServerWorld world,
            PlayerCultivationState cult,
            ProficiencyTier tier,
            LivingEntity target,
            float damage) {
        int duration = 30 + tier.ordinal() * 20;
        int amplifier = tier.ordinal() >= ProficiencyTier.MASTER.ordinal() ? 2 : 1;
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, duration, amplifier, false, true));
        target.extinguish();
    }

    @Override
    public void spawnImpactEffects(
            ServerWorld world, Vec3d impact, BlockPos center, double radius, int blocksBroken) {
        world.spawnParticles(
                ParticleTypes.BUBBLE_POP, impact.x, impact.y, impact.z, 18, radius * 0.45, 0.3, radius * 0.45, 0.05);
        world.playSound(
                null, center, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 0.8f, 0.95f);
    }
}
