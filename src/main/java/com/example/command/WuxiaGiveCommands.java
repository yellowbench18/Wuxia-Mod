package com.example.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class WuxiaGiveCommands {
    private static final String MOD_ID = "wuxia";

    private static final SuggestionProvider<ServerCommandSource> WUXIA_ITEMS = (ctx, builder) -> {
        var ids = Registries.ITEM.getIds().stream()
                .filter(id -> MOD_ID.equals(id.getNamespace()));
        return CommandSource.suggestIdentifiers(ids, builder);
    };

    private WuxiaGiveCommands() {
    }

    public static void attach(LiteralArgumentBuilder<ServerCommandSource> root, CommandRegistryAccess access) {
        root.then(CommandManager.literal("give")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                        .then(CommandManager.argument("item", IdentifierArgumentType.identifier())
                                .suggests(WUXIA_ITEMS)
                                .executes(ctx -> giveItem(
                                        ctx.getSource(),
                                        EntityArgumentType.getPlayer(ctx, "player"),
                                        IdentifierArgumentType.getIdentifier(ctx, "item"),
                                        1
                                ))
                                .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 64))
                                        .executes(ctx -> giveItem(
                                                ctx.getSource(),
                                                EntityArgumentType.getPlayer(ctx, "player"),
                                                IdentifierArgumentType.getIdentifier(ctx, "item"),
                                                IntegerArgumentType.getInteger(ctx, "count")
                                        ))))));
    }

    private static int giveItem(ServerCommandSource src, ServerPlayerEntity target, Identifier id, int count) {
        Item item = Registries.ITEM.getOrEmpty(id).orElse(null);
        if (item == null || !MOD_ID.equals(Registries.ITEM.getId(item).getNamespace())) {
            src.sendError(Text.literal("Unknown wuxia item: " + id));
            return 0;
        }
        ItemStack stack = new ItemStack(item, count);
        target.giveItemStack(stack);
        src.sendFeedback(() -> Text.literal("Gave " + count + "x " + id + " to " + target.getName().getString()), true);
        return 1;
    }
}
