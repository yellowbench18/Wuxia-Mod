package com.example.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
                WuxiaConfig loaded = GSON.fromJson(Files.readString(PATH), WuxiaConfig.class);
                if (loaded != null) {
                    loaded.clamp();
                    INSTANCE = loaded;
                    return INSTANCE;
                }
            } catch (IOException ignored) {}
        }
        WuxiaConfig fresh = new WuxiaConfig();
        fresh.save();
        INSTANCE = fresh;
        return fresh;
    }

    public void clamp() {
        palmCooldownTicks = Math.max(0, Math.min(1200, palmCooldownTicks));           // 0s - 60s
        senseCooldownTicks = Math.max(0, Math.min(2400, senseCooldownTicks));         // 0s - 120s
        senseDurationTicks = Math.max(20, Math.min(1200, senseDurationTicks));        // 1s - 60s
        baseQiRegenPerSecond = Math.max(0f, Math.min(200f, baseQiRegenPerSecond));
        flightQiCostPerTick = Math.max(0f, Math.min(100f, flightQiCostPerTick));
        ascensionQuestsRequired = Math.max(0, Math.min(50, ascensionQuestsRequired));

        settlementSearchRadiusChunks = Math.max(16, Math.min(512, settlementSearchRadiusChunks));
        if (settlementSpawnMode == null) {
            settlementSpawnMode = SettlementSpawnMode.VILLAGE;
        }
        if (futureTownsModId == null || futureTownsModId.isBlank()) {
            futureTownsModId = "yangs_towers_and_towns";
        }

        mobMinorBoostChance = Math.max(0.0, Math.min(1.0, mobMinorBoostChance));
        mobMajorBreakthroughChance = Math.max(0.0, Math.min(1.0, mobMajorBreakthroughChance));
        forcedBreakthroughBaseChance = Math.max(0.0, Math.min(1.0, forcedBreakthroughBaseChance));
    }

    public void save() {
        clamp();
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (IOException ignored) {}
    }
}
