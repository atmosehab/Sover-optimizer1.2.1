package dev.sover.optimizer.hitbox;

import dev.sover.optimizer.config.SoverConfig;

public final class HitboxRenderer {
    private HitboxRenderer() {}

    public static void init() {
        SoverConfig.LOG.warn("Hitbox renderer is temporarily disabled during 1.21.11 build.");
    }
}
