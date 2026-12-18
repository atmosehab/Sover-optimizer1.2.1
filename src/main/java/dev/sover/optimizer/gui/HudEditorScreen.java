package dev.sover.optimizer.gui;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.config.HudPlacement;
import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.hud.HudManager;
import dev.sover.optimizer.hud.MovableHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Drag-and-drop HUD editor.
 *  - drag a HUD to move it            - mouse wheel over a HUD to scale it
 *  - arrow keys nudge the selection (Shift = 10 px)
 *  - "Reset" restores default positions/scales
 */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private final MovableHud[] huds = HudManager.ALL;
    private MovableHud selected, dragging;
    private int grabDX, grabDY;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("HUD Editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        HudManager.editorOpen = true;
        int cx = width / 2;
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> SoverConfig.get().resetPlacements())
                .bounds(cx - 105, height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx + 5, height - 28, 100, 20).build());
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        for (MovableHud h : huds) {
            h.render(g, true);
            int color = h == selected ? 0xFFD4A537 : h.isEnabled() ? 0x99FFFFFF : 0x99FF5555;
            Draw.border(g, h.x() - 1, h.y() - 1, h.x() + h.width() + 1, h.y() + h.height() + 1, color);
            String label = h.displayName() + (h.isEnabled() ? "" : " (off)");
            Draw.text(g, font, label, h.x(), Math.max(0, h.y() - 11), color, true);
        }
        Draw.centeredText(g, font, "Drag to move  |  Scroll to scale  |  Arrows to nudge (Shift = 10px)", width / 2, 8, 0xFFFFFFFF);
        if (selected != null) {
            HudPlacement p = selectedPlacement();
            Draw.centeredText(g, font, "X " + selected.x() + "   Y " + selected.y() + "   Scale " + p.scale,
                    width / 2, height - 42, 0xFFD4A537);
        }
    }

    private HudPlacement selectedPlacement() {
        SoverConfig c = SoverConfig.get();
        if (selected == HudManager.INVENTORY) return c.inventoryHud.placement;
        if (selected == HudManager.INFO) return c.infoHud.placement;
        if (selected == HudManager.TOTEM) return c.totemHud.placement;
        if (selected == HudManager.POP) return c.popHud.placement;
        if (selected == HudManager.EQUIPMENT) return c.equipmentHud.placement;
        return c.infoHud.placement;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.button() == 0) {
            for (int i = huds.length - 1; i >= 0; i--) {
                MovableHud h = huds[i];
                if (h.contains(event.x(), event.y())) {
                    selected = dragging = h;
                    grabDX = (int) event.x() - h.x();
                    grabDY = (int) event.y() - h.y();
                    return true;
                }
            }
            selected = null;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null && event.button() == 0) {
            dragging.moveToPixels((int) event.x() - grabDX, (int) event.y() - grabDY);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        MovableHud target = null;
        for (MovableHud h : huds) if (h.contains(mx, my)) target = h;
        if (target == null) target = selected;
        if (target != null && scrollY != 0) {
            target.adjustScale(scrollY > 0 ? 0.1f : -0.1f);
            selected = target;
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (selected != null) {
            int step = (event.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0 ? 10 : 1;
            switch (event.key()) {
                case GLFW.GLFW_KEY_LEFT -> { selected.nudge(-step, 0); return true; }
                case GLFW.GLFW_KEY_RIGHT -> { selected.nudge(step, 0); return true; }
                case GLFW.GLFW_KEY_UP -> { selected.nudge(0, -step); return true; }
                case GLFW.GLFW_KEY_DOWN -> { selected.nudge(0, step); return true; }
                default -> {}
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        HudManager.editorOpen = false;
        SoverConfig.touch();
        SoverConfig.save();
    }

    @Override
    public void onClose() {
        Draw.openScreen(parent);
    }
}
