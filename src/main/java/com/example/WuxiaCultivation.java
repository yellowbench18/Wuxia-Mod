package com.example;

import com.example.command.WuxiaCommand;
import com.example.config.WuxiaConfig;
import com.example.cultivation.CultivationManager;
import com.example.cultivation.CultivationRealm;
import com.example.cultivation.PlayerCultivationState;
import com.example.cultivation.RootBiomeBlessings;
import com.example.network.*;
import com.example.technique.TechniqueElement;
import com.example.technique.TechniqueManager;
import com.example.technique.TechniqueState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class WuxiaCultivation implements ModInitializer {
    public static final String MOD_ID = "wuxia";

    @Override
    public void onInitialize() {
        WuxiaConfig.get();

        PayloadTypeRegistry.playS2C().register(CultivationSyncPayload.ID, CultivationSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CultivationActionPayload.ID, CultivationActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DivineSenseResultPayload.ID, DivineSenseResultPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(WuxiaConfigPayload.ID, WuxiaConfigPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((h, s, srv) -> {
            PlayerCultivationState state = CultivationManager.get(h.player);
            state.rollInnateConstitutionIfNeeded(h.player.getRandom());

            CultivationManager.applyRealmAttributes(h.player, state.realm);
            CultivationManager.sync(h.player);
            CultivationManager.sendRealmInfo(h.player, false);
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
                boolean allowDestruction = payload.filterMode() != 1; // optional: set filterMode=1 for non-destructive cast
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
