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
    @Inject(method = "drawHeart", at = @At("HEAD"))
    private void wuxia$tintHeartStart(DrawContext context, Enum<?> type, int x, int y, boolean hardcore, boolean blinking, boolean half, CallbackInfo ci) {
        if (type == null || !"NORMAL".equals(type.name())) return;
        CultivationRealm[] realms = CultivationRealm.values();
        int idx = Math.max(0, Math.min(realms.length - 1, WuxiaClient.clientRealmOrdinal));
        int rgb = realms[idx].heartTintRgb;
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        RenderSystem.setShaderColor(r, g, b, 1.0f);
    }

    @Inject(method = "drawHeart", at = @At("RETURN"))
    private void wuxia$tintHeartEnd(DrawContext context, Enum<?> type, int x, int y, boolean hardcore, boolean blinking, boolean half, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
