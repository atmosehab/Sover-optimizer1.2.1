package dev.sover.optimizer.hitbox;

import dev.sover.optimizer.config.SoverConfig;

/**
 * Draws configurable entity hitboxes (first-person camera).
 * Temporarily disabled WorldRenderEvents registration for 1.21.11 build compatibility.
 */
public final class HitboxRenderer {
    private HitboxRenderer() {}

    public static void init() {
        SoverConfig.LOG.warn("Hitbox renderer is temporarily disabled during 1.21.11 build.");
    }
}
        vc.addVertex(m, cx, cy, cz).setColor(r, g, b, a);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, b, a);
    }
}
