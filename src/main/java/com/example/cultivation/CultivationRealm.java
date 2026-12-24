package com.example.cultivation;
public enum CultivationRealm {
    MORTAL("Mortal", 100f, 100, 0.0, 0.0, 0.0),
    QI_CONDENSATION("Qi Condensation", 250f, 300, 4.0, 1.5, 0.03),
    FOUNDATION_ESTABLISHMENT("Foundation Establishment", 600f, 800, 10.0, 4.0, 0.06),
    CORE_FORMATION("Core Formation", 1400f, 2000, 20.0, 8.0, 0.09),
    NASCENT_SOUL("Nascent Soul", 3000f, 5000, 36.0, 14.0, 0.12);
    public final String title; public final float maxQi; public final int requiredProgress;
    public final double bonusHealth, bonusAttack, bonusSpeed;
    CultivationRealm(String title, float maxQi, int requiredProgress, double h, double a, double s) {
        this.title = title; this.maxQi = maxQi; this.requiredProgress = requiredProgress;
        this.bonusHealth = h; this.bonusAttack = a; this.bonusSpeed = s;
    }
    public CultivationRealm next() { int i = ordinal() + 1; return i < values().length ? values()[i] : this; }
}
