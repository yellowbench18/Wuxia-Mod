package com.example.cultivation;

public class PlayerCultivationState {
    public CultivationRealm realm = CultivationRealm.MORTAL;
    public float qi = 100f;
    public int progress = 0;
    public int palmCooldownTicks = 0;
    public int senseCooldownTicks = 0;
    public boolean airJumpUsed = false;
}
