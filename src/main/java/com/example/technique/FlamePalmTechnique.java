package com.example.technique;

import com.example.cultivation.PlayerCultivationState;
import net.minecraft.server.network.ServerPlayerEntity;

public final class FlamePalmTechnique implements ElementalTechnique {
    @Override
    public TechniqueElement element() {
        return TechniqueElement.FIRE; // Adjust to your enum constant name
    }

    @Override
    public float qiCost(PlayerCultivationState state) {
        return 25f + state.realm.ordinal() * 10f;
    }

    @Override
    public int cooldownTicks() {
        return 40;
    }

    @Override
    public boolean cast(
            ServerPlayerEntity player,
            PlayerCultivationState cultivation,
            TechniqueState tech,
            boolean allowDestruction) {
        // Move your Fire spell raycast/AOE/block-grief guard here
        return false;
    }
}
