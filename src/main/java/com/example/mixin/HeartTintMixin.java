package com.example.mixin;

import com.example.client.WuxiaClient;
import com.example.cultivation.CultivationRealm;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class HeartTintMixin {

    private static boolean isNormalHeart(Object type) {
        return type instanceof Enum<?> e && "NORMAL".equals(e.name());
    }

    @Inject(method = "drawHeart", at = @At("HEAD"), require = 0)
    private void wuxia$beginHeartTint(
            DrawContext context,
            Object type,
            int x,
            int y,
            boolean hardcore,
            boolean blinking,
            boolean half,
            CallbackInfo ci
    ) {
        if (isNormalHeart(type)) {
            CultivationRealm[] realms = CultivationRealm.values();
            int idx = Math.max(0, Math.min(realms.length - 1, WuxiaClient.clientRealmOrdinal));
            int rgb = realms[idx].heartTintRgb;
            float r = ((rgb >> 16) & 0xFF) / 255f;
            float g = ((rgb >> 8) & 0xFF) / 255f;
            float b = (rgb & 0xFF) / 255f;
            RenderSystem.setShaderColor(r, g, b, 1.0f);
        }
    }

    @Inject(method = "drawHeart", at = @At("RETURN"), require = 0)
    private void wuxia$endHeartTint(
            DrawContext context,
            Object type,
            int x,
            int y,
            boolean hardcore,
            boolean blinking,
            boolean half,
            CallbackInfo ci
    ) {
        if (isNormalHeart(type)) {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }
}
