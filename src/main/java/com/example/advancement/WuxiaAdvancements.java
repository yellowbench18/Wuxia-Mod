package com.example.advancement;

import com.example.WuxiaCultivation;
import com.example.cultivation.CultivationRealm;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class WuxiaAdvancements {
    private WuxiaAdvancements() {}

    public static void grant(ServerPlayerEntity player, String path, String criterion) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        AdvancementEntry entry = server.getAdvancementLoader()
                .get(Identifier.of(WuxiaCultivation.MOD_ID, path));
        if (entry != null) {
            player.getAdvancementTracker().grantCriterion(entry, criterion);
        }
    }

    public static void grantRealm(ServerPlayerEntity player, CultivationRealm realm) {
        String path = switch (realm) {
            case QI_CONDENSATION -> "qi_condensation";
            case FOUNDATION_ESTABLISHMENT -> "foundation_establishment";
            case CORE_FORMATION -> "core_formation";
            case NASCENT_SOUL -> "nascent_soul";
            case SOUL_TRANSFORMATION -> "soul_transformation";
            case ASCENSION -> "ascension";
            default -> null;
        };
        if (path != null) {
            grant(player, path, "realm_reached");
        }
    }
}
