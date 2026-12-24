package com.example.cultivation;

public class PlayerCultivationState {
    public CultivationRealm realm = CultivationRealm.MORTAL;
    public float qi = 100f;
    public int progress = 0;
    public int palmCooldownTicks = 0;
    public int senseCooldownTicks = 0;
    public boolean airJumpUsed = false;
    public int ascensionQuestsCompleted = 0;

    public void addAscensionQuestProgress(int amount, int required) {
        if (amount <= 0) return;
        this.ascensionQuestsCompleted = Math.min(Math.max(1, required), this.ascensionQuestsCompleted + amount);
    }
}
