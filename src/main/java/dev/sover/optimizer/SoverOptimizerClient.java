package dev.sover.optimizer;

import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.hitbox.HitboxRenderer;
import dev.sover.optimizer.hud.HudManager;
import dev.sover.optimizer.sorting.SortingButtons;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class SoverOptimizerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SoverConfig.load();
        HudManager.init();
        SortingButtons.init();
        HitboxRenderer.init();
        ClientTickEvents.END_CLIENT_TICK.register(HudManager::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> SoverConfig.save());
        SoverConfig.LOG.info("Sover Optimizer by Djer_ loaded");
    }
}
