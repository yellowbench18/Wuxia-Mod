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

public final class WoodPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.WOOD;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.HAPPY_VILLAGER;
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
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 40 + tier.ordinal() * 15, 0, false, true));
        }
        caster.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 30, 0, false, false));
    }

    @Override
    public void spawnImpactEffects(
            ServerWorld world, Vec3d impact, BlockPos center, double radius, int blocksBroken) {
        world.spawnParticles(
                ParticleTypes.COMPOSTER, impact.x, impact.y, impact.z, 16, radius * 0.4, 0.35, radius * 0.4, 0.04);
        world.playSound(
                null, center, SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.PLAYERS, 0.75f, 0.85f);
    }
}
