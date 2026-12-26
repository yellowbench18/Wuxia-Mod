package com.example.cultivation;

public enum CultivationRealm {
    MORTAL("Mortal", 100f, 100, 0.0, 1.5, 0.0, 0xFFFFFF,
            "Qi Sensing ([Sneak] Meditate), Basic Qi Palm Strike [R]"),
    QI_CONDENSATION("Qi Condensation", 250f, 300, 4.0, 4.0, 0.03, 0x38BDF8,
            "Colored Hearts, +1.5 Atk, +30% Spd, Qinggong (Mid-Air Jump & Fall Guard)"),
    FOUNDATION_ESTABLISHMENT("Foundation Establishment", 600f, 800, 10.0, 8.0, 0.06, 0x34D399,
            "Colored Hearts, +4.0 Atk, +60% Spd, Qi Flight, Weak Divine Sense [X] (12m)"),
    CORE_FORMATION("Core Formation", 1400f, 2000, 20.0, 14.0, 0.09, 0xFBBF24,
            "Colored Hearts, +8.0 Atk, +90% Spd, Divine Sense [X] (24m Entity & Ore Scan)"),
    NASCENT_SOUL("Nascent Soul", 3000f, 5000, 32.0, 22.0, 0.12, 0xC084FC,
            "Colored Hearts, +14.0 Atk, +120% Spd, 36m Divine Sense [X] & Qi Flight"),
    SOUL_TRANSFORMATION("Soul Transformation", 6000f, 9000, 46.0, 32.0, 0.15, 0xF472B6,
            "Unlimited Qi Flight, Colored Hearts, 48m+ Divine Sense [X]"),
    ASCENSION("Ascension", 12000f, 15000, 60.0, 48.0, 0.18, 0xFDE047,
            "Immortal (Only Ascension Can Harm), Unlimited Flight, Side-Quest Realm");

    public final String title;
    public final float maxQi;
    public final int requiredProgress;
    public final double bonusHealth;
    public final double bonusAttack;
    public final double bonusSpeed;
    public final int heartTintRgb;
    public final String abilitySummary;

    CultivationRealm(String title, float maxQi, int requiredProgress,
                     double bonusHealth, double bonusAttack, double bonusSpeed,
                     int heartTintRgb, String abilitySummary) {
        this.title = title;
        this.maxQi = maxQi;
        this.requiredProgress = requiredProgress;
        this.bonusHealth = bonusHealth;
        this.bonusAttack = bonusAttack;
        this.bonusSpeed = bonusSpeed;
        this.heartTintRgb = heartTintRgb;
        this.abilitySummary = abilitySummary;
    }

    public CultivationRealm next() {
        int i = ordinal() + 1;
        return i < values().length ? values()[i] : this;
    }

    public float palmDamage() { return 6.0f + ordinal() * 4.5f; }
    public float palmCost() { return 25f + ordinal() * 15f; }
    public boolean canQinggong() { return ordinal() >= QI_CONDENSATION.ordinal(); }
    public boolean canFly() { return ordinal() >= FOUNDATION_ESTABLISHMENT.ordinal(); }
    public boolean hasUnlimitedFlight() { return ordinal() >= SOUL_TRANSFORMATION.ordinal(); }
    public boolean hasDivineSense() { return ordinal() >= FOUNDATION_ESTABLISHMENT.ordinal(); }
    public boolean isAscension() { return this == ASCENSION; }
}
