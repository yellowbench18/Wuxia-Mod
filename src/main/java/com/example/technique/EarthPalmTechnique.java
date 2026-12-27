package com.example.technique;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

final class EarthPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.EARTH;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.POOF;
    }
}
