package com.example.client;
import com.example.cultivation.CultivationRealm;
import com.example.network.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class WuxiaClient implements ClientModInitializer {
    public static int clientRealmOrdinal = 0, clientProgress = 0, clientRequiredProgress = 100;
    public static float clientQi = 100f, clientMaxQi = 100f;
    private static KeyBinding breakthroughKey, palmStrikeKey, infoKey;

    @Override
    public void onInitializeClient() {
        breakthroughKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.breakthrough", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.wuxia.cultivation"));
        palmStrikeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.palm_strike", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.wuxia.cultivation"));
        infoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.info", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.wuxia.cultivation"));

        ClientPlayNetworking.registerGlobalReceiver(CultivationSyncPayload.ID, (p, ctx) -> ctx.client().execute(() -> {
            clientRealmOrdinal = p.realmOrdinal();
            clientQi = p.qi();
            clientMaxQi = Math.max(1f, p.maxQi());
            clientProgress = p.progress();
            clientRequiredProgress = Math.max(1, p.requiredProgress());
        }));

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.player == null) return;
            while (breakthroughKey.wasPressed()) {
                ClientPlayNetworking.send(new CultivationActionPayload(CultivationActionPayload.ACTION_BREAKTHROUGH));
            }
            while (palmStrikeKey.wasPressed()) {
                ClientPlayNetworking.send(new CultivationActionPayload(CultivationActionPayload.ACTION_PALM_STRIKE));
            }
            while (infoKey.wasPressed()) {
                ClientPlayNetworking.send(new CultivationActionPayload(CultivationActionPayload.ACTION_SHOW_INFO));
            }
        });

        HudRenderCallback.EVENT.register((dc, tc) -> {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c.player == null || c.options.hudHidden) return;
            int w = c.getWindow().getScaledWidth(), h = c.getWindow().getScaledHeight();
            int bw = 100, x = w / 2 - bw / 2, y = h - 54;
            int fill = Math.round(bw * Math.max(0f, Math.min(1f, clientQi / clientMaxQi)));
            dc.fill(x - 1, y - 1, x + bw + 1, y + 7, 0xAA000000);
            dc.fill(x, y, x + fill, y + 6, 0xFF38BDF8);
            CultivationRealm[] realms = CultivationRealm.values();
            String name = realms[Math.max(0, Math.min(realms.length - 1, clientRealmOrdinal))].title;
            int pct = Math.min(100, (clientProgress * 100) / clientRequiredProgress);
            dc.drawCenteredTextWithShadow(c.textRenderer, name + " | " + pct + "%", w / 2, y - 11, 0xE2E8F0);
        });
    }
}
