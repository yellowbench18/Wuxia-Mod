package com.example.technique;

import com.example.cultivation.SpiritualRoot;
import java.util.Locale;

public enum TechniqueElement {
    METAL("Metal", 0xD8E2E8, 1.05f, 0.15f),
    WOOD("Wood", 0x43B581, 0.95f, 0.05f),
    WATER("Water", 0x3A9BDC, 0.98f, 0.08f),
    FIRE("Fire", 0xFF5A36, 1.15f, 0.35f),
    EARTH("Earth", 0xB6895B, 1.08f, 0.40f),
    LIGHTNING("Lightning", 0x8CE8FF, 1.22f, 0.25f),
    WIND("Wind", 0x9BE7C4, 1.02f, 0.10f),
    SWORD("Sword", 0xE6EEF8, 1.25f, 0.20f);

    public final String title;
    public final int colorHex;
    public final float baseDamageMultiplier;
    public final float baseDestructionWeight;

    TechniqueElement(String title, int colorHex, float baseDamageMultiplier, float baseDestructionWeight) {
        this.title = title;
        this.colorHex = colorHex;
        this.baseDamageMultiplier = baseDamageMultiplier;
        this.baseDestructionWeight = baseDestructionWeight;
    }

    public static TechniqueElement fromName(String raw) {
        if (raw == null || raw.isBlank()) return SWORD;
        String key = raw.trim().toUpperCase(Locale.ROOT);
        for (TechniqueElement el : values()) {
            if (el.name().equals(key) || el.title.equalsIgnoreCase(raw.trim())) {
                return el;
            }
        }
        return SWORD;
    }

    public float affinityMultiplier(SpiritualRoot root) {
        if (root == null) return 1.0f;
        return switch (root) {
            case HEAVENLY -> 1.35f;
            case FIRE -> (this == FIRE || this == LIGHTNING) ? 1.25f : 0.92f;
            case WATER -> (this == WATER || this == WOOD) ? 1.25f : 0.92f;
            case WOOD -> (this == WOOD || this == EARTH) ? 1.25f : 0.92f;
            case METAL -> (this == METAL || this == SWORD) ? 1.25f : 0.92f;
            case EARTH -> (this == EARTH || this == METAL) ? 1.25f : 0.92f;
            case NONE -> 0.85f;
            default -> 1.0f;
        };
    }
}
