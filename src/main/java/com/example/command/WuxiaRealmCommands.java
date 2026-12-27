package com.example.command;

import com.example.advancement.WuxiaAdvancements;
import com.example.cultivation.CultivationManager;
import com.example.cultivation.CultivationRealm;
import com.example.cultivation.MinorStageHelper;
import com.example.cultivation.PlayerCultivationState;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class WuxiaRealmCommands {
    private static final SuggestionProvider<ServerCommandSource> REALM_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(
                    Arrays.stream(CultivationRealm.values()).map(r -> r.name().toLowerCase(Locale.ROOT)),
                    builder);

    private WuxiaRealmCommands() {
    }

    public static void attach(LiteralArgumentBuilder<ServerCommandSource> root) {
        root.then(CommandManager.literal("realm")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("target", EntityArgumentType.player())
                                .then(CommandManager.argument("realm", StringArgumentType.word())
                                        .suggests(REALM_SUGGESTIONS)
                                        .executes(ctx -> setRealm(
                                                ctx,
                                                EntityArgumentType.getPlayer(ctx, "target"),
                                                StringArgumentType.getString(ctx, "realm"),
                                                MinorStageHelper.MIN_STAGE))
                                        .then(CommandManager.argument("stage", IntegerArgumentType.integer(
                                                MinorStageHelper.MIN_STAGE, MinorStageHelper.MAX_STAGE))
                                                .executes(ctx -> setRealm(
                                                        ctx,
                                                        EntityArgumentType.getPlayer(ctx, "target"),
                                                        StringArgumentType.getString(ctx, "realm"),
                                                        IntegerArgumentType.getInteger(ctx, "stage")))))))
                .then(CommandManager.literal("give")
                        .then(CommandManager.argument("target", EntityArgumentType.player())
                                .executes(ctx -> adjustCultivation(
                                        ctx, EntityArgumentType.getPlayer(ctx, "target"), 1, 0))
                                .then(CommandManager.argument("realms", IntegerArgumentType.integer(0, 10))
                                        .executes(ctx -> adjustCultivation(
                                                ctx,
                                                EntityArgumentType.getPlayer(ctx, "target"),
                                                IntegerArgumentType.getInteger(ctx, "realms"),
                                                0))
                                        .then(CommandManager.argument("stages", IntegerArgumentType.integer(0, 50))
                                                .executes(ctx -> adjustCultivation(
                                                        ctx,
                                                        EntityArgumentType.getPlayer(ctx, "target"),
                                                        IntegerArgumentType.getInteger(ctx, "realms"),
                                                        IntegerArgumentType.getInteger(ctx, "stages")))))))
                .then(CommandManager.literal("remove")
                        .then(CommandManager.argument("target", EntityArgumentType.player())
                                .executes(ctx -> adjustCultivation(
                                        ctx, EntityArgumentType.getPlayer(ctx, "target"), -1, 0))
                                .then(CommandManager.argument("realms", IntegerArgumentType.integer(0, 10))
                                        .executes(ctx -> adjustCultivation(
                                                ctx,
                                                EntityArgumentType.getPlayer(ctx, "target"),
                                                -IntegerArgumentType.getInteger(ctx, "realms"),
                                                0))
                                        .then(CommandManager.argument("stages", IntegerArgumentType.integer(0, 50))
                                                .executes(ctx -> adjustCultivation(
                                                        ctx,
                                                        EntityArgumentType.getPlayer(ctx, "target"),
                                                        -IntegerArgumentType.getInteger(ctx, "realms"),
                                                        -IntegerArgumentType.getInteger(ctx, "stages"))))))));
    }

    private static int setRealm(CommandContext<ServerCommandSource> ctx,
                                ServerPlayerEntity target,
                                String realmInput,
                                int stage) {
        CultivationRealm parsed = parseRealm(realmInput);
        if (parsed == null) {
            ctx.getSource().sendError(Text.literal("Unknown realm: " + realmInput));
            return 0;
        }

        PlayerCultivationState state = CultivationManager.get(target);
        state.realm = parsed;
        state.setMinorStage(clampStage(stage));
        state.progress = 0;
        state.breakthroughReady = (state.minorStage == MinorStageHelper.MAX_STAGE && parsed.next() != parsed);
        state.qi = state.realm.maxQi;

        applyAndSync(target, state);
        ctx.getSource().sendFeedback(() -> Text.literal(
                "Set " + target.getName().getString() + " to " + state.realm.title + " Stage " + state.minorStage)
                .formatted(Formatting.GOLD), true);
        return 1;
    }

    private static int adjustCultivation(CommandContext<ServerCommandSource> ctx,
                                         ServerPlayerEntity target,
                                         int realmDelta,
                                         int stageDelta) {
        PlayerCultivationState state = CultivationManager.get(target);
        CultivationRealm[] realms = CultivationRealm.values();
        int maxStage = MinorStageHelper.MAX_STAGE;

        int currentIndex = state.realm.ordinal() * maxStage + (clampStage(state.minorStage) - 1);
        int maxIndex = (realms.length - 1) * maxStage + (maxStage - 1);
        int targetIndex = Math.max(0, Math.min(maxIndex, currentIndex + realmDelta * maxStage + stageDelta));

        int newRealmOrdinal = targetIndex / maxStage;
        int newStage = (targetIndex % maxStage) + 1;

        state.realm = realms[newRealmOrdinal];
        state.setMinorStage(newStage);
        state.progress = 0;
        state.breakthroughReady = (newStage == maxStage && state.realm.next() != state.realm);
        state.qi = (realmDelta > 0 || stageDelta > 0)
                ? state.realm.maxQi
                : Math.min(state.qi, state.realm.maxQi);

        applyAndSync(target, state);
        ctx.getSource().sendFeedback(() -> Text.literal(
                "Updated " + target.getName().getString() + " -> " + state.realm.title + " Stage " + state.minorStage)
                .formatted(Formatting.AQUA), true);
        return 1;
    }

    private static void applyAndSync(ServerPlayerEntity target, PlayerCultivationState state) {
        if (!target.isCreative() && !target.isSpectator() && !state.realm.canFly()) {
            target.getAbilities().allowFlying = false;
            target.getAbilities().flying = false;
            target.sendAbilitiesUpdate();
        }
        WuxiaAdvancements.grantRealm(target, state.realm);
        CultivationManager.markDirty(target);
        CultivationManager.applyRealmAttributes(target, state.realm);
        CultivationManager.sync(target);
    }

    private static CultivationRealm parseRealm(String input) {
        String normalized = input.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (CultivationRealm r : CultivationRealm.values()) {
            if (r.name().equals(normalized) || r.title.toUpperCase(Locale.ROOT).replace(' ', '_').equals(normalized)) {
                return r;
            }
        }
        return null;
    }

    private static int clampStage(int stage) {
        return Math.max(MinorStageHelper.MIN_STAGE, Math.min(MinorStageHelper.MAX_STAGE, stage));
    }
}
