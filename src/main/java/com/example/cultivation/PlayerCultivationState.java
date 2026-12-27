package com.example.cultivation;

import com.example.technique.TechniqueState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.random.Random;

public class PlayerCultivationState {
    private static final int MAX_COOLDOWN_TICKS = 72_000; // 1 hour cap against corrupted saves
    private static final int MAX_PROGRESS = 1_000_000;
    private static final int MAX_ASCENSION_QUESTS = 10_000;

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
        nbt.putFloat("Qi", Float.isFinite(qi) ? Math.max(0f, Math.min(realm.maxQi, qi)) : 0f);
        nbt.putInt("Progress", clampInt(progress, 0, MAX_PROGRESS));
        nbt.putInt("PalmCooldown", clampInt(palmCooldownTicks, 0, MAX_COOLDOWN_TICKS));
        nbt.putInt("SenseCooldown", clampInt(senseCooldownTicks, 0, MAX_COOLDOWN_TICKS));
        nbt.putBoolean("AirJumpUsed", airJumpUsed);
        nbt.putInt("AscensionQuests", clampInt(ascensionQuestsCompleted, 0, MAX_ASCENSION_QUESTS));

        nbt.putInt("MinorStage", MinorStageHelper.clampStage(minorStage));
        nbt.putBoolean("BreakthroughReady", breakthroughReady);

        nbt.putBoolean("JoinedBefore", joinedBefore);
        nbt.putBoolean("CrippledMeridians", crippledMeridians);
        nbt.putInt("CombatTrialKills", Math.max(0, combatTrialKills));

        nbt.putBoolean("InnateInitialized", innateInitialized);
        nbt.putString("SpiritualRoot", spiritualRoot.name());
        nbt.putInt("RootPurity", clampInt(rootPurity, 1, 100));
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
        if (this.realm == null) {
            this.realm = CultivationRealm.MORTAL;
        }

        float loadedQi = nbt.contains("Qi") ? nbt.getFloat("Qi") : this.realm.maxQi;
        this.qi = Float.isFinite(loadedQi)
                ? clampFloat(loadedQi, 0f, Math.max(0f, this.realm.maxQi))
                : 0f;

        int maxProg = Math.max(this.realm.requiredProgress, MAX_PROGRESS);
        this.progress = nbt.contains("Progress")
                ? clampInt(nbt.getInt("Progress"), 0, maxProg)
                : 0;

        this.palmCooldownTicks = nbt.contains("PalmCooldown")
                ? clampInt(nbt.getInt("PalmCooldown"), 0, MAX_COOLDOWN_TICKS)
                : 0;
        this.senseCooldownTicks = nbt.contains("SenseCooldown")
                ? clampInt(nbt.getInt("SenseCooldown"), 0, MAX_COOLDOWN_TICKS)
                : 0;
        this.airJumpUsed = nbt.getBoolean("AirJumpUsed");
        this.ascensionQuestsCompleted = nbt.contains("AscensionQuests")
                ? clampInt(nbt.getInt("AscensionQuests"), 0, MAX_ASCENSION_QUESTS)
                : 0;

        this.minorStage = nbt.contains("MinorStage")
                ? MinorStageHelper.clampStage(nbt.getInt("MinorStage"))
                : MinorStageHelper.MIN_STAGE;
        this.breakthroughReady = nbt.getBoolean("BreakthroughReady");

        this.joinedBefore = nbt.getBoolean("JoinedBefore");
        this.crippledMeridians = nbt.getBoolean("CrippledMeridians");
        this.combatTrialKills = nbt.contains("CombatTrialKills")
                ? Math.max(0, nbt.getInt("CombatTrialKills"))
                : 0;

        this.innateInitialized = nbt.getBoolean("InnateInitialized");
        this.spiritualRoot = SpiritualRoot.fromName(nbt.getString("SpiritualRoot"));
        this.rootPurity = nbt.contains("RootPurity")
                ? clampInt(nbt.getInt("RootPurity"), 1, 100)
                : 50;
        this.innateBody = InnateBody.fromName(nbt.getString("InnateBody"));

        if (nbt.contains("Techniques")) {
            this.techniqueState.fromNbt(nbt.getCompound("Techniques"));
        }
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clampFloat(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
