package dev.sover.optimizer.hud;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.config.HudPlacement;
import dev.sover.optimizer.config.SoverConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shows recent totem pops attributed to you (name + total pops on that player).
 * Fed by {@link dev.sover.optimizer.pop.TotemPopTracker}.
 */
public final class PopHud extends MovableHud {
    private static final int LINE = 11, PAD = 3;

    public static final class Entry {
        public final String name;
        public final int pops;
        public final long untilMs;
        public Entry(String name, int pops, long untilMs) {
            this.name = name; this.pops = pops; this.untilMs = untilMs;
        }
    }

    private final List<Entry> visible = new ArrayList<>();
    private final String[] lines = new String[20];
    private final int[] lineW = new int[20];
    private int lineCount;
    private int bgColor;
    private long lastBuild;

    @Override protected HudPlacement placement() { return SoverConfig.get().popHud.placement; }
    @Override public boolean isEnabled() { return SoverConfig.get().popHud.enabled; }
    @Override public String displayName() { return "Pop HUD"; }

    public void setEntries(List<Entry> entries) {
        visible.clear();
        visible.addAll(entries);
        lastBuild = 0; // force rebuild
    }

    public void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        var c = SoverConfig.get().popHud;
        if (now - lastBuild < 100 && lastBuild != 0) return;
        lastBuild = now;
        bgColor = ((int) (c.backgroundOpacity * 255f) << 24);
        Font font = mc.font;
        lineCount = 0;
        int maxW = 0;
        for (Entry e : visible) {
            if (e.untilMs < now) continue;
            if (lineCount >= lines.length || lineCount >= c.maxEntries) break;
            String s = e.name + " §c×" + e.pops;
            lines[lineCount] = s;
            lineW[lineCount] = font.width(e.name + " ×" + e.pops);
            maxW = Math.max(maxW, lineW[lineCount]);
            lineCount++;
        }
        contentW = lineCount == 0 ? 40 : maxW + PAD * 2;
        contentH = lineCount == 0 ? 14 : lineCount * LINE + PAD * 2;
    }

    @Override
    protected void renderContent(GuiGraphics g, boolean preview) {
        var c = SoverConfig.get().popHud;
        if (!preview && !c.enabled) return;
        if (lineCount == 0 && !preview) return;
        if (c.background) Draw.fill(g, 0, 0, contentW, contentH, bgColor);
        Font font = Minecraft.getInstance().font;
        if (lineCount == 0) {
            Draw.text(g, font, "Pops", PAD, PAD, 0xFFAAAAAA, true);
            return;
        }
        for (int i = 0; i < lineCount; i++) {
            Draw.text(g, font, lines[i], PAD, PAD + i * LINE, 0xFFFFFFFF, true);
        }
    }
}
