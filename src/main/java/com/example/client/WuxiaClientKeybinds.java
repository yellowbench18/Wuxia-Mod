package com.example.client;

import com.example.network.CultivationActionPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class WuxiaClientKeybinds {
    private static KeyBinding castTechniqueKey;
    private static KeyBinding cycleElementKey;

    private WuxiaClientKeybinds() {}

    public static void init() {
        castTechniqueKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.cast_technique",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.wuxia.cultivation"
        ));

        cycleElementKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.cycle_element",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.wuxia.cultivation"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            while (cycleElementKey.wasPressed()) {
                ClientPlayNetworking.send(
                        new CultivationActionPayload(CultivationActionPayload.ACTION_CYCLE_ELEMENT)
                );
            }
            while (castTechniqueKey.wasPressed()) {
                ClientPlayNetworking.send(
                        new CultivationActionPayload(CultivationActionPayload.ACTION_CAST_TECHNIQUE)
                );
            }
        });
    }
}
