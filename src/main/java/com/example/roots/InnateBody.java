package com.example.cultivation;

import java.util.Locale;

public enum InnateBody {
    NONE(1.0f, 1.0f),
    YANG_BODY(1.2f, 1.15f),
    SWORD_BONE(1.1f, 1.3f),
    JADE_VESSEL(1.35f, 1.05f);

    public final float qiRegenMultiplier;
    public final float combatPowerMultiplier;

    InnateBody(float qiRegenMultiplier, float combatPowerMultiplier) {
        this.qiRegenMultiplier = qiRegenMultiplier;
        this.combatPowerMultiplier = combatPowerMultiplier;
    }

    public static InnateBody fromName(String raw) {
        if (raw == null) {
            return NONE;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return NONE;
        }
    }
}
