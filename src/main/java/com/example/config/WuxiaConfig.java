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

    public int palmCooldownTicks = 20;          // Default: 1.0s
    public int senseCooldownTicks = 200;        // Default: 10.0s
    public int senseDurationTicks = 120;        // Default: 6.0s
    public float baseQiRegenPerSecond = 2.0f;   // Scaled by realm in CultivationManager
    public float flightQiCostPerTick = 0.5f;    // Used below Soul Transformation
    public int ascensionQuestsRequired = 3;     // Side quests needed for Ascension
    public boolean bypassAscensionQuests = false;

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
    }

    public void save() {
        clamp();
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (IOException ignored) {}
    }
}
