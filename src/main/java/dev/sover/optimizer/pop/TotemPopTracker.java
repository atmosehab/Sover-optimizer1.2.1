package dev.sover.optimizer.pop;

import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.hud.HudManager;
import dev.sover.optimizer.hud.PopHud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks totem pops only when YOU caused them (recent attack on that player).
 * Nearby pops from other fights are ignored.
 */
public final class TotemPopTracker {
    /** How long after you hit someone a totem pop still counts as yours. */
    private static final long ATTRIBUTION_MS = 8000L;

    private static final Map<UUID, Integer> totals = new LinkedHashMap<>();
    private static final Map<UUID, String> names = new LinkedHashMap<>();
    private static final Map<UUID, Long> lastPopMs = new LinkedHashMap<>();

    /** Players you recently damaged (uuid → last hit time). */
    private static final Map<UUID, Long> recentHits = new LinkedHashMap<>();

    private TotemPopTracker() {}

    /** Call when the local player attacks an entity. */
    public static void onAttackedEntity(Entity target) {
        if (!(target instanceof Player p)) return;
        if (target instanceof net.minecraft.client.player.LocalPlayer) return;
        UUID id = p.getUUID();
        recentHits.put(id, System.currentTimeMillis());
        names.put(id, p.getName().getString());
        // prune old hit entries
        long now = System.currentTimeMillis();
        recentHits.entrySet().removeIf(e -> now - e.getValue() > ATTRIBUTION_MS * 2);
    }

    /**
     * Call on entity event 35 (totem activation).
     * Only counts if we hit this player within {@link #ATTRIBUTION_MS}.
     */
    public static void onTotemPop(Entity entity) {
        if (!(entity instanceof Player p)) return;
        if (entity instanceof net.minecraft.client.player.LocalPlayer) return;

        UUID id = p.getUUID();
        long now = System.currentTimeMillis();
        Long hitAt = recentHits.get(id);
        if (hitAt == null || now - hitAt > ATTRIBUTION_MS) {
            // Not attributed to us — ignore
            return;
        }

        names.put(id, p.getName().getString());
        totals.merge(id, 1, Integer::sum);
        lastPopMs.put(id, now);
        publish();
    }

    private static int pruneTimer;

    /** Client tick: only housekeeping (the HUD expires its own entries). */
    public static void tick() {
        if (++pruneTimer < 200) return;
        pruneTimer = 0;
        long now = System.currentTimeMillis();
        long keep = Math.max(60_000L, SoverConfig.get().popHud.entryTimeMs * 2L);
        lastPopMs.entrySet().removeIf(e -> now - e.getValue() > keep);
        recentHits.entrySet().removeIf(e -> now - e.getValue() > ATTRIBUTION_MS * 2);
        names.keySet().removeIf(id -> !lastPopMs.containsKey(id) && !recentHits.containsKey(id));
        totals.keySet().removeIf(id -> !lastPopMs.containsKey(id) && !recentHits.containsKey(id));
    }

    private static void publish() {
        var c = SoverConfig.get().popHud;
        if (c == null) return;
        long now = System.currentTimeMillis();
        List<PopHud.Entry> list = new ArrayList<>();
        List<Map.Entry<UUID, Long>> ordered = new ArrayList<>(lastPopMs.entrySet());
        ordered.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        for (var e : ordered) {
            if (now - e.getValue() > c.entryTimeMs) continue;
            UUID id = e.getKey();
            list.add(new PopHud.Entry(
                    names.getOrDefault(id, "?"),
                    totals.getOrDefault(id, 0),
                    e.getValue() + c.entryTimeMs));
            if (list.size() >= c.maxEntries) break;
        }
        HudManager.POP.setEntries(list);
    }

    public static void clear() {
        totals.clear();
        names.clear();
        lastPopMs.clear();
        recentHits.clear();
        publish();
    }
}
