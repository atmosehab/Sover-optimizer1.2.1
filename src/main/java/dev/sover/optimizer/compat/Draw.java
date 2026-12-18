package dev.sover.optimizer.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

/**
 * Thin wrapper around the Minecraft 1.21.11 GUI drawing API (Mojang names).
 * Every call that Mojang tends to rename is isolated here.
 */
public final class Draw {
    private Draw() {}

    public static void fill(GuiGraphics g, int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y2, argb);
    }

    /** 1px outline just inside the rectangle. */
    public static void border(GuiGraphics g, int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y1 + 1, argb);
        g.fill(x1, y2 - 1, x2, y2, argb);
        g.fill(x1, y1 + 1, x1 + 1, y2 - 1, argb);
        g.fill(x2 - 1, y1 + 1, x2, y2 - 1, argb);
    }

    public static void text(GuiGraphics g, Font font, String s, int x, int y, int argb, boolean shadow) {
        g.drawString(font, s, x, y, argb, shadow);
    }

    public static void centeredText(GuiGraphics g, Font font, String s, int cx, int y, int argb) {
        g.drawString(font, s, cx - font.width(s) / 2, y, argb, true);
    }

    public static void item(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
    }

    public static void pushScaled(GuiGraphics g, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
    }

    public static void pop(GuiGraphics g) {
        g.pose().popMatrix();
    }

    public static void openScreen(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }
}
