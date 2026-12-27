package com.example.technique.combat.palm;

import com.example.cultivation.PlayerCultivationState;
import com.example.technique.ProficiencyTier;
import com.example.technique.TechniqueElement;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class FlamePalmTechnique extends AbstractPalmTechnique {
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
