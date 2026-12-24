package com.example.mixin;

import com.example.client.WuxiaClient;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LightmapTextureManager.class)
public class LightmapTextureManagerMixin {

    @ModifyVariable(method = "getBrightness", at = @At("HEAD"), argsOnly = true)
    private static int wuxia$forceFullbright(int lightLevel) {
        return WuxiaClient.isDivineSenseFullbright() ? 15 : lightLevel;
    }
}
