package dev.sover.optimizer.hitbox;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sover.optimizer.config.SoverConfig;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.lang.reflect.Method;

/**
 * Draws configurable entity hitboxes (first-person camera).
 * <p>
 * The outline is built from 12 thin filled boxes drawn with the plain POSITION_COLOR "debug filled box"
 * render type, so it does not depend on the line pipeline / line-width vertex element, which changed
 * between Minecraft versions. Only entities within {@link #MAX_DIST} blocks are drawn.
 * <p>
 * Fabric's {@code WorldRenderContext} renamed its pose-stack accessor ({@code matrixStack()} to
 * {@code matrices()}), so it is looked up by name once. Any runtime failure disables the feature and
 * logs once instead of crashing the game.
 */
public final class HitboxRenderer {
    private static final double MAX_DIST = 64.0;
    private static final double MAX_DIST_SQ = MAX_DIST * MAX_DIST;

    private static Method poseAccessor;
    private static Method consumerAccessor;
    private static boolean resolved;
    private static boolean failed;

    private HitboxRenderer() {}

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(HitboxRenderer::render);
    }

    private static void resolve() {
        resolved = true;
        for (String n : new String[]{"matrices", "matrixStack"}) {
            try {
                poseAccessor = WorldRenderContext.class.getMethod(n);
                break;
            } catch (ReflectiveOperationException ignored) {}
        }
        try {
            consumerAccessor = WorldRenderContext.class.getMethod("consumers");
        } catch (ReflectiveOperationException ignored) {}
        if (poseAccessor == null || consumerAccessor == null) {
            failed = true;
            SoverConfig.LOG.warn("Hitbox renderer disabled: WorldRenderContext has no usable matrix/consumer accessor");
        }
    }

    private static void render(WorldRenderContext ctx) {
        var cfg = SoverConfig.get().hitbox;
        if (!cfg.enabled || failed) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Entity camEntity = mc.getCameraEntity();
        if (camEntity == null || !mc.options.getCameraType().isFirstPerson()) return;

        try {
            if (!resolved) resolve();
            if (failed) return;
            PoseStack pose = (PoseStack) poseAccessor.invoke(ctx);
            MultiBufferSource consumers = (MultiBufferSource) consumerAccessor.invoke(ctx);
            if (pose == null || consumers == null) return;

            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 cam = camEntity.getEyePosition(partial);
            float r = cfg.red, g = cfg.green, b = cfg.blue, a = cfg.alpha;
            double t = Math.max(0.5f, cfg.lineWidth) * 0.008; // half-thickness of an edge, in blocks

            VertexConsumer vc = consumers.getBuffer(RenderType.debugFilledBox());
            pose.pushPose();
            pose.translate(-cam.x, -cam.y, -cam.z);
            Matrix4f m = pose.last().pose();

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == camEntity || e == mc.player) continue;
                if (cfg.playersOnly && !(e instanceof Player)) continue;
                if (e.isInvisible() && !(e instanceof Player)) continue;
                if (e.distanceToSqr(camEntity) > MAX_DIST_SQ) continue;

                AABB box = e.getBoundingBox();
                Vec3 p = e.getPosition(partial);          // smooth the box the same way the model is smoothed
                double dx = p.x - e.getX(), dy = p.y - e.getY(), dz = p.z - e.getZ();
                outline(vc, m,
                        (float) (box.minX + dx), (float) (box.minY + dy), (float) (box.minZ + dz),
                        (float) (box.maxX + dx), (float) (box.maxY + dy), (float) (box.maxZ + dz),
                        (float) t, r, g, b, a);
            }
            pose.popPose();
        } catch (Throwable ex) {
            failed = true;
            SoverConfig.LOG.warn("Hitbox renderer disabled after an error", ex);
        }
    }

    /** 12 thin boxes along the edges of the given box. */
    private static void outline(VertexConsumer vc, Matrix4f m,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float t, float r, float g, float b, float a) {
        // 4 edges along X
        bar(vc, m, x0, y0 - t, z0 - t, x1, y0 + t, z0 + t, r, g, b, a);
        bar(vc, m, x0, y1 - t, z0 - t, x1, y1 + t, z0 + t, r, g, b, a);
        bar(vc, m, x0, y0 - t, z1 - t, x1, y0 + t, z1 + t, r, g, b, a);
        bar(vc, m, x0, y1 - t, z1 - t, x1, y1 + t, z1 + t, r, g, b, a);
        // 4 edges along Y
        bar(vc, m, x0 - t, y0, z0 - t, x0 + t, y1, z0 + t, r, g, b, a);
        bar(vc, m, x1 - t, y0, z0 - t, x1 + t, y1, z0 + t, r, g, b, a);
        bar(vc, m, x0 - t, y0, z1 - t, x0 + t, y1, z1 + t, r, g, b, a);
        bar(vc, m, x1 - t, y0, z1 - t, x1 + t, y1, z1 + t, r, g, b, a);
        // 4 edges along Z
        bar(vc, m, x0 - t, y0 - t, z0, x0 + t, y0 + t, z1, r, g, b, a);
        bar(vc, m, x1 - t, y0 - t, z0, x1 + t, y0 + t, z1, r, g, b, a);
        bar(vc, m, x0 - t, y1 - t, z0, x0 + t, y1 + t, z1, r, g, b, a);
        bar(vc, m, x1 - t, y1 - t, z0, x1 + t, y1 + t, z1, r, g, b, a);
    }

    /** A solid axis-aligned box as 6 quads. */
    private static void bar(VertexConsumer vc, Matrix4f m,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float r, float g, float b, float a) {
        quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a); // bottom
        quad(vc, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a); // top
        quad(vc, m, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r, g, b, a); // north
        quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a); // south
        quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a); // west
        quad(vc, m, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r, g, b, a); // east
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float r, float g, float b, float a) {
        vc.addVertex(m, ax, ay, az).setColor(r, g, b, a);
        vc.addVertex(m, bx, by, bz).setColor(r, g, b, a);
        vc.addVertex(m, cx, cy, cz).setColor(r, g, b, a);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, b, a);
    }
}
