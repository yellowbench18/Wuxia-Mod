package com.example.technique;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

final class DefaultPalmTechnique extends AbstractPalmTechnique {
    private final TechniqueElement element;

    DefaultPalmTechnique(TechniqueElement element) {
        this.element = element;
    }

    @Override
    public TechniqueElement element() {
        return element;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.SWEEP_ATTACK;
    }
}
