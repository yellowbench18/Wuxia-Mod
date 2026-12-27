package com.example.technique;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

final class LightningPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.LIGHTNING;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }
}
