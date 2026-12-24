package com.example.cultivation;

public enum CultivationRealm {
    MORTAL("Mortal", 100f, 100, 0.0, 0.0, 0.0,
            "Basic Qi sensing (Sneak to meditate), Basic Qi Palm Strike [R]"),
    QI_CONDENSATION("Qi Condensation", 250f, 300, 4.0, 1.5, 0.03,
            "+2 Hearts, +1.5 Attack, +30% Speed, Empowered Palm Strike"),
    FOUNDATION_ESTABLISHMENT("Foundation Establishment", 600f, 800, 10.0, 4.0, 0.06,
            "+5 Hearts, +4.0 Attack, +60% Speed, Heavy Palm Strike"),
    CORE_FORMATION("Core Formation", 1400f, 2000, 20.0, 8.0, 0.09,
            "+10 Hearts, +8.0 Attack, +90% Speed, Core-Infused Palm Strike"),
    NASCENT_SOUL("Nascent Soul", 3000f, 5000, 36.0, 14.0, 0.12,
            "+18 Hearts, +14.0 Attack, +120% Speed, Peak Nascent Palm Strike");

    public final String title;
    public final float maxQi;
    public final int requiredProgress;
    public final double bonusHealth;
    public final double bonusAttack;
    public final double bonusSpeed;
    public final String abilitySummary;

    CultivationRealm(String title, float maxQi, int requiredProgress,
                     double bonusHealth, double bonusAttack, double bonusSpeed, String abilitySummary) {
        this.title = title;
        this.maxQi = maxQi;
        this.requiredProgress = requiredProgress;
        this.bonusHealth = bonusHealth;
        this.bonusAttack = bonusAttack;
        this.bonusSpeed = bonusSpeed;
        this.abilitySummary = abilitySummary;
    }

    public CultivationRealm next() {
        int i = ordinal() + 1;
        return i < values().length ? values()[i] : this;
    }

    public float palmDamage() { return 6.0f + ordinal() * 4.5f; }
    public float palmCost() { return 25f + ordinal() * 15f; }
}
