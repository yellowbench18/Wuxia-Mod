package com.example.cultivation;

import java.util.Locale;

public enum SpiritualRoot {
    NONE(0x9CA3AF, 1.0f),
    METAL(0xE5E7EB, 1.25f),
    WOOD(0x22C55E, 1.25f),
    WATER(0x38BDF8, 1.25f),
    FIRE(0xEF4444, 1.25f),
    EARTH(0xD97706, 1.25f),
    HEAVENLY(0xF59E0B, 1.5f);

    public final int colorRgb;
    public final float baseAffinityMultiplier;

    SpiritualRoot(int colorRgb, float baseAffinityMultiplier) {
        this.colorRgb = colorRgb;
        this.baseAffinityMultiplier = baseAffinityMultiplier;
    }

    public float affinityMultiplier(int purity) {
        if (this == NONE) {
            return 1.0f;
        }
        int clamped = Math.max(1, Math.min(100, purity));
        return 1.0f + (baseAffinityMultiplier - 1.0f) * (clamped / 100.0f);
    }

    public static SpiritualRoot fromName(String raw) {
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
