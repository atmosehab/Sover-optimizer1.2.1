package dev.sover.optimizer.compat;

import net.minecraft.client.Minecraft;

/**
 * FPS taken from the real frame loop: {@link dev.sover.optimizer.mixin.MinecraftMixin} calls
 * {@link #onFrame()} once per rendered frame (an int increment, no allocation) and we publish the
 * count every second - the exact scheme vanilla uses for its F3 counter.
 * If that hook is ever unavailable, we fall back to smoothing the real frame delta.
 */
public final class FpsSource {
    private FpsSource() {}

    private static int frames;
    private static long windowStart = System.nanoTime();
    private static int published = -1;
    private static float emaFps = 60f;

    public static void onFrame() {
        frames++;
        long now = System.nanoTime();
        if (now - windowStart >= 1_000_000_000L) {
            published = frames;
            frames = 0;
            windowStart = now;
        }
    }

    /** Called from the client tick (20 Hz), never from a render loop. */
    public static int get(Minecraft mc) {
        if (published >= 0) return published;
        float dt = mc.getDeltaTracker().getRealtimeDeltaTicks();
        if (dt > 0f) emaFps += (20f / dt - emaFps) * 0.05f;
        return Math.round(emaFps);
    }
}
