package dev.sover.optimizer.itemscale;

import dev.sover.optimizer.config.SoverConfig;
import net.minecraft.world.item.ItemStack;

/**
 * Computes the world-render scale for dropped items.
 * Original logic written for Sover Optimizer (not derived from other mods' source).
 */
public final class ItemScaler {
    private ItemScaler() {}

    public static float baseScale(ItemStack stack) {
        SoverConfig.ItemScaleSettings c = SoverConfig.get().itemScale;
        if (!c.enabled || stack == null || stack.isEmpty()) {
            return 1.0f;
        }
        return safe(c.generalScale, c);
    }

    /** Final scale applied at render time (includes optional distance factor). */
    public static float renderScale(float base, double distanceSq) {
        SoverConfig.ItemScaleSettings c = SoverConfig.get().itemScale;
        if (!c.enabled) {
            return 1.0f;
        }
        float scale = base;
        if (c.distanceScale > 0.0f) {
            double dist = Math.sqrt(Math.max(0.0, distanceSq));
            scale *= (float) (1.0 + c.distanceScale * dist);
        }
        return safe(scale, c);
    }

    private static float safe(float scale, SoverConfig.ItemScaleSettings c) {
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            return 1.0f;
        }
        return SoverConfig.clamp(scale, c.minScale, c.maxScale);
    }
}
