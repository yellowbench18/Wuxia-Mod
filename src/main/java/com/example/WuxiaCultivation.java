package com.example;

import com.example.cultivation.CultivationManager;
import com.example.network.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.command.CommandManager;

public class WuxiaCultivation implements ModInitializer {
    public static final String MOD_ID = "wuxia";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(CultivationSyncPayload.ID, CultivationSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CultivationActionPayload.ID, CultivationActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DivineSenseResultPayload.ID, DivineSenseResultPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((h, s, srv) -> {
            CultivationManager.applyRealmAttributes(h.player, CultivationManager.get(h.player).realm);
            CultivationManager.sync(h.player);
            CultivationManager.sendRealmInfo(h.player, false);
        });

        ServerTickEvents.END_SERVER_TICK.register(srv ->
                srv.getPlayerManager().getPlayerList().forEach(CultivationManager::tickMeditation));

        ServerPlayNetworking.registerGlobalReceiver(CultivationActionPayload.ID, (payload, ctx) -> ctx.server().execute(() -> {
            if (payload.actionId() == CultivationActionPayload.ACTION_BREAKTHROUGH) {
                CultivationManager.attemptBreakthrough(ctx.player());
            } else if (payload.actionId() == CultivationActionPayload.ACTION_PALM_STRIKE) {
                CultivationManager.performQiPalmStrike(ctx.player());
            } else if (payload.actionId() == CultivationActionPayload.ACTION_SHOW_INFO) {
                CultivationManager.sendRealmInfo(ctx.player(), false);
            } else if (payload.actionId() == CultivationActionPayload.ACTION_DIVINE_SENSE) {
                CultivationManager.divineSense(ctx.player(), payload.filterMode(), payload.filterQuery());
            } else if (payload.actionId() == CultivationActionPayload.ACTION_QINGGONG_JUMP) {
                CultivationManager.attemptQinggongJump(ctx.player());
            }
        }));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("wuxia").executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrThrow();
                    CultivationManager.sendRealmInfo(player, false);
                    return 1;
                }))
        );
    }
}
