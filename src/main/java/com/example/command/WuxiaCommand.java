package com.example.command;

import com.example.cultivation.CultivationManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

public final class WuxiaCommand {
    private WuxiaCommand() {
    }

    public static void register(
            CommandDispatcher<ServerCommandSource> dispatcher,
            CommandRegistryAccess registryAccess,
            CommandManager.RegistrationEnvironment env
    ) {
        var root = CommandManager.literal("wuxia")
                .executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrThrow();
                    CultivationManager.sendRealmInfo(player, false);
                    return 1;
                });

        WuxiaRootCommands.attach(root);
        WuxiaRealmCommands.attach(root);
        WuxiaGiveCommands.attach(root, registryAccess);
        WuxiaReferenceCommands.attach(root, dispatcher);

        dispatcher.register(root);
    }
}
