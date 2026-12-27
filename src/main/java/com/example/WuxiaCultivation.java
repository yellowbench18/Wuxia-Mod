package com.example;

import com.example.advancement.WuxiaAdvancements;
import com.example.command.WuxiaCommand;
import com.example.config.WuxiaConfig;
import com.example.cultivation.CultivationManager;
import com.example.cultivation.CultivationRealm;
import com.example.cultivation.MobRealmManager;
import com.example.cultivation.PlayerCultivationState;
import com.example.cultivation.RootBiomeBlessings;
import com.example.cultivation.SettlementSpawnHelper;
import com.example.item.WuxiaItems;
import com.example.network.*;
import com.example.sense.DivineSenseNetwork;
import com.example.technique.TechniqueElement;
import com.example.technique.TechniqueManager;
import com.example.technique.TechniqueState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class WuxiaCultivation implements ModInitializer {
    public static final String MOD_ID = "wuxia";

    @Override
    public void onInitialize() {
        WuxiaConfig.get();
        WuxiaItems.registerAll();

        PayloadTypeRegistry.playS2C().register(CultivationSyncPayload.ID, CultivationSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CultivationActionPayload.ID, CultivationActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DivineSenseResultPayload.ID, DivineSenseResultPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(WuxiaConfigPayload.ID, WuxiaConfigPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((h, s, srv) -> {
            PlayerCultivationState state = CultivationManager.get(h.player);
            state.rollInnateConstitutionIfNeeded(h.player.getRandom());
            SettlementSpawnHelper.handleInitialSpawn(h.player, state);

            WuxiaAdvancements.grant(h.player, "root", "join");
            WuxiaAdvancements.grantRealm(h.player, state.realm);

            CultivationManager.applyRealmAttributes(h.player, state.realm);
            CultivationManager.sync(h.player);
            CultivationManager.sendRealmInfo(h.player, false);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            CultivationManager.clearPlayerSyncCache(handler.player.getUuid());
            DivineSenseNetwork.clear(handler.player.getUuid());
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(
                CultivationManager::clearServerCache);

        // Assign cultivation realm, stage, HP scaling, and nameplate tag to spawned mobs
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof LivingEntity living) {
                MobRealmManager.ensureAssigned(living);
            }
        });

        // Drop Monster Cores & record combat trial kills when a cultivator slays a mob or animal
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity.getWorld().isClient) return;
            if (!(entity instanceof MobEntity)) return;
            if (!(damageSource.getAttacker() instanceof ServerPlayerEntity killer)) return;

            PlayerCultivationState state = CultivationManager.get(killer);
            if (entity instanceof HostileEntity || entity instanceof EnderDragonEntity) {
                state.addCombatTrialKills(1);
                CultivationManager.markDirty(killer);
            }

            CultivationRealm mobRealm = MobRealmManager.getRealm(entity);
            int mobStage = MobRealmManager.getStage(entity);

            boolean isBoss = entity instanceof EnderDragonEntity
                    || entity instanceof WitherEntity
                    || entity instanceof WardenEntity
                    || entity instanceof ElderGuardianEntity;
            boolean isCoreFormationOrAbove = mobRealm.ordinal() >= CultivationRealm.CORE_FORMATION.ordinal();
            boolean isCrossRealm = mobRealm.ordinal() > state.realm.ordinal();

            double dropChance;
            if (isBoss || isCoreFormationOrAbove) {
                dropChance = 1.0; // Guaranteed
            } else if (isCrossRealm) {
                int realmGap = Math.max(1, mobRealm.ordinal() - state.realm.ordinal());
                dropChance = Math.min(0.95, 0.80 + (realmGap - 1) * 0.075 + (mobStage - 1) * 0.02);
            } else {
                dropChance = Math.min(0.75, 0.50 + (mobStage - 1) * 0.03);
            }

            if (killer.getRandom().nextDouble() < dropChance) {
                Item coreItem = (entity instanceof HostileEntity || isBoss)
                        ? WuxiaItems.coreForRealm(mobRealm)
                        : WuxiaItems.MORTAL_BEAST_CORE;
                int count = isBoss ? 3 : (isCrossRealm && killer.getRandom().nextDouble() < 0.25 ? 2 : 1);
                entity.getWorld().spawnEntity(new ItemEntity(
                        entity.getWorld(), entity.getX(), entity.getY() + 0.5, entity.getZ(), new ItemStack(coreItem, count)));
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(srv -> {
            boolean runSecondTick = (srv.getTicks() % 20) == 0;
            for (ServerPlayerEntity player : srv.getPlayerManager().getPlayerList()) {
                if (runSecondTick) {
                    RootBiomeBlessings.tickSecond(player, CultivationManager.get(player));
                }
                CultivationManager.tickMeditation(player);
            }
        });

        // Ascension immortality: only another Ascension-realm player can damage an Ascension player
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity victim)) {
                return true;
            }
            PlayerCultivationState victimState = CultivationManager.get(victim);
            if (!victimState.realm.isAscension()) {
                return true;
            }

            Entity attacker = source.getAttacker();
            if (attacker instanceof ServerPlayerEntity attackerPlayer) {
                PlayerCultivationState attackerState = CultivationManager.get(attackerPlayer);
                if (attackerState.realm.isAscension()) {
                    return true;
                }
            }

            victim.sendMessage(Text.literal("Heavenly Dao protects you; only Ascension cultivators can wound you.")
                    .formatted(Formatting.GOLD), true);
            return false;
        });

        ServerPlayNetworking.registerGlobalReceiver(CultivationActionPayload.ID, (payload, ctx) -> ctx.server().execute(() -> {
            ServerPlayerEntity player = ctx.player();
            if (payload.actionId() == CultivationActionPayload.ACTION_BREAKTHROUGH) {
                CultivationManager.attemptBreakthrough(player);
            } else if (payload.actionId() == CultivationActionPayload.ACTION_PALM_STRIKE) {
                CultivationManager.performQiPalmStrike(player);
            } else if (payload.actionId() == CultivationActionPayload.ACTION_SHOW_INFO) {
                CultivationManager.sendRealmInfo(player, false);
            } else if (payload.actionId() == CultivationActionPayload.ACTION_DIVINE_SENSE) {
                CultivationManager.divineSense(player, payload.filterMode(), payload.filterQuery());
            } else if (payload.actionId() == CultivationActionPayload.ACTION_QINGGONG_JUMP) {
                CultivationManager.attemptQinggongJump(player);
            } else if (payload.actionId() == CultivationActionPayload.ACTION_CYCLE_ELEMENT) {
                TechniqueState tech = TechniqueManager.get(player);
                TechniqueElement[] values = TechniqueElement.values();
                tech.selectedElement = values[(tech.selectedElement.ordinal() + 1) % values.length];
                CultivationManager.markDirty(player);
                CultivationManager.sync(player);
                player.sendMessage(Text.literal("Selected element: " + tech.selectedElement.title)
                        .formatted(Formatting.AQUA), true);
            } else if (payload.actionId() == CultivationActionPayload.ACTION_CAST_TECHNIQUE) {
                TechniqueState tech = TechniqueManager.get(player);
                boolean allowDestruction = payload.filterMode() != 1;
                TechniqueManager.castElementalSpell(player, tech.selectedElement, allowDestruction);
            }
        }));

        ServerPlayNetworking.registerGlobalReceiver(WuxiaConfigPayload.ID, (payload, ctx) -> ctx.server().execute(() -> {
            ServerPlayerEntity player = ctx.player();
            if (!player.hasPermissionLevel(2)) {
                player.sendMessage(
                        Text.literal("Operator permission required to edit server config or grant Ascension.")
                                .formatted(Formatting.RED), true);
                return;
            }

            WuxiaConfig cfg = WuxiaConfig.get();
            cfg.palmCooldownTicks = payload.palmCooldownTicks();
            cfg.senseCooldownTicks = payload.senseCooldownTicks();
            cfg.senseDurationTicks = payload.senseDurationTicks();
            cfg.baseQiRegenPerSecond = payload.baseQiRegenPerSecond();
            cfg.flightQiCostPerTick = payload.flightQiCostPerTick();
            cfg.ascensionQuestsRequired = payload.ascensionQuestsRequired();
            cfg.bypassAscensionQuests = payload.bypassAscensionQuests();
            cfg.save();

            if (payload.grantAscensionNow()) {
                PlayerCultivationState state = CultivationManager.get(player);
                state.realm = CultivationRealm.ASCENSION;
                state.setMinorStage(9);
                state.progress = 0;
                state.qi = state.realm.maxQi;
                state.ascensionQuestsCompleted = Math.max(state.ascensionQuestsCompleted, cfg.ascensionQuestsRequired);

                WuxiaAdvancements.grantRealm(player, state.realm);
                CultivationManager.applyRealmAttributes(player, state.realm);
                CultivationManager.sync(player);
                player.sendMessage(Text.literal("Ascension realm granted.").formatted(Formatting.GOLD), true);
            } else {
                player.sendMessage(Text.literal("Wuxia config updated.").formatted(Formatting.GREEN), true);
            }
        }));

        CommandRegistrationCallback.EVENT.register(WuxiaCommand::register);
    }
}
