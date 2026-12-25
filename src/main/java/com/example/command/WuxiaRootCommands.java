package com.example.command;

import com.example.cultivation.CultivationManager;
import com.example.cultivation.InnateBody;
import com.example.cultivation.PlayerCultivationState;
import com.example.cultivation.SpiritualRoot;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class WuxiaRootCommands {
    private WuxiaRootCommands() {
    }

    public static void attach(LiteralArgumentBuilder<ServerCommandSource> root) {
        root.then(CommandManager.literal("root")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.literal("get")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> getRoot(
                                        ctx.getSource(),
                                        EntityArgumentType.getPlayer(ctx, "player")
                                ))))
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .then(CommandManager.argument("element", StringArgumentType.word())
                                        .executes(ctx -> setRoot(
                                                ctx.getSource(),
                                                EntityArgumentType.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "element"),
                                                50
                                        ))
                                        .then(CommandManager.argument("purity", IntegerArgumentType.integer(1, 100))
                                                .executes(ctx -> setRoot(
                                                        ctx.getSource(),
                                                        EntityArgumentType.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "element"),
                                                        IntegerArgumentType.getInteger(ctx, "purity")
                                                ))))))
                .then(CommandManager.literal("body")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .then(CommandManager.argument("body", StringArgumentType.word())
                                        .executes(ctx -> setBody(
                                                ctx.getSource(),
                                                EntityArgumentType.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "body")
                                        ))))));
    }

    private static int getRoot(ServerCommandSource src, ServerPlayerEntity target) {
        PlayerCultivationState state = CultivationManager.get(target);
        src.sendFeedback(() -> Text.literal(
                target.getName().getString()
                        + " | Root: " + state.spiritualRoot
                        + " (Purity " + state.rootPurity + "%)"
                        + " | Body: " + state.innateBody
                        + " | Biome Blessing Active: " + state.activeBiomeBlessing
        ), false);
        return 1;
    }

    private static int setRoot(ServerCommandSource src, ServerPlayerEntity target, String rawElement, int purity) {
        SpiritualRoot element = SpiritualRoot.fromName(rawElement);
        PlayerCultivationState state = CultivationManager.get(target);
        state.innateInitialized = true;
        state.spiritualRoot = element;
        state.rootPurity = Math.max(1, Math.min(100, purity));
        CultivationManager.sync(target);

        src.sendFeedback(() -> Text.literal(
                "Set " + target.getName().getString() + "'s spiritual root to " + element + " (" + state.rootPurity + "%)"
        ), true);
        return 1;
    }

    private static int setBody(ServerCommandSource src, ServerPlayerEntity target, String rawBody) {
        InnateBody body = InnateBody.fromName(rawBody);
        PlayerCultivationState state = CultivationManager.get(target);
        state.innateInitialized = true;
        state.innateBody = body;
        CultivationManager.sync(target);

        src.sendFeedback(() -> Text.literal(
                "Set " + target.getName().getString() + "'s innate body to " + body
        ), true);
        return 1;
    }
}
