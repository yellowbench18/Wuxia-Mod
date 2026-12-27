package com.example.technique;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

final class WaterPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.WATER;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.SPLASH;
    }
}
