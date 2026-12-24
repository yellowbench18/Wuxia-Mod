package com.example.mixin;

import com.example.client.WuxiaClient;
import com.example.cultivation.CultivationRealm;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InGameHud.class)
public class HeartTintMixin {
    @WrapOperation(
            method = "drawHearts",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawHeart(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/gui/hud/InGameHud$HeartType;IIZZZ)V"
            ),
            require = 0
    )
    private void wuxia$tintHeart(
            InGameHud instance,
            DrawContext context,
            Object heartType,
            int x,
            int y,
            boolean hardcore,
            boolean blinking,
            boolean half,
            Operation<Void> original
    ) {
        boolean isNormal = heartType != null && "NORMAL".equals(heartType.toString());
        if (isNormal) {
            CultivationRealm[] realms = CultivationRealm.values();
            int idx = Math.max(0, Math.min(realms.length - 1, WuxiaClient.clientRealmOrdinal));
            int rgb = realms[idx].heartTintRgb;
            float r = ((rgb >> 16) & 0xFF) / 255f;
            float g = ((rgb >> 8) & 0xFF) / 255f;
            float b = (rgb & 0xFF) / 255f;
            RenderSystem.setShaderColor(r, g, b, 1.0f);
        }
        try {
            original.call(instance, context, heartType, x, y, hardcore, blinking, half);
        } finally {
            if (isNormal) {
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            }
        }
    }
}
