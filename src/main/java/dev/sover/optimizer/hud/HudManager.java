package dev.sover.optimizer.hud;

import dev.sover.optimizer.network.PingTracker;
import dev.sover.optimizer.pop.TotemPopTracker;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;

/** Owns every movable HUD and drives tick + render on the client thread only. */
public final class HudManager {
    public static final String MOD_ID = "sover_optimizer";
    public static final InventoryHud INVENTORY = new InventoryHud();
    public static final InfoHud INFO = new InfoHud();
    public static final TotemHud TOTEM = new TotemHud();
    public static final PopHud POP = new PopHud();
    public static final EquipmentHud EQUIPMENT = new EquipmentHud();

    public static final MovableHud[] ALL = {INVENTORY, EQUIPMENT, TOTEM, POP, INFO};

    public static boolean editorOpen;

    private HudManager() {}

    public static void init() {
        attach("inventory", INVENTORY);
        attach("equipment", EQUIPMENT);
        attach("totem", TOTEM);
        attach("pop", POP);
        attach("info", INFO);
    }

    private static void attach(String path, MovableHud hud) {
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                VanillaHudElements.CHAT.withPath(MOD_ID + "_" + path),
                (g, dt) -> {
                    if (editorOpen) return;
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.options.hideGui) return;
                    if (hud.isEnabled()) hud.render(g, false);
                });
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null) return;
        PingTracker.tick(mc);
        TotemPopTracker.tick();
        INVENTORY.tick(mc);
        INFO.tick(mc);
        TOTEM.tick(mc);
        POP.tick(mc);
        EQUIPMENT.tick(mc);
    }
}
