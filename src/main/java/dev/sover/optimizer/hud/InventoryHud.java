package dev.sover.optimizer.hud;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.config.HudPlacement;
import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.config.SoverConfig.InventorySettings;
import dev.sover.optimizer.config.SoverConfig.Orientation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Inventory overlay with a snapshot cache.
 * <p>
 * tick():   compares each slot with the previous snapshot (count + item + components, no allocation unless
 *           a slot really changed) and recomputes count text / durability bar for changed slots only.
 * layout:   slot positions are rebuilt only when the config revision changes.
 * render(): iterates flat primitive arrays - no scanning of the live inventory, no new objects, no string
 *           formatting. Screen-size changes are handled by MovableHud's cached position.
 */
public final class InventoryHud extends MovableHud {
    private static final int SLOT = 18, PAD = 2, N = 41; // 0-8 hotbar, 9-35 main, 36-39 armor (feet..head), 40 offhand
    private static final int[] ARMOR_HEAD_TO_FEET = {39, 38, 37, 36};
    private static final int OFFHAND = 40;
    private static final int BORDER = 0xFFC9A227, SLOT_BG = 0x55000000;

    // Per-slot cache (index = inventory slot).
    private final ItemStack[] snap = new ItemStack[N];
    private final String[] countText = new String[N];
    private final int[] countW = new int[N];
    private final int[] barW = new int[N];
    private final int[] barColor = new int[N];

    // Layout cache (flat arrays, first slotCount entries valid).
    private final int[] slotIdx = new int[N], slotX = new int[N], slotY = new int[N];
    private int slotCount;
    private int layoutRev = -1;
    private int bgColor;

    @Override protected HudPlacement placement() { return SoverConfig.get().inventoryHud.placement; }
    @Override public boolean isEnabled() { return SoverConfig.get().inventoryHud.enabled; }
    @Override public String displayName() { return "Inventory HUD"; }

    public void tick(Minecraft mc) {
        if (layoutRev != SoverConfig.revision()) rebuildLayout();
        Player p = mc.player;
        if (p == null) return;
        Inventory inv = p.getInventory();
        Font font = mc.font;
        for (int i = 0; i < N; i++) {
            ItemStack cur = inv.getItem(i);
            ItemStack old = snap[i];
            if (old != null && same(old, cur)) continue;
            snap[i] = cur.copy();
            refreshSlot(i, snap[i], font);
        }
    }

    private static boolean same(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) return a.isEmpty() && b.isEmpty();
        return a.getCount() == b.getCount() && ItemStack.isSameItemSameComponents(a, b);
    }

    private void refreshSlot(int i, ItemStack s, Font font) {
        if (s.isEmpty()) {
            countText[i] = null; countW[i] = 0; barW[i] = 0;
            return;
        }
        int c = s.getCount();
        countText[i] = c > 1 ? Integer.toString(c) : null;
        countW[i] = countText[i] == null ? 0 : font.width(countText[i]);
        barW[i] = s.isBarVisible() ? s.getBarWidth() : 0;
        barColor[i] = s.getBarColor();
    }

    private void rebuildLayout() {
        layoutRev = SoverConfig.revision();
        InventorySettings c = SoverConfig.get().inventoryHud;
        bgColor = ((int) (c.backgroundOpacity * 255f) << 24);
        slotCount = 0;
        int cols = 0, rows = 0, row = 0;
        boolean grid = c.showMain || c.showHotbar;

        if (c.showArmor || c.showOffhand) {
            int col = 0;
            if (c.showArmor) for (int idx : ARMOR_HEAD_TO_FEET) add(idx, col++, row);
            if (c.showOffhand) add(OFFHAND, grid ? 8 : col++, row);
            cols = Math.max(cols, grid ? 9 : col);
            row++;
        }
        if (c.showMain) {
            for (int r = 0; r < 3; r++) for (int col = 0; col < 9; col++) add(9 + r * 9 + col, col, row + r);
            row += 3; cols = 9;
        }
        if (c.showHotbar) {
            for (int col = 0; col < 9; col++) add(col, col, row);
            row++; cols = 9;
        }
        rows = row;

        boolean vertical = c.orientation == Orientation.VERTICAL;
        int w = (vertical ? rows : cols), h = (vertical ? cols : rows);
        contentW = Math.max(1, w * SLOT + PAD * 2);
        contentH = Math.max(1, h * SLOT + PAD * 2);
        if (slotCount == 0) { contentW = 24; contentH = 24; }

        if (vertical) { // transpose
            for (int i = 0; i < slotCount; i++) {
                int x = slotX[i]; slotX[i] = slotY[i]; slotY[i] = x;
            }
        }
        for (int i = 0; i < slotCount; i++) { slotX[i] += PAD; slotY[i] += PAD; }
    }

    private void add(int idx, int col, int row) {
        slotIdx[slotCount] = idx;
        slotX[slotCount] = col * SLOT;
        slotY[slotCount] = row * SLOT;
        slotCount++;
    }

    @Override
    protected void renderContent(GuiGraphics g, boolean preview) {
        InventorySettings c = SoverConfig.get().inventoryHud;
        if (!preview && !c.enabled) return;
        if (c.background) Draw.fill(g, 0, 0, contentW, contentH, bgColor);
        if (c.border) Draw.border(g, 0, 0, contentW, contentH, BORDER);
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < slotCount; i++) {
            int x = slotX[i], y = slotY[i];
            if (c.slotBackground) Draw.fill(g, x + 1, y + 1, x + 17, y + 17, SLOT_BG);
            int idx = slotIdx[i];
            ItemStack s = snap[idx];
            if (s == null || s.isEmpty()) continue;
            Draw.item(g, s, x + 1, y + 1);
            if (c.showCount && countText[idx] != null) {
                Draw.text(g, font, countText[idx], x + 17 - countW[idx], y + 9, 0xFFFFFFFF, true);
            }
            if (c.showDurability && barW[idx] > 0) {
                Draw.fill(g, x + 3, y + 14, x + 16, y + 16, 0xFF000000);
                Draw.fill(g, x + 3, y + 14, x + 3 + barW[idx], y + 15, 0xFF000000 | barColor[idx]);
            }
        }
    }
}
