package com.example.cultivation;

import com.example.technique.TechniqueState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.random.Random;

public class PlayerCultivationState {
    // Existing fields (kept compatible with current HUD, flight, and cooldown logic)
    public CultivationRealm realm = CultivationRealm.MORTAL;
    public float qi = 100f;
    public int progress = 0;
    public int palmCooldownTicks = 0;
    public int senseCooldownTicks = 0;
    public boolean airJumpUsed = false;
    public int ascensionQuestsCompleted = 0;

    // Slice 1: 9-stage minor progression & breakthrough gate
    public int minorStage = MinorStageHelper.MIN_STAGE;
    public boolean breakthroughReady = false;

    // Anti-AFK combat trial, settlement spawn & Qi deviation state
    public boolean joinedBefore = false;
    public boolean crippledMeridians = false;
    public int combatTrialKills = 0;

    // Slice 2: Innate constitution (locked after spawn unless changed via /wuxia or config)
    public boolean innateInitialized = false;
    public SpiritualRoot spiritualRoot = SpiritualRoot.NONE;
    public int rootPurity = 50;
    public InnateBody innateBody = InnateBody.NONE;

    // Slice 3: Elemental technique mastery & cooldowns
    public final TechniqueState techniqueState = new TechniqueState();

    // Transient server-side blessing cache (updated once per second)
    public transient boolean activeBiomeBlessing = false;

    public void addAscensionQuestProgress(int amount, int required) {
        if (amount <= 0) return;
        this.ascensionQuestsCompleted = Math.min(Math.max(1, required), this.ascensionQuestsCompleted + amount);
    }

    public void addCombatTrialKills(int amount) {
        if (amount <= 0) return;
        this.combatTrialKills = Math.max(0, this.combatTrialKills + amount);
    }

    public void setMinorStage(int stage) {
        this.minorStage = MinorStageHelper.clampStage(stage);
        if (this.minorStage < MinorStageHelper.MAX_STAGE) {
            this.breakthroughReady = false;
        }
    }

    public float getEffectiveQiRegenMultiplier() {
        float mult = innateBody.qiRegenMultiplier;
        if (activeBiomeBlessing && spiritualRoot != SpiritualRoot.NONE) {
            mult *= 1.35f * spiritualRoot.affinityMultiplier(rootPurity);
        }
        return mult;
    }

    public float getElementAffinityMultiplier(SpiritualRoot techniqueElement) {
        if (spiritualRoot == SpiritualRoot.NONE || techniqueElement == SpiritualRoot.NONE) {
            return innateBody.combatPowerMultiplier;
        }
        float elementBonus = (spiritualRoot == SpiritualRoot.HEAVENLY || spiritualRoot == techniqueElement)
                ? spiritualRoot.affinityMultiplier(rootPurity)
                : 1.0f;
        float blessingBonus = activeBiomeBlessing ? 1.20f : 1.0f;
        return elementBonus * blessingBonus * innateBody.combatPowerMultiplier;
    }

    public void rollInnateConstitutionIfNeeded(Random random) {
        if (innateInitialized) return;
        innateInitialized = true;

        int roll = random.nextInt(100);
        if (roll < 3) {
            spiritualRoot = SpiritualRoot.HEAVENLY;
            rootPurity = 80 + random.nextInt(21);
        } else {
            SpiritualRoot[] elements = {
                    SpiritualRoot.METAL, SpiritualRoot.WOOD, SpiritualRoot.WATER,
                    SpiritualRoot.FIRE, SpiritualRoot.EARTH
            };
            spiritualRoot = elements[random.nextInt(elements.length)];
            rootPurity = 25 + random.nextInt(71);
        }

        int bodyRoll = random.nextInt(100);
        if (bodyRoll < 4) {
            innateBody = InnateBody.YANG_BODY;
        } else if (bodyRoll < 8) {
            innateBody = InnateBody.SWORD_BONE;
        } else if (bodyRoll < 12) {
            innateBody = InnateBody.JADE_VESSEL;
        } else {
            innateBody = InnateBody.NONE;
        }
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Realm", realm.name());
        nbt.putFloat("Qi", qi);
        nbt.putInt("Progress", progress);
        nbt.putInt("PalmCooldown", palmCooldownTicks);
        nbt.putInt("SenseCooldown", senseCooldownTicks);
        nbt.putBoolean("AirJumpUsed", airJumpUsed);
        nbt.putInt("AscensionQuests", ascensionQuestsCompleted);

        nbt.putInt("MinorStage", minorStage);
        nbt.putBoolean("BreakthroughReady", breakthroughReady);

        nbt.putBoolean("JoinedBefore", joinedBefore);
        nbt.putBoolean("CrippledMeridians", crippledMeridians);
        nbt.putInt("CombatTrialKills", combatTrialKills);

        nbt.putBoolean("InnateInitialized", innateInitialized);
        nbt.putString("SpiritualRoot", spiritualRoot.name());
        nbt.putInt("RootPurity", rootPurity);
        nbt.putString("InnateBody", innateBody.name());

        nbt.put("Techniques", techniqueState.toNbt());
        return nbt;
    }

    public void fromNbt(NbtCompound nbt) {
        if (nbt == null) return;
        if (nbt.contains("Realm")) {
            try {
                this.realm = CultivationRealm.valueOf(nbt.getString("Realm"));
            } catch (IllegalArgumentException ignored) {
                this.realm = CultivationRealm.MORTAL;
            }
        }
        this.qi = nbt.getFloat("Qi");
        this.progress = nbt.getInt("Progress");
        this.palmCooldownTicks = nbt.getInt("PalmCooldown");
        this.senseCooldownTicks = nbt.getInt("SenseCooldown");
        this.airJumpUsed = nbt.getBoolean("AirJumpUsed");
        this.ascensionQuestsCompleted = nbt.getInt("AscensionQuests");

        this.minorStage = nbt.contains("MinorStage")
                ? MinorStageHelper.clampStage(nbt.getInt("MinorStage"))
                : MinorStageHelper.MIN_STAGE;
        this.breakthroughReady = nbt.getBoolean("BreakthroughReady");

        this.joinedBefore = nbt.getBoolean("JoinedBefore");
        this.crippledMeridians = nbt.getBoolean("CrippledMeridians");
        this.combatTrialKills = Math.max(0, nbt.getInt("CombatTrialKills"));

        this.innateInitialized = nbt.getBoolean("InnateInitialized");
        this.spiritualRoot = SpiritualRoot.fromName(nbt.getString("SpiritualRoot"));
        this.rootPurity = nbt.contains("RootPurity") ? Math.max(1, Math.min(100, nbt.getInt("RootPurity"))) : 50;
        this.innateBody = InnateBody.fromName(nbt.getString("InnateBody"));

        if (nbt.contains("Techniques")) {
            this.techniqueState.fromNbt(nbt.getCompound("Techniques"));
        }
    }
}
