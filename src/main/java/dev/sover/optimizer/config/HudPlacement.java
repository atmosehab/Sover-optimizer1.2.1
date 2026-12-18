package dev.sover.optimizer.config;

/**
 * Where a HUD sits on screen. x/y are 0..1 fractions of the *free* space
 * (screen size minus HUD size), so a HUD can never leave the screen and
 * positions survive resolution / GUI-scale changes.
 */
public final class HudPlacement {
    public float x;
    public float y;
    public float scale = 1.0f;

    public HudPlacement() {}

    public HudPlacement(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void reset(float defX, float defY) {
        this.x = defX;
        this.y = defY;
        this.scale = 1.0f;
    }
}
