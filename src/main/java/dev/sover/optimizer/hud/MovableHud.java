package dev.sover.optimizer.hud;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.config.HudPlacement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Base for a positionable HUD. Screen position/size are cached and only recomputed when the screen size,
 * the placement, or the content size changes, so render() does no layout work per frame.
 */
public abstract class MovableHud {
    /** Unscaled content size; subclasses set these when their layout is rebuilt. */
    protected int contentW = 20, contentH = 12;

    private int cScreenW = -1, cScreenH = -1, cContentW = -1, cContentH = -1;
    private float cX = -1, cY = -1, cScale = -1;
    private int px, py, sw = 1, sh = 1;

    protected abstract HudPlacement placement();
    public abstract boolean isEnabled();
    public abstract String displayName();
    protected abstract void renderContent(GuiGraphics g, boolean preview);

    private void layoutIfNeeded() {
        var win = Minecraft.getInstance().getWindow();
        int scrW = win.getGuiScaledWidth(), scrH = win.getGuiScaledHeight();
        HudPlacement p = placement();
        if (scrW == cScreenW && scrH == cScreenH && contentW == cContentW && contentH == cContentH
                && p.x == cX && p.y == cY && p.scale == cScale) return;
        cScreenW = scrW; cScreenH = scrH; cContentW = contentW; cContentH = contentH;
        cX = p.x; cY = p.y; cScale = p.scale;
        sw = Math.max(1, Math.round(contentW * p.scale));
        sh = Math.max(1, Math.round(contentH * p.scale));
        px = Math.round(p.x * Math.max(0, scrW - sw));
        py = Math.round(p.y * Math.max(0, scrH - sh));
    }

    public final int x() { layoutIfNeeded(); return px; }
    public final int y() { layoutIfNeeded(); return py; }
    public final int width() { layoutIfNeeded(); return sw; }
    public final int height() { layoutIfNeeded(); return sh; }

    public final boolean contains(double mx, double my) {
        layoutIfNeeded();
        return mx >= px && mx < px + sw && my >= py && my < py + sh;
    }

    /** Move so the top-left lands on this pixel (clamped to the screen). */
    public final void moveToPixels(int nx, int ny) {
        layoutIfNeeded();
        var win = Minecraft.getInstance().getWindow();
        int freeW = win.getGuiScaledWidth() - sw, freeH = win.getGuiScaledHeight() - sh;
        HudPlacement p = placement();
        p.x = freeW <= 0 ? 0f : Math.max(0f, Math.min(1f, nx / (float) freeW));
        p.y = freeH <= 0 ? 0f : Math.max(0f, Math.min(1f, ny / (float) freeH));
    }

    public final void nudge(int dx, int dy) { moveToPixels(x() + dx, y() + dy); }

    /** Change scale while keeping the top-left corner where it is. */
    public final void adjustScale(float delta) {
        int ox = x(), oy = y();
        HudPlacement p = placement();
        p.scale = Math.max(0.5f, Math.min(4f, Math.round((p.scale + delta) * 10f) / 10f));
        moveToPixels(ox, oy);
    }

    public final void render(GuiGraphics g, boolean preview) {
        layoutIfNeeded();
        Draw.pushScaled(g, px, py, placement().scale);
        renderContent(g, preview);
        Draw.pop(g);
    }
}
