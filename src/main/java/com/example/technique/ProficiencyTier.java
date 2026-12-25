package com.example.technique;

public enum ProficiencyTier {
    INITIATE("Initiate", 0, 1.00f, 1.00f, 1.00f),
    ADEPT("Adept", 100, 1.20f, 1.15f, 0.90f),
    MASTER("Master", 300, 1.50f, 1.35f, 0.78f),
    GRANDMASTER("Grandmaster", 700, 1.90f, 1.60f, 0.65f);

    public final String title;
    public final int requiredXp;
    public final float damageMultiplier;
    public final float radiusMultiplier;
    public final float cooldownMultiplier;

    ProficiencyTier(String title, int requiredXp, float damageMultiplier, float radiusMultiplier, float cooldownMultiplier) {
        this.title = title;
        this.requiredXp = requiredXp;
        this.damageMultiplier = damageMultiplier;
        this.radiusMultiplier = radiusMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
    }

    public static ProficiencyTier fromXp(int xp) {
        if (xp >= GRANDMASTER.requiredXp) return GRANDMASTER;
        if (xp >= MASTER.requiredXp) return MASTER;
        if (xp >= ADEPT.requiredXp) return ADEPT;
        return INITIATE;
    }

    public ProficiencyTier next() {
        int ord = ordinal();
        return ord + 1 < values().length ? values()[ord + 1] : this;
    }
}
