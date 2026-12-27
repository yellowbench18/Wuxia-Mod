package com.example.technique;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

final class WoodPalmTechnique extends AbstractPalmTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.WOOD;
    }

    @Override
    protected ParticleEffect particle() {
        return ParticleTypes.HAPPY_VILLAGER;
    }
}
