package com.example.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

public class WuxiaConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("wuxia.json");
    private static WuxiaConfig INSTANCE;

    public enum SettlementSpawnMode {
        VILLAGE,
        TOWNS_AND_TOWERS_IF_PRESENT,
        VANILLA_SPAWN
    }

    public int palmCooldownTicks = 20;          // Default: 1.0s
    public int senseCooldownTicks = 200;        // Default: 10.0s
    public int senseDurationTicks = 120;        // Default: 6.0s
    public float baseQiRegenPerSecond = 2.0f;   // Scaled by realm in CultivationManager
    public float flightQiCostPerTick = 0.5f;    // Used below Soul Transformation
    public int ascensionQuestsRequired = 3;     // Side quests needed for Ascension
    public boolean bypassAscensionQuests = false;

    // New-world settlement routing (future-proofed for a towns/towers mod)
    public boolean teleportNewPlayersToSettlement = true;
    public SettlementSpawnMode settlementSpawnMode = SettlementSpawnMode.VILLAGE;
    public String futureTownsModId = "yangs_towers_and_towns";
    public int settlementSearchRadiusChunks = 128;

    // Mob cultivation realms & rare breakthroughs
    public boolean enableMobRealms = true;
    public double mobMinorBoostChance = 0.12;        // Stages 6-9 above default Stage 5
    public double mobMajorBreakthroughChance = 0.02; // Rare cross-realm spawn
    public boolean capEnderDragonAtNascentSoul = true;

    // Progression anti-AFK & forced breakthrough gamble
    public boolean requireMonsterCoresForProgress = true;
    public double forcedBreakthroughBaseChance = 0.25;

    public static WuxiaConfig get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    public static WuxiaConfig load() {
        if (Files.exists(PATH)) {
            try {
                String raw = Files.readString(PATH);
                WuxiaConfig loaded = GSON.fromJson(raw, WuxiaConfig.class);
                if (loaded != null) {
                    loaded.clamp();
                    INSTANCE = loaded;
                    return INSTANCE;
                }
            } catch (IOException | JsonParseException ex) {
                backupCorruptConfig();
            }
        }
        WuxiaConfig fresh = new WuxiaConfig();
        fresh.save();
        INSTANCE = fresh;
        return fresh;
    }

    private static void backupCorruptConfig() {
        try {
            Path backup = PATH.resolveSibling("wuxia.json.corrupt");
            Files.move(PATH, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {}
    }

    public void clamp() {
        WuxiaConfig defaults = new WuxiaConfig();

        palmCooldownTicks = clampInt(palmCooldownTicks, 0, 1200, defaults.palmCooldownTicks);
        senseCooldownTicks = clampInt(senseCooldownTicks, 0, 2400, defaults.senseCooldownTicks);
        senseDurationTicks = clampInt(senseDurationTicks, 20, 1200, defaults.senseDurationTicks);
        baseQiRegenPerSecond = clampFloat(baseQiRegenPerSecond, 0f, 200f, defaults.baseQiRegenPerSecond);
        flightQiCostPerTick = clampFloat(flightQiCostPerTick, 0f, 100f, defaults.flightQiCostPerTick);
        ascensionQuestsRequired = clampInt(ascensionQuestsRequired, 0, 50, defaults.ascensionQuestsRequired);

        settlementSearchRadiusChunks = clampInt(
                settlementSearchRadiusChunks, 16, 512, defaults.settlementSearchRadiusChunks);
        if (settlementSpawnMode == null) {
            settlementSpawnMode = defaults.settlementSpawnMode;
        }
        if (futureTownsModId == null || futureTownsModId.isBlank()) {
            futureTownsModId = defaults.futureTownsModId;
        }

        mobMinorBoostChance = clampDouble(mobMinorBoostChance, 0.0, 1.0, defaults.mobMinorBoostChance);
        mobMajorBreakthroughChance = clampDouble(
                mobMajorBreakthroughChance, 0.0, 1.0, defaults.mobMajorBreakthroughChance);
        forcedBreakthroughBaseChance = clampDouble(
                forcedBreakthroughBaseChance, 0.0, 1.0, defaults.forcedBreakthroughBaseChance);
    }

    private static int clampInt(int value, int min, int max, int fallback) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clampFloat(float value, float min, float max, float fallback) {
        if (!Float.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    public void save() {
        clamp();
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (IOException ignored) {}
    }
}
