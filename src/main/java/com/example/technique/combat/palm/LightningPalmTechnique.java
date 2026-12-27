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

public final class LightningPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.LIGHTNING;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }

    @Override
    protected void onTargetHit(
            ServerPlayerEntity caster,
            ServerWorld world,
            PlayerCultivationState cult,
            ProficiencyTier tier,
            LivingEntity target,
            float damage) {
        if (tier.ordinal() >= ProficiencyTier.ADEPT.ordinal()) {
            int duration = 20 + tier.ordinal() * 15;
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, duration, 1, false, true));
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, duration, 0, false, true));
        }
    }

    @Override
    public void spawnImpactEffects(
            ServerWorld world, Vec3d impact, BlockPos center, double radius, int blocksBroken) {
        world.spawnParticles(
                ParticleTypes.SONIC_BOOM, impact.x, impact.y, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
        world.playSound(
                null, center, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.45f, 1.35f);
    }
}
