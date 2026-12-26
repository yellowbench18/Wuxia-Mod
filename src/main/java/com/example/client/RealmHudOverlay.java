package com.example.client;

import com.example.cultivation.CultivationRealm;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.GameMode;

public final class RealmHudOverlay {
    private RealmHudOverlay() {}

    public static void register() {
        HudRenderCallback.EVENT.register((DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) {
                return;
            }
            if (client.player.isSpectator()
                    || (client.interactionManager != null
                    && client.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR)) {
                return;
            }

            PlayerEntity player = client.player;
            CultivationRealm[] realms = CultivationRealm.values();
            int idx = Math.max(0, Math.min(realms.length - 1, WuxiaClient.clientRealmOrdinal));
            CultivationRealm realm = realms[idx];

            int screenWidth = client.getWindow().getScaledWidth();
            int screenHeight = client.getWindow().getScaledHeight();

            // Anchor top-left so it stays clear of WuxiaClient's centered Qi/realm HUD at h - 54
            int x = 8;
            int y = 8;
            if (screenHeight < 24) {
                y = 0;
            }

            int rgb = realm.heartTintRgb;
            int accentColor = 0xFF000000 | rgb;
            int bgColor = 0x9910141C;

            context.fill(x, y, x + 96, y + 13, bgColor);
            context.fill(x, y, x + 3, y + 13, accentColor);

            float hp = player.getHealth();
            float maxHp = player.getMaxHealth();
            float ratio = maxHp > 0f ? Math.max(0f, Math.min(1f, hp / maxHp)) : 0f;
            int fillWidth = Math.round(91 * ratio);
            context.fill(x + 4, y + 10, x + 4 + fillWidth, y + 12, accentColor);

            String label = String.format("%s %.0f/%.0f", realm.title, hp, maxHp);
            context.drawTextWithShadow(client.textRenderer, label, x + 6, y + 2, 0xFFFFFF);
        });
    }
}
