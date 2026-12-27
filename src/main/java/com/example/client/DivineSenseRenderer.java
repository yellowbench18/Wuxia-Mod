package com.example.sense.client;

import com.example.client.WuxiaClient;
import com.example.sense.client.DivineSenseScanner.BlockHit;
import com.example.sense.client.DivineSenseScanner.BlockKind;
import com.example.sense.client.DivineSenseScanner.EntityHit;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class DivineSenseRenderer {
    private static final double CENTER_PIP_HALF_EXTENT = 0.14;
    private static boolean enabled = false;

    private DivineSenseRenderer() {}

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void register(DivineSenseScanner scanner) {
        WorldRenderEvents.LAST.register(ctx -> render(ctx, scanner));
    }

    private static void render(WorldRenderContext ctx, DivineSenseScanner scanner) {
        if (!enabled || ctx.world() == null || ctx.matrixStack() == null) {
            return;
        }
        DivineSenseScanner.ScanSnapshot snapshot = scanner.latest();
        boolean serverSenseActive = WuxiaClient.hasActiveServerSense();
        if ((serverSenseActive || snapshot.blocks().isEmpty()) && snapshot.entities().isEmpty()) {
            return;
        }

        float tickDelta = ctx.tickCounter().getTickDelta(true);
        Vec3d cam = ctx.camera().getPos();
        MatrixStack matrices = ctx.matrixStack();
        float pulse = 0.65f + 0.35f * MathHelper.sin((ctx.world().getTime() + tickDelta) * 0.12f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        try {
            matrices.push();
            matrices.translate(-cam.x, -cam.y, -cam.z);
            Matrix4f matrix = matrices.peek().getPositionMatrix();

            Tessellator tessellator = Tessellator.getInstance();

            // 1. Translucent block faces (skipped while server scan is active to avoid double-drawing)
            if (!serverSenseActive && !snapshot.blocks().isEmpty()) {
                BufferBuilder quads = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
                for (BlockHit hit : snapshot.blocks()) {
                    Rgba color = blockColor(hit.kind(), 0.22f);
                    Box box = new Box(hit.pos()).expand(0.002);
                    putBoxFaces(quads, matrix, box, color.r, color.g, color.b, color.a);
                }
                BuiltBuffer builtQuads = quads.endNullable();
                if (builtQuads != null) {
                    BufferRenderer.drawWithGlobalProgram(builtQuads);
                }
            }

            // 2. Block edges, center pips, and entity/raid outlines
            RenderSystem.lineWidth(1.5f);
            BufferBuilder lines = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
            if (!serverSenseActive) {
                for (BlockHit hit : snapshot.blocks()) {
                    Rgba color = blockColor(hit.kind(), 0.85f);
                    Box box = new Box(hit.pos()).expand(0.002);
                    putBoxEdges(lines, matrix, box, color.r, color.g, color.b, color.a);

                    double cx = hit.pos().getX() + 0.5;
                    double cy = hit.pos().getY() + 0.5;
                    double cz = hit.pos().getZ() + 0.5;
                    Box pip = new Box(
                            cx - CENTER_PIP_HALF_EXTENT, cy - CENTER_PIP_HALF_EXTENT, cz - CENTER_PIP_HALF_EXTENT,
                            cx + CENTER_PIP_HALF_EXTENT, cy + CENTER_PIP_HALF_EXTENT, cz + CENTER_PIP_HALF_EXTENT
                    );
                    putBoxEdges(lines, matrix, pip, color.r, color.g, color.b, 1.0f);
                }
            }

            for (EntityHit hit : snapshot.entities()) {
                Entity e = hit.entity();
                double lerpX = MathHelper.lerp(tickDelta, e.prevX, e.getX());
                double lerpY = MathHelper.lerp(tickDelta, e.prevY, e.getY());
                double lerpZ = MathHelper.lerp(tickDelta, e.prevZ, e.getZ());
                Box base = e.getBoundingBox()
                        .offset(lerpX - e.getX(), lerpY - e.getY(), lerpZ - e.getZ())
                        .expand(0.08);

                Rgba color = hit.isRaider()
                        ? new Rgba(1.0f, 0.22f, 0.22f, 0.95f * pulse)
                        : hit.isSelected()
                                ? new Rgba(0.25f, 0.95f, 1.0f, 0.9f)
                                : new Rgba(0.95f, 0.82f, 0.35f, 0.7f);
                putBoxEdges(lines, matrix, base, color.r, color.g, color.b, color.a);
            }
            BuiltBuffer builtLines = lines.endNullable();
            if (builtLines != null) {
                BufferRenderer.drawWithGlobalProgram(builtLines);
            }

            matrices.pop();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }

    private record Rgba(float r, float g, float b, float a) {}

    private static Rgba blockColor(BlockKind kind, float alpha) {
        return switch (kind) {
            case LAVA -> new Rgba(1.0f, 0.32f, 0.05f, alpha);
            case SELECTED -> new Rgba(0.2f, 0.95f, 0.95f, alpha);
            case ORE -> new Rgba(0.35f, 0.9f, 0.45f, alpha);
            case CONTAINER_OR_SPAWNER -> new Rgba(1.0f, 0.82f, 0.2f, alpha);
        };
    }

    private static void putBoxFaces(BufferBuilder buf, Matrix4f m, Box b, float r, float g, float bCol, float a) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;

        quad(buf, m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, bCol, a);
        quad(buf, m, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, r, g, bCol, a);
        quad(buf, m, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, bCol, a);
        quad(buf, m, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, bCol, a);
        quad(buf, m, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, bCol, a);
        quad(buf, m, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, bCol, a);
    }

    private static void quad(
            BufferBuilder buf, Matrix4f m,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float r, float g, float b, float a) {
        buf.vertex(m, x1, y1, z1).color(r, g, b, a);
        buf.vertex(m, x2, y2, z2).color(r, g, b, a);
        buf.vertex(m, x3, y3, z3).color(r, g, b, a);
        buf.vertex(m, x4, y4, z4).color(r, g, b, a);
    }

    private static void putBoxEdges(BufferBuilder buf, Matrix4f m, Box b, float r, float g, float bCol, float a) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;

        line(buf, m, x1, y1, z1, x2, y1, z1, r, g, bCol, a);
        line(buf, m, x2, y1, z1, x2, y1, z2, r, g, bCol, a);
        line(buf, m, x2, y1, z2, x1, y1, z2, r, g, bCol, a);
        line(buf, m, x1, y1, z2, x1, y1, z1, r, g, bCol, a);

        line(buf, m, x1, y2, z1, x2, y2, z1, r, g, bCol, a);
        line(buf, m, x2, y2, z1, x2, y2, z2, r, g, bCol, a);
        line(buf, m, x2, y2, z2, x1, y2, z2, r, g, bCol, a);
        line(buf, m, x1, y2, z2, x1, y2, z1, r, g, bCol, a);

        line(buf, m, x1, y1, z1, x1, y2, z1, r, g, bCol, a);
        line(buf, m, x2, y1, z1, x2, y2, z1, r, g, bCol, a);
        line(buf, m, x2, y1, z2, x2, y2, z2, r, g, bCol, a);
        line(buf, m, x1, y1, z2, x1, y2, z2, r, g, bCol, a);
    }

    private static void line(
            BufferBuilder buf, Matrix4f m,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float r, float g, float b, float a) {
        buf.vertex(m, x1, y1, z1).color(r, g, b, a);
        buf.vertex(m, x2, y2, z2).color(r, g, b, a);
    }
}
