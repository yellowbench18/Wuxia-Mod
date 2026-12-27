package com.example.technique.combat.palm;

import com.example.technique.TechniqueElement;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

public final class DefaultPalmTechnique extends AbstractPalmTechnique {
    private final TechniqueElement element;

    public DefaultPalmTechnique(TechniqueElement element) {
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

