package dev.sover.optimizer.hud;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.compat.FpsSource;
import dev.sover.optimizer.config.HudPlacement;
import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.config.SoverConfig.InfoSettings;
import dev.sover.optimizer.config.SoverConfig.Orientation;
import dev.sover.optimizer.network.PingTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * FPS + ping readout. Values are sampled on the client tick; the strings, widths and colours are rebuilt
 * only when a value (or the config) changes, so render() just blits cached text.
 */
public final class InfoHud extends MovableHud {
    private static final int PAD = 3, GAP = 8, LINE = 10;

    private final String[] seg = new String[2];
    private final int[] segW = new int[2], segX = new int[2], segY = new int[2], segColor = new int[2];
    private int segCount;
    private int lastFps = Integer.MIN_VALUE, lastPing = Integer.MIN_VALUE, lastRev = -1;
    private int bgColor;

    @Override protected HudPlacement placement() { return SoverConfig.get().infoHud.placement; }
    @Override public boolean isEnabled() { return SoverConfig.get().infoHud.enabled; }
    @Override public String displayName() { return "Ping/FPS HUD"; }

    public void tick(Minecraft mc) {
        int fps = FpsSource.get(mc);
        int ping = PingTracker.pingMs();
        int rev = SoverConfig.revision();
        if (fps == lastFps && ping == lastPing && rev == lastRev) return;
        lastFps = fps; lastPing = ping; lastRev = rev;
        rebuild(mc.font, fps, ping);
    }

    private void rebuild(Font font, int fps, int ping) {
        InfoSettings c = SoverConfig.get().infoHud;
        bgColor = ((int) (c.backgroundOpacity * 255f) << 24);
        segCount = 0;
        if (c.showFps) {
            seg[segCount] = fps + " FPS";
            segColor[segCount] = c.colorByValue ? (fps >= 60 ? 0xFF55FF55 : fps >= 30 ? 0xFFFFFF55 : 0xFFFF5555) : 0xFFFFFFFF;
            segCount++;
        }
        if (c.showPing) {
            seg[segCount] = ping < 0 ? "-- ms" : ping + " ms";
            segColor[segCount] = !c.colorByValue ? 0xFFFFFFFF
                    : ping < 0 ? 0xFFAAAAAA : ping < 80 ? 0xFF55FF55 : ping < 150 ? 0xFFFFFF55 : ping < 250 ? 0xFFFFAA00 : 0xFFFF5555;
            segCount++;
        }
        boolean horizontal = c.orientation == Orientation.HORIZONTAL;
        int x = PAD, y = PAD, w = 0, h = 0;
        for (int i = 0; i < segCount; i++) {
            segW[i] = font.width(seg[i]);
            segX[i] = x; segY[i] = y;
            if (horizontal) { x += segW[i] + GAP; w = x - GAP; h = 9; }
            else { y += LINE; w = Math.max(w, segW[i]); h = y - PAD - (LINE - 9); }
        }
        contentW = segCount == 0 ? 28 : w + PAD * 2;
        contentH = segCount == 0 ? 15 : h + PAD * 2;
    }

    @Override
    protected void renderContent(GuiGraphics g, boolean preview) {
        InfoSettings c = SoverConfig.get().infoHud;
        if (!preview && !c.enabled) return;
        if (c.background) Draw.fill(g, 0, 0, contentW, contentH, bgColor);
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < segCount; i++) {
            Draw.text(g, font, seg[i], segX[i], segY[i], segColor[i], c.textShadow);
        }
    }
}
