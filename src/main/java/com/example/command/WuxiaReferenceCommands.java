package com.example.command;

import com.example.cultivation.CultivationRealm;
import com.example.cultivation.MinorStageHelper;
import com.example.item.WuxiaItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.CommandNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.command.CommandSource;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class WuxiaReferenceCommands {
    private static final SuggestionProvider<ServerCommandSource> REALM_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(
                    Arrays.stream(CultivationRealm.values()).map(r -> r.name().toLowerCase(Locale.ROOT)),
                    builder);

    private WuxiaReferenceCommands() {
    }

    public static void attach(
            LiteralArgumentBuilder<ServerCommandSource> root,
            CommandDispatcher<ServerCommandSource> dispatcher
    ) {
        SuggestionProvider<ServerCommandSource> topicSuggestions = (ctx, builder) -> {
            CommandNode<ServerCommandSource> wuxiaNode = dispatcher.getRoot().getChild("wuxia");
            List<String> names = new ArrayList<>();
            if (wuxiaNode != null) {
                for (CommandNode<ServerCommandSource> child : wuxiaNode.getChildren()) {
                    names.add(child.getName());
                }
            }
            return CommandSource.suggestMatching(names, builder);
        };

        root.then(CommandManager.literal("help")
                .executes(ctx -> sendCommandHelp(ctx.getSource(), dispatcher, ""))
                .then(CommandManager.argument("topic", StringArgumentType.word())
                        .suggests(topicSuggestions)
                        .executes(ctx -> sendCommandHelp(
                                ctx.getSource(),
                                dispatcher,
                                StringArgumentType.getString(ctx, "topic")))));

        root.then(CommandManager.literal("realms")
                .executes(ctx -> sendRealms(ctx.getSource()))
                .then(CommandManager.argument("realm", StringArgumentType.word())
                        .suggests(REALM_SUGGESTIONS)
                        .executes(ctx -> sendRealmDetail(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "realm")))));

        root.then(CommandManager.literal("stages")
                .executes(ctx -> sendStages(ctx.getSource())));

        root.then(CommandManager.literal("cores")
                .executes(ctx -> sendCores(ctx.getSource())));
    }

    private static int sendCommandHelp(
            ServerCommandSource source,
            CommandDispatcher<ServerCommandSource> dispatcher,
            String rawFilter
    ) {
        CommandNode<ServerCommandSource> wuxiaNode = dispatcher.getRoot().getChild("wuxia");
        if (wuxiaNode == null) {
            source.sendError(Text.literal("Could not inspect /wuxia command tree."));
            return 0;
        }

        String filter = rawFilter == null ? "" : rawFilter.trim().toLowerCase(Locale.ROOT);
        String[] usages = dispatcher.getAllUsage(wuxiaNode, source, true);
        Arrays.sort(usages);

        source.sendMessage(Text.literal("=== Wuxia Commands ===")
                .formatted(Formatting.AQUA, Formatting.BOLD));

        int shown = 0;
        for (String usage : usages) {
            String full = "/" + usage;
            if (!filter.isEmpty() && !full.toLowerCase(Locale.ROOT).contains(filter)) {
                continue;
            }
            source.sendMessage(Text.literal("• " + full).formatted(Formatting.GRAY));
            shown++;
        }

        if (shown == 0) {
            source.sendMessage(Text.literal("No commands matched: " + rawFilter).formatted(Formatting.YELLOW));
        }
        return shown;
    }

    private static int sendRealms(ServerCommandSource source) {
        source.sendMessage(Text.literal("=== Cultivation Realms ===")
                .formatted(Formatting.GOLD, Formatting.BOLD));
        for (CultivationRealm r : CultivationRealm.values()) {
            source.sendMessage(Text.literal(r.ordinal() + ". " + r.name().toLowerCase(Locale.ROOT))
                    .formatted(Formatting.AQUA)
                    .append(Text.literal(" (" + r.title + ") - Qi " + (int) r.maxQi
                            + ", Prog " + r.requiredProgress).formatted(Formatting.WHITE)));
        }
        return CultivationRealm.values().length;
    }

    private static int sendRealmDetail(ServerCommandSource source, String input) {
        String normalized = input.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (CultivationRealm r : CultivationRealm.values()) {
            if (r.name().equals(normalized) || r.title.toUpperCase(Locale.ROOT).replace(' ', '_').equals(normalized)) {
                source.sendMessage(Text.literal("=== " + r.title + " (" + r.name().toLowerCase(Locale.ROOT) + ") ===")
                        .formatted(Formatting.GOLD, Formatting.BOLD));
                source.sendMessage(Text.literal("Max Qi: " + (int) r.maxQi + " | Progress: " + r.requiredProgress)
                        .formatted(Formatting.WHITE));
                source.sendMessage(Text.literal("Bonuses: +" + r.bonusHealth + " HP, +" + r.bonusAttack
                        + " Atk, +" + r.bonusSpeed + " Spd").formatted(Formatting.AQUA));
                source.sendMessage(Text.literal("Abilities: " + r.abilitySummary).formatted(Formatting.GRAY));
                return 1;
            }
        }
        source.sendError(Text.literal("Unknown realm: " + input));
        return 0;
    }

    private static int sendStages(ServerCommandSource source) {
        source.sendMessage(Text.literal("=== Stages ===")
                .formatted(Formatting.GREEN, Formatting.BOLD));
        source.sendMessage(Text.literal("Minor stages: " + MinorStageHelper.MIN_STAGE + "–" + MinorStageHelper.MAX_STAGE)
                .formatted(Formatting.WHITE));
        source.sendMessage(Text.literal("Use /wuxia realm set <player> <realm> <1–9> or /wuxia realm give <player> [realms] [stages]")
                .formatted(Formatting.GRAY));
        return 1;
    }

    private static int sendCores(ServerCommandSource source) {
        source.sendMessage(Text.literal("=== Monster Cores ===")
                .formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD));
        source.sendMessage(Text.literal("Mortal/Animals -> " + Registries.ITEM.getId(WuxiaItems.MORTAL_BEAST_CORE))
                .formatted(Formatting.WHITE));
        for (CultivationRealm r : CultivationRealm.values()) {
            if (r == CultivationRealm.MORTAL) continue;
            source.sendMessage(Text.literal(r.name().toLowerCase(Locale.ROOT) + " -> "
                    + Registries.ITEM.getId(WuxiaItems.coreForRealm(r))).formatted(Formatting.GRAY));
        }
        return 1;
    }
}
