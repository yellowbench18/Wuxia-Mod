package com.example.technique;

import com.example.cultivation.PlayerCultivationState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

final class FlamePalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.FIRE;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.FLAME;
    }

    @Override
    protected void onTargetHit(
            ServerPlayerEntity caster,
            ServerWorld world,
            PlayerCultivationState cult,
            ProficiencyTier tier,
            LivingEntity target,
            float damage) {
        target.setOnFireFor(2 + tier.ordinal());
    }
}
