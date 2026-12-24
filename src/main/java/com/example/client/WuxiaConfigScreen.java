package com.example.client;

import com.example.config.WuxiaConfig;
import com.example.network.WuxiaConfigPayload;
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

    public WuxiaConfigScreen(Screen parent) {
        super(Text.literal("Wuxia Cultivation Config"));
        this.parent = parent;
        WuxiaConfig cfg = WuxiaConfig.get();
        this.palmTicks = cfg.palmCooldownTicks;
        this.senseTicks = cfg.senseCooldownTicks;
        this.durationTicks = cfg.senseDurationTicks;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 4;

        addDrawableChild(new TickSlider(cx - 110, y, 220, 20, "Palm Strike Cooldown", palmTicks, 600, val -> palmTicks = val));
        addDrawableChild(new TickSlider(cx - 110, y + 28, 220, 20, "Divine Sense Cooldown", senseTicks, 1200, val -> senseTicks = val));
        addDrawableChild(new TickSlider(cx - 110, y + 56, 220, 20, "Divine Sense Duration", durationTicks, 600, val -> durationTicks = Math.max(20, val)));

        addDrawableChild(ButtonWidget.builder(Text.literal("Reset Defaults"), btn -> {
            palmTicks = 20;
            senseTicks = 200;
            durationTicks = 120;
            clearAndInit();
        }).dimensions(cx - 110, y + 92, 106, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Save & Apply"), btn -> {
            WuxiaConfig cfg = WuxiaConfig.get();
            cfg.palmCooldownTicks = palmTicks;
            cfg.senseCooldownTicks = senseTicks;
            cfg.senseDurationTicks = durationTicks;
            cfg.save();

            if (client != null && client.getNetworkHandler() != null) {
                ClientPlayNetworking.send(new WuxiaConfigPayload(palmTicks, senseTicks, durationTicks));
            }
            close();
        }).dimensions(cx + 4, y + 92, 106, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 4 - 24, 0x38BDF8);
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
        private final java.util.function.IntConsumer onChange;

        TickSlider(int x, int y, int width, int height, String label, int currentTicks, int maxTicks, java.util.function.IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), (double) currentTicks / maxTicks);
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
}
