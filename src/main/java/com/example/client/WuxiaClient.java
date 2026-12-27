package com.example.client;

import com.example.cultivation.BareHandMining;
import com.example.cultivation.CultivationRealm;
import com.example.network.*;
import com.example.sense.DivineSenseFilter;
import com.example.sense.client.DivineSenseRenderer;
import com.example.sense.client.DivineSenseScanner;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class WuxiaClient implements ClientModInitializer {
    public static volatile int clientRealmOrdinal = 0;
    public static int clientProgress = 0, clientRequiredProgress = 100;
    public static float clientQi = 100f, clientMaxQi = 100f;

    // Synced guide / constitution state
    public static volatile int clientMinorStage = 1;
    public static volatile boolean clientBreakthroughReady = false;
    public static volatile boolean clientCrippledMeridians = false;
    public static volatile int clientCombatTrialKills = 0;
    public static volatile int clientAscensionQuestsCompleted = 0;
    public static volatile String clientSpiritualRoot = "Unknown";
    public static volatile int clientRootPurity = 0;
    public static volatile String clientInnateBody = "None";
    public static volatile boolean clientActiveBiomeBlessing = false;
    public static volatile boolean clientRequireMonsterCoresForProgress = false;
    public static volatile int clientAscensionQuestsRequired = 0;
    public static volatile boolean clientBypassAscensionQuests = false;
    public static volatile double clientForcedBreakthroughBaseChance = 0.0;

    // Divine Sense state
    private static List<DivineSenseResultPayload.Entry> senseEntries = Collections.emptyList();
    private static int senseTicksRemaining = 0;
    private static boolean senseFullbright = false;
    private static int currentFilterMode = CultivationActionPayload.FILTER_ALL_ORES;
    private static String currentFilterQuery = "";

    private static final DivineSenseFilter SENSE_FILTER = new DivineSenseFilter();
    private static final DivineSenseScanner SENSE_SCANNER = new DivineSenseScanner();

    private static KeyBinding breakthroughKey, palmStrikeKey, infoKey, divineSenseKey, senseFilterKey, configKey;
    private static boolean wasJumpPressed = false;

    public static boolean isDivineSenseFullbright() {
        return senseTicksRemaining > 0 && senseFullbright;
    }

    public static boolean hasActiveServerSense() {
        return senseTicksRemaining > 0 && !senseEntries.isEmpty();
    }

    public static DivineSenseFilter senseFilter() {
        return SENSE_FILTER;
    }

    public static DivineSenseScanner senseScanner() {
        return SENSE_SCANNER;
    }

    public static void setClientRealmOrdinal(int ordinal) {
        int clamped = Math.max(0, Math.min(CultivationRealm.values().length - 1, ordinal));
        clientRealmOrdinal = clamped;
        BareHandMining.ClientRealmCache.setRealmOrdinal(clamped);
    }

    public static void setCustomSenseQuery(String query) {
        currentFilterQuery = query == null ? "" : query.trim();
        currentFilterMode = currentFilterQuery.isEmpty()
                ? CultivationActionPayload.FILTER_ALL_ORES
                : CultivationActionPayload.FILTER_QUERY;
        SENSE_FILTER.setSearchQuery(currentFilterQuery);
    }

    @Override
    public void onInitializeClient() {
        breakthroughKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.breakthrough", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.wuxia.cultivation"));
        palmStrikeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.palm_strike", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.wuxia.cultivation"));
        infoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.info", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.wuxia.cultivation"));
        divineSenseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.divine_sense", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.wuxia.cultivation"));
        senseFilterKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.sense_filter", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.wuxia.cultivation"));
        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.wuxia.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.wuxia.cultivation"));
        WuxiaClientKeybinds.init();

        // S2C: Sync realm, Qi, constitution & breakthrough gates
        ClientPlayNetworking.registerGlobalReceiver(CultivationSyncPayload.ID, (p, ctx) -> ctx.client().execute(() -> {
            setClientRealmOrdinal(p.realmOrdinal());
            clientQi = p.qi();
            clientMaxQi = Math.max(1f, p.maxQi());
            clientProgress = p.progress();
            clientRequiredProgress = Math.max(1, p.requiredProgress());
            clientMinorStage = p.minorStage();
            clientBreakthroughReady = p.breakthroughReady();
            clientCrippledMeridians = p.crippledMeridians();
            clientCombatTrialKills = p.combatTrialKills();
            clientAscensionQuestsCompleted = p.ascensionQuestsCompleted();
            clientSpiritualRoot = p.spiritualRoot();
            clientRootPurity = p.rootPurity();
            clientInnateBody = p.innateBody();
            clientActiveBiomeBlessing = p.activeBiomeBlessing();
            clientRequireMonsterCoresForProgress = p.requireMonsterCoresForProgress();
            clientAscensionQuestsRequired = p.ascensionQuestsRequired();
            clientBypassAscensionQuests = p.bypassAscensionQuests();
            clientForcedBreakthroughBaseChance = p.forcedBreakthroughBaseChance();
        }));

        // S2C: Receive Divine Sense scan matches & fullbright duration
        ClientPlayNetworking.registerGlobalReceiver(DivineSenseResultPayload.ID, (p, ctx) -> ctx.client().execute(() -> {
            senseEntries = p.entries();
            senseTicksRemaining = p.durationTicks();
            senseFullbright = p.fullbright();
        }));

        // Client command: /sense <item_or_block_name>
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("sense")
                        .then(ClientCommandManager.argument("query", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    setCustomSenseQuery(StringArgumentType.getString(ctx, "query"));
                                    ctx.getSource().sendFeedback(Text.literal(
                                            "Divine Sense filter set to Custom Query: \"" + currentFilterQuery + "\"")
                                            .formatted(Formatting.LIGHT_PURPLE));
                                    return 1;
                                }))));

        DivineSenseRenderer.register(SENSE_SCANNER);

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.player == null) {
                senseTicksRemaining = 0;
                senseEntries = Collections.emptyList();
                DivineSenseRenderer.setEnabled(false);
                return;
            }

            if (senseTicksRemaining > 0) {
                senseTicksRemaining--;
                if (senseTicksRemaining == 0) {
                    senseEntries = Collections.emptyList();
                    senseFullbright = false;
                }
            }

            if (DivineSenseRenderer.isEnabled() && senseTicksRemaining <= 0 && c.world != null) {
                int radius = 24 + clientRealmOrdinal * 6;
                SENSE_SCANNER.tick(c.world, c.player.getEyePos(), radius, 10, SENSE_FILTER);
            }

            while (breakthroughKey.wasPressed()) {
                ClientPlayNetworking.send(new CultivationActionPayload(CultivationActionPayload.ACTION_BREAKTHROUGH));
            }
            while (palmStrikeKey.wasPressed()) {
                ClientPlayNetworking.send(new CultivationActionPayload(CultivationActionPayload.ACTION_PALM_STRIKE));
            }
            while (infoKey.wasPressed()) {
                ClientPlayNetworking.send(new CultivationActionPayload(CultivationActionPayload.ACTION_SHOW_INFO));
            }
            while (senseFilterKey.wasPressed()) {
                c.setScreen(new DivineSenseScreen(c.currentScreen, SENSE_FILTER));
            }
            while (divineSenseKey.wasPressed()) {
                ClientPlayNetworking.send(new CultivationActionPayload(
                        CultivationActionPayload.ACTION_DIVINE_SENSE, currentFilterMode, currentFilterQuery));
            }
            while (configKey.wasPressed()) {
                c.setScreen(new WuxiaConfigScreen(c.currentScreen));
            }

            // Qinggong mid-air jump edge trigger
            boolean jumpDown = c.options.jumpKey.isPressed();
            if (jumpDown && !wasJumpPressed && !c.player.isOnGround() && !c.player.getAbilities().flying) {
                ClientPlayNetworking.send(new CultivationActionPayload(CultivationActionPayload.ACTION_QINGGONG_JUMP));
            }
            wasJumpPressed = jumpDown;
        });

        // World-space X-Ray wireframe outlines
        WorldRenderEvents.LAST.register(WuxiaClient::renderDivineSenseOutlines);

        // HUD Qi bar, realm-tinted HP readout, and active Divine Sense filter indicator
        HudRenderCallback.EVENT.register((dc, tc) -> {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c.player == null || c.options.hudHidden) return;
            int w = c.getWindow().getScaledWidth(), h = c.getWindow().getScaledHeight();
            int bw = 100, x = w / 2 - bw / 2, y = h - 54;
            int fill = Math.round(bw * Math.max(0f, Math.min(1f, clientQi / clientMaxQi)));
            dc.fill(x - 1, y - 1, x + bw + 1, y + 7, 0xAA000000);
            dc.fill(x, y, x + fill, y + 6, 0xFF38BDF8);

            CultivationRealm[] realms = CultivationRealm.values();
            CultivationRealm realm = realms[Math.max(0, Math.min(realms.length - 1, clientRealmOrdinal))];
            int pct = Math.min(100, (clientProgress * 100) / clientRequiredProgress);
            int realmColor = 0xFF000000 | realm.heartTintRgb;

            dc.drawCenteredTextWithShadow(
                    c.textRenderer,
                    realm.title + " | " + pct + "% | HP " + Math.round(c.player.getHealth()) + "/" + Math.round(c.player.getMaxHealth()),
                    w / 2,
                    y - 11,
                    realmColor
            );

            if (senseTicksRemaining > 0) {
                String senseHud = "Divine Sense [" + getFilterLabel() + "] " + (senseTicksRemaining / 20 + 1) + "s";
                dc.drawCenteredTextWithShadow(c.textRenderer, senseHud, w / 2, y - 22, 0x33EBFF);
            }
        });
    }

    private static String getFilterLabel() {
        return switch (currentFilterMode) {
            case CultivationActionPayload.FILTER_VALUABLES -> "Valuables";
            case CultivationActionPayload.FILTER_CONTAINERS -> "Chests/Containers";
            case CultivationActionPayload.FILTER_QUERY -> "Query: " + (currentFilterQuery.isEmpty() ? "<none>" : currentFilterQuery);
            default -> "All Ores";
        };
    }

    private static void renderDivineSenseOutlines(WorldRenderContext context) {
        if (senseTicksRemaining <= 0 || senseEntries.isEmpty()) return;

        MatrixStack matrices = context.matrixStack();
        Camera camera = context.camera();
        if (matrices == null || camera == null) return;

        Vec3d camPos = camera.getPos();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        try {
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.begin(
                    VertexFormat.DrawMode.DEBUG_LINES,
                    VertexFormats.POSITION_COLOR
            );

            matrices.push();
            matrices.translate(-camPos.x, -camPos.y, -camPos.z);
            Matrix4f model = matrices.peek().getPositionMatrix();

            for (DivineSenseResultPayload.Entry entry : senseEntries) {
                BlockPos pos = entry.pos();
                int rgb = entry.colorRgb();
                float r = ((rgb >> 16) & 0xFF) / 255f;
                float g = ((rgb >> 8) & 0xFF) / 255f;
                float b = (rgb & 0xFF) / 255f;

                // Slight inset (0.01) avoids z-fighting on exposed block edges
                emitWireBox(
                        buffer, model,
                        pos.getX() + 0.01, pos.getY() + 0.01, pos.getZ() + 0.01,
                        pos.getX() + 0.99, pos.getY() + 0.99, pos.getZ() + 0.99,
                        r, g, b, 0.95f
                );

                // Center pip makes buried single blocks easier to spot through dense stone
                double cx = pos.getX() + 0.5;
                double cy = pos.getY() + 0.5;
                double cz = pos.getZ() + 0.5;
                double s = 0.14;
                emitWireBox(
                        buffer, model,
                        cx - s, cy - s, cz - s,
                        cx + s, cy + s, cz + s,
                        r, g, b, 1.0f
                );
            }

            matrices.pop();

            BuiltBuffer built = buffer.endNullable();
            if (built != null) {
                BufferRenderer.drawWithGlobalProgram(built);
            }
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static void emitWireBox(
            BufferBuilder buf,
            Matrix4f m,
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            float r, float g, float b, float a) {
        line(buf, m, x0, y0, z0, x1, y0, z0, r, g, b, a);
        line(buf, m, x1, y0, z0, x1, y0, z1, r, g, b, a);
        line(buf, m, x1, y0, z1, x0, y0, z1, r, g, b, a);
        line(buf, m, x0, y0, z1, x0, y0, z0, r, g, b, a);

        line(buf, m, x0, y1, z0, x1, y1, z0, r, g, b, a);
        line(buf, m, x1, y1, z0, x1, y1, z1, r, g, b, a);
        line(buf, m, x1, y1, z1, x0, y1, z1, r, g, b, a);
        line(buf, m, x0, y1, z1, x0, y1, z0, r, g, b, a);

        line(buf, m, x0, y0, z0, x0, y1, z0, r, g, b, a);
        line(buf, m, x1, y0, z0, x1, y1, z0, r, g, b, a);
        line(buf, m, x1, y0, z1, x1, y1, z1, r, g, b, a);
        line(buf, m, x0, y0, z1, x0, y1, z1, r, g, b, a);
    }

    private static void line(
            BufferBuilder buf,
            Matrix4f m,
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            float r, float g, float b, float a) {
        buf.vertex(m, (float) x0, (float) y0, (float) z0).color(r, g, b, a);
        buf.vertex(m, (float) x1, (float) y1, (float) z1).color(r, g, b, a);
    }
}
