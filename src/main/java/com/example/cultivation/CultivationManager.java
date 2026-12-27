package com.example.cultivation;

import com.example.config.WuxiaConfig;
import com.example.network.CultivationSyncPayload;
import com.example.technique.TechniqueManager;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class CultivationManager {
    private record SyncSnapshot(
            int realmOrdinal,
            float qi,
            int progress,
            int minorStage,
            boolean breakthroughReady,
            boolean crippledMeridians,
            int combatTrialKills,
            int ascensionQuestsCompleted,
            boolean activeBiomeBlessing,
            boolean requireMonsterCoresForProgress,
            int ascensionQuestsRequired,
            boolean bypassAscensionQuests,
            double forcedBreakthroughBaseChance
    ) {}

    private static final int COOLDOWN_DIRTY_INTERVAL_TICKS = 100;

    private static final Map<MinecraftServer, CultivationSavedData> DATA_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<UUID, SyncSnapshot> LAST_SYNCED = new ConcurrentHashMap<>();

    private CultivationManager() {}

    private static CultivationSavedData data(ServerPlayerEntity p) {
        MinecraftServer server = Objects.requireNonNull(p.getServer(), "ServerPlayerEntity must have a server");
        return DATA_CACHE.computeIfAbsent(server, CultivationSavedData::getServerState);
    }

    public static void clearServerCache(MinecraftServer server) {
        if (server != null) {
            DATA_CACHE.remove(server);
        }
    }

    public static void clearPlayerSyncCache(UUID playerId) {
        if (playerId != null) {
            LAST_SYNCED.remove(playerId);
        }
    }

    public static PlayerCultivationState get(ServerPlayerEntity p) {
        return data(p).players.computeIfAbsent(p.getUuid(), k -> new PlayerCultivationState());
    }

    public static void markDirty(ServerPlayerEntity p) {
        data(p).markDirty();
    }

    public static void sync(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        WuxiaConfig cfg = WuxiaConfig.get();
        int realmOrdinal = s.realm.ordinal();
        String rootName = s.spiritualRoot != null ? s.spiritualRoot.toString() : "Unknown";
        String bodyName = s.innateBody != null ? s.innateBody.toString() : "None";

        LAST_SYNCED.put(p.getUuid(), new SyncSnapshot(
                realmOrdinal,
                s.qi,
                s.progress,
                s.minorStage,
                s.breakthroughReady,
                s.crippledMeridians,
                s.combatTrialKills,
                s.ascensionQuestsCompleted,
                s.activeBiomeBlessing,
                cfg.requireMonsterCoresForProgress,
                cfg.ascensionQuestsRequired,
                cfg.bypassAscensionQuests,
                cfg.forcedBreakthroughBaseChance
        ));

        ServerPlayNetworking.send(p, new CultivationSyncPayload(
                realmOrdinal,
                s.qi,
                s.realm.maxQi,
                s.progress,
                s.realm.requiredProgress,
                s.minorStage,
                s.breakthroughReady,
                s.crippledMeridians,
                s.combatTrialKills,
                s.ascensionQuestsCompleted,
                rootName,
                s.rootPurity,
                bodyName,
                s.activeBiomeBlessing,
                cfg.requireMonsterCoresForProgress,
                cfg.ascensionQuestsRequired,
                cfg.bypassAscensionQuests,
                cfg.forcedBreakthroughBaseChance
        ));
    }

    private static boolean hasSyncDelta(UUID playerId, PlayerCultivationState s, WuxiaConfig cfg) {
        SyncSnapshot prev = LAST_SYNCED.get(playerId);
        if (prev == null) {
            return true;
        }
        int realmOrdinal = s.realm.ordinal();
        return prev.realmOrdinal() != realmOrdinal
                || prev.progress() != s.progress
                || Math.abs(prev.qi() - s.qi) >= 0.05f
                || prev.minorStage() != s.minorStage
                || prev.breakthroughReady() != s.breakthroughReady
                || prev.crippledMeridians() != s.crippledMeridians
                || prev.combatTrialKills() != s.combatTrialKills
                || prev.ascensionQuestsCompleted() != s.ascensionQuestsCompleted
                || prev.activeBiomeBlessing() != s.activeBiomeBlessing
                || prev.requireMonsterCoresForProgress() != cfg.requireMonsterCoresForProgress
                || prev.ascensionQuestsRequired() != cfg.ascensionQuestsRequired
                || prev.bypassAscensionQuests() != cfg.bypassAscensionQuests
                || Double.compare(prev.forcedBreakthroughBaseChance(), cfg.forcedBreakthroughBaseChance) != 0;
    }

    public static void sendRealmInfo(ServerPlayerEntity p, boolean headerBreakthrough) {
        PlayerCultivationState s = get(p);
        CultivationRealm r = s.realm;
        String stageLabel = r.title + " (Stage " + s.minorStage + "/" + MinorStageHelper.MAX_STAGE + ")";

        if (headerBreakthrough) {
            p.sendMessage(Text.literal("=== Breakthrough! Entered " + stageLabel + " ===")
                    .formatted(Formatting.GOLD, Formatting.BOLD), false);
        } else {
            p.sendMessage(Text.literal("=== Cultivation Status: " + stageLabel + " ===")
                    .formatted(Formatting.AQUA, Formatting.BOLD), false);
        }

        String blessingTag = s.activeBiomeBlessing ? " [Biome Blessing Active]" : "";
        p.sendMessage(Text.literal("• Constitution: ").formatted(Formatting.GRAY)
                .append(Text.literal(s.spiritualRoot + " Root (" + s.rootPurity + "%)" + blessingTag + " | Body: " + s.innateBody)
                        .formatted(Formatting.LIGHT_PURPLE)), false);

        p.sendMessage(Text.literal("• Perks: ").formatted(Formatting.GRAY)
                .append(Text.literal(r.abilitySummary).formatted(Formatting.WHITE)), false);

        float effectivePalmDmg = r.palmDamage() * s.innateBody.combatPowerMultiplier;
        p.sendMessage(Text.literal("• Qi Palm Strike [R]: ").formatted(Formatting.GRAY)
                .append(Text.literal(String.format("%.1f Dmg | %.0f Qi Cost", effectivePalmDmg, r.palmCost()))
                        .formatted(Formatting.YELLOW)), false);

        p.sendMessage(Text.literal("• Controls: ").formatted(Formatting.GRAY)
                .append(Text.literal("[Sneak] Meditate | [V] Breakthrough | [G] or /wuxia View Abilities | [C] Sense & Manual")
                        .formatted(Formatting.GREEN)), false);
    }

    public static void tickMeditation(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        WuxiaConfig cfg = WuxiaConfig.get();

        int prevPalmCooldown = s.palmCooldownTicks;
        int prevSenseCooldown = s.senseCooldownTicks;
        if (s.palmCooldownTicks > 0) s.palmCooldownTicks--;
        if (s.senseCooldownTicks > 0) s.senseCooldownTicks--;

        boolean cooldownChanged = s.palmCooldownTicks != prevPalmCooldown
                || s.senseCooldownTicks != prevSenseCooldown;
        boolean cooldownFinished = (prevPalmCooldown > 0 && s.palmCooldownTicks == 0)
                || (prevSenseCooldown > 0 && s.senseCooldownTicks == 0);

        TechniqueManager.tick(p);
        CultivationAttributeService.tickEffectResistance(p, s.realm);

        if (p.isOnGround() || p.getAbilities().flying) {
            s.airJumpUsed = false;
        }

        float prevQi = s.qi;
        int prevProg = s.progress;
        boolean stateChanged = cooldownFinished;

        float regenMult = s.getEffectiveQiRegenMultiplier();

        // Automatic Qi regeneration scaled by realm, minor stage, root, body, and biome blessing
        if (p.isAlive() && s.qi < s.realm.maxQi) {
            float stageScale = 1.0f + (s.realm.ordinal() * 0.35f) + ((s.minorStage - 1) * 0.04f);
            float passiveRegen = (cfg.baseQiRegenPerSecond / 20f) * stageScale * regenMult;
            s.qi = Math.min(s.realm.maxQi, s.qi + passiveRegen);
        }

        // Creative-style flight: Qi-drained below Soul Transformation; unlimited at Soul Transformation+
        if (!p.isCreative() && !p.isSpectator()) {
            boolean unlimitedFlight = s.realm.hasUnlimitedFlight();
            boolean canFlyNow = unlimitedFlight || (s.realm.canFly() && s.qi > 0.5f);

            if (p.getAbilities().allowFlying != canFlyNow) {
                p.getAbilities().allowFlying = canFlyNow;
                if (!canFlyNow) {
                    p.getAbilities().flying = false;
                }
                p.sendAbilitiesUpdate();
            }

            if (!unlimitedFlight && p.getAbilities().flying) {
                s.qi = Math.max(0f, s.qi - cfg.flightQiCostPerTick);
                if (s.qi <= 0f) {
                    p.getAbilities().allowFlying = false;
                    p.getAbilities().flying = false;
                    p.sendAbilitiesUpdate();
                    p.sendMessage(Text.literal("Qi exhausted! Flight ended.").formatted(Formatting.RED), true);
                    stateChanged = true;
                }
            }
        }

        if (p.isSneaking() && p.isAlive()) {
            float meditateQiGain = (1.25f + s.realm.ordinal() * 0.6f) * regenMult;
            s.qi = Math.min(s.realm.maxQi, s.qi + meditateQiGain);

            if (s.crippledMeridians) {
                if (p.age % 40 == 0) {
                    p.sendMessage(Text.literal("Your meridians are crippled! Consume a Restoration Pill to cultivate again.")
                            .formatted(Formatting.RED), true);
                }
            } else {
                int progressCap = cfg.requireMonsterCoresForProgress
                        ? (s.realm.requiredProgress / 2)
                        : s.realm.requiredProgress;

                int progressGain = Math.max(2, Math.round(2 * regenMult));
                if (s.progress < progressCap) {
                    s.progress = Math.min(progressCap, s.progress + progressGain);
                } else if (cfg.requireMonsterCoresForProgress && s.progress < s.realm.requiredProgress && p.age % 60 == 0) {
                    p.sendMessage(Text.literal("Ambient Qi bottleneck reached (" + s.progress + "/" + s.realm.requiredProgress + "). Absorb Monster Cores!")
                            .formatted(Formatting.YELLOW), true);
                }
            }

            boolean justReachedPeak = (prevProg < s.realm.requiredProgress && s.progress >= s.realm.requiredProgress);
            if (justReachedPeak) {
                stateChanged = true;
                if (s.minorStage < MinorStageHelper.MAX_STAGE) {
                    p.sendMessage(Text.literal(
                            "Stage " + s.minorStage + " peak reached! Fill Qi and press [V] to advance to Stage " + (s.minorStage + 1) + ".")
                            .formatted(Formatting.AQUA), true);
                } else if (s.realm.next() != s.realm) {
                    s.breakthroughReady = true;
                    p.sendMessage(Text.literal(
                            "Stage 9 peak reached! Fill Qi and press [V] for Orthodox Breakthrough (with catalyst) or Reckless Gamble.")
                            .formatted(Formatting.GOLD), true);
                }
            }
        }

        boolean mutated = (s.qi != prevQi || s.progress != prevProg);
        boolean periodicCooldownDirty = cooldownChanged && (p.age % COOLDOWN_DIRTY_INTERVAL_TICKS == 0);
        if (stateChanged || periodicCooldownDirty || (mutated && p.age % 5 == 0)) {
            markDirty(p);
        }
        if (stateChanged || (p.age % 5 == 0 && hasSyncDelta(p.getUuid(), s, cfg))) {
            sync(p);
        }
    }

    public static void attemptQinggongJump(ServerPlayerEntity player) {
        CombatAbilityService.attemptQinggongJump(player);
    }

    public static void attemptBreakthrough(ServerPlayerEntity p) {
        BreakthroughService.attempt(p);
    }

    public static void performQiPalmStrike(ServerPlayerEntity p) {
        CombatAbilityService.performQiPalmStrike(p);
    }

    public static void divineSense(ServerPlayerEntity player, int filterMode, String rawQuery) {
        DivineSenseService.scan(player, filterMode, rawQuery);
    }

    public static void applyRealmAttributes(ServerPlayerEntity p, CultivationRealm r) {
        CultivationAttributeService.apply(p, r);
    }
}
