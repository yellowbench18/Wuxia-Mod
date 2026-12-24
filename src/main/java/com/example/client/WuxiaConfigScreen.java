package com.example.client;

import com.example.config.WuxiaConfig;
import com.example.network.WuxiaConfigPayload;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class WuxiaConfigScreen extends Screen {
    private final Screen parent;
    private int palmTicks;
    private int senseTicks;
    private int durationTicks;
    private float baseQiRegenPerSecond;
    private float flightQiCostPerTick;
    private int ascensionQuestsRequired;
    private boolean bypassAscensionQuests;

    public WuxiaConfigScreen(Screen parent) {
        super(Text.literal("Wuxia Cultivation Config"));
        this.parent = parent;
        WuxiaConfig cfg = WuxiaConfig.get();
        this.palmTicks = cfg.palmCooldownTicks;
        this.senseTicks = cfg.senseCooldownTicks;
        this.durationTicks = cfg.senseDurationTicks;
        this.baseQiRegenPerSecond = cfg.baseQiRegenPerSecond;
        this.flightQiCostPerTick = cfg.flightQiCostPerTick;
        this.ascensionQuestsRequired = cfg.ascensionQuestsRequired;
        this.bypassAscensionQuests = cfg.bypassAscensionQuests;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = Math.max(24, this.height / 6);

        addDrawableChild(new TickSlider(cx - 110, y, 220, 20, "Palm Cooldown", palmTicks, 600, val -> palmTicks = val));
        addDrawableChild(new TickSlider(cx - 110, y + 24, 220, 20, "Sense Cooldown", senseTicks, 1200, val -> senseTicks = val));
        addDrawableChild(new TickSlider(cx - 110, y + 48, 220, 20, "Sense Duration", durationTicks, 600, val -> durationTicks = Math.max(20, val)));

        addDrawableChild(new FloatSlider(cx - 110, y + 72, 220, 20, "Qi Regen /s", baseQiRegenPerSecond, 50f, 0.5f,
                val -> baseQiRegenPerSecond = (float) val));
        addDrawableChild(new FloatSlider(cx - 110, y + 96, 220, 20, "Flight Qi /tick", flightQiCostPerTick, 10f, 0.1f,
                val -> flightQiCostPerTick = (float) val));
        addDrawableChild(new IntSlider(cx - 110, y + 120, 220, 20, "Ascension Quests", ascensionQuestsRequired, 15,
                val -> ascensionQuestsRequired = val));

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Ascension Quests: " + (bypassAscensionQuests ? "Bypassed" : "Required")),
                btn -> {
                    bypassAscensionQuests = !bypassAscensionQuests;
                    btn.setMessage(Text.literal("Ascension Quests: " + (bypassAscensionQuests ? "Bypassed" : "Required")));
                }).dimensions(cx - 110, y + 146, 220, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Grant Ascension Now"), btn -> {
            sendPayload(false, true);
            close();
        }).dimensions(cx - 110, y + 170, 220, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Reset Defaults"), btn -> {
            palmTicks = 20;
            senseTicks = 200;
            durationTicks = 120;
            baseQiRegenPerSecond = 2.0f;
            flightQiCostPerTick = 0.5f;
            ascensionQuestsRequired = 3;
            bypassAscensionQuests = false;
            clearAndInit();
        }).dimensions(cx - 110, y + 196, 106, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Save & Apply"), btn -> {
            sendPayload(true, false);
            close();
        }).dimensions(cx + 4, y + 196, 106, 20).build());
    }

    private void sendPayload(boolean saveLocalConfig, boolean grantAscensionNow) {
        if (saveLocalConfig) {
            WuxiaConfig cfg = WuxiaConfig.get();
            cfg.palmCooldownTicks = palmTicks;
            cfg.senseCooldownTicks = senseTicks;
            cfg.senseDurationTicks = durationTicks;
            cfg.baseQiRegenPerSecond = baseQiRegenPerSecond;
            cfg.flightQiCostPerTick = flightQiCostPerTick;
            cfg.ascensionQuestsRequired = ascensionQuestsRequired;
            cfg.bypassAscensionQuests = bypassAscensionQuests;
            cfg.save();
        }

        if (client != null && client.getNetworkHandler() != null) {
            ClientPlayNetworking.send(new WuxiaConfigPayload(
                    palmTicks,
                    senseTicks,
                    durationTicks,
                    baseQiRegenPerSecond,
                    flightQiCostPerTick,
                    ascensionQuestsRequired,
                    bypassAscensionQuests,
                    grantAscensionNow
            ));
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int titleY = Math.max(8, this.height / 6 - 18);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, titleY, 0x38BDF8);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    private static class TickSlider extends SliderWidget {
        private final String label;
        private final int maxTicks;
        private final IntConsumer onChange;

        TickSlider(int x, int y, int width, int height, String label, int currentTicks, int maxTicks, IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), Math.max(0.0, Math.min(1.0, (double) currentTicks / maxTicks)));
            this.label = label;
            this.maxTicks = maxTicks;
            this.onChange = onChange;
            updateMessage();
        }

        private int getSnappedTicks() {
            int raw = (int) Math.round(this.value * maxTicks);
            return (raw / 10) * 10;
        }

        @Override
        protected void updateMessage() {
            double seconds = getSnappedTicks() / 20.0;
            setMessage(Text.literal(String.format("%s: %.1fs", label, seconds)));
        }

        @Override
        protected void applyValue() {
            onChange.accept(getSnappedTicks());
        }
    }

    private static class IntSlider extends SliderWidget {
        private final String label;
        private final int maxVal;
        private final IntConsumer onChange;

        IntSlider(int x, int y, int width, int height, String label, int currentVal, int maxVal, IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), Math.max(0.0, Math.min(1.0, (double) currentVal / maxVal)));
            this.label = label;
            this.maxVal = maxVal;
            this.onChange = onChange;
            updateMessage();
        }

        private int getSnapped() {
            return (int) Math.round(this.value * maxVal);
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label + ": " + getSnapped()));
        }

        @Override
        protected void applyValue() {
            onChange.accept(getSnapped());
        }
    }

    private static class FloatSlider extends SliderWidget {
        private final String label;
        private final float maxVal;
        private final float step;
        private final DoubleConsumer onChange;

        FloatSlider(int x, int y, int width, int height, String label, float currentVal, float maxVal, float step, DoubleConsumer onChange) {
            super(x, y, width, height, Text.empty(), Math.max(0.0, Math.min(1.0, currentVal / maxVal)));
            this.label = label;
            this.maxVal = maxVal;
            this.step = step;
            this.onChange = onChange;
            updateMessage();
        }

        private double getSnapped() {
            double raw = this.value * maxVal;
            return Math.round(raw / step) * step;
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(String.format("%s: %.1f", label, getSnapped())));
        }

        @Override
        protected void applyValue() {
            onChange.accept(getSnapped());
        }
    }
}
