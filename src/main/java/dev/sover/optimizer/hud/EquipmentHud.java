package dev.sover.optimizer.hud;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.config.HudPlacement;
import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.config.SoverConfig.Orientation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Armor + main hand + offhand with durability text/bar. Separate from Inventory HUD. */
public final class EquipmentHud extends MovableHud {
    private static final int SLOT = 18, PAD = 2, BORDER = 0xFFC9A227, SLOT_BG = 0x55000000;
    // head, chest, legs, feet, main, off
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final ItemStack[] snap = new ItemStack[6];
    private final String[] durText = new String[6];
    private final int[] durW = new int[6];
    private final int[] barW = new int[6];
    private final int[] barColor = new int[6];
    private final int[] slotX = new int[6], slotY = new int[6];
    private final boolean[] show = new boolean[6];
    private int shown;
    private int bgColor;
    private int layoutRev = -1;
    private int maxDurW;

    @Override protected HudPlacement placement() { return SoverConfig.get().equipmentHud.placement; }
    @Override public boolean isEnabled() { return SoverConfig.get().equipmentHud.enabled; }
    @Override public String displayName() { return "Equipment HUD"; }

    public void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null) return;
        if (layoutRev != SoverConfig.revision()) rebuildLayout();
        Font font = mc.font;
        ItemStack[] cur = {
                p.getItemBySlot(EquipmentSlot.HEAD),
                p.getItemBySlot(EquipmentSlot.CHEST),
                p.getItemBySlot(EquipmentSlot.LEGS),
                p.getItemBySlot(EquipmentSlot.FEET),
                p.getMainHandItem(),
                p.getOffhandItem()
        };
        for (int i = 0; i < 6; i++) {
            if (!show[i]) continue;
            ItemStack s = cur[i];
            ItemStack old = snap[i];
            if (old != null && same(old, s)) continue;
            snap[i] = s.isEmpty() ? ItemStack.EMPTY : s.copy();
            refresh(i, snap[i], font);
        }
        int widest = 0;
        for (int i = 0; i < 6; i++) {
            if (show[i] && durText[i] != null) widest = Math.max(widest, durW[i]);
        }
        if (widest != maxDurW) {
            maxDurW = widest;
            applyLayout();
        }
    }

    private static boolean same(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) return a.isEmpty() && b.isEmpty();
        return a.getCount() == b.getCount()
                && ItemStack.isSameItemSameComponents(a, b)
                && a.getDamageValue() == b.getDamageValue();
    }

    private void refresh(int i, ItemStack s, Font font) {
        if (s.isEmpty()) {
            durText[i] = null; durW[i] = 0; barW[i] = 0;
            return;
        }
        if (s.isDamageableItem()) {
            int max = s.getMaxDamage();
            int left = max - s.getDamageValue();
            durText[i] = left + "/" + max;
            durW[i] = font.width(durText[i]);
            barW[i] = s.isBarVisible() ? s.getBarWidth() : Math.max(1, (int) (13f * left / (float) max));
            barColor[i] = s.isBarVisible() ? s.getBarColor() : 0x55FF55;
        } else {
            durText[i] = null; durW[i] = 0; barW[i] = 0;
        }
    }

    private void rebuildLayout() {
        layoutRev = SoverConfig.revision();
        var c = SoverConfig.get().equipmentHud;
        bgColor = ((int) (c.backgroundOpacity * 255f) << 24);
        for (int i = 0; i < 6; i++) show[i] = false;
        shown = 0;
        if (c.showArmor) for (int i = 0; i < 4; i++) { show[i] = true; shown++; }
        if (c.showMainHand) { show[4] = true; shown++; }
        if (c.showOffhand) { show[5] = true; shown++; }
        applyLayout();
    }

    /** Slot positions + HUD size. The widest durability text decides the spacing, so labels never overlap. */
    private void applyLayout() {
        var c = SoverConfig.get().equipmentHud;
        boolean vertical = c.orientation == Orientation.VERTICAL;
        boolean text = c.showDurabilityText;
        int pitch = vertical || !text ? SLOT : Math.max(SLOT, maxDurW + 2);
        int idx = 0;
        for (int i = 0; i < 6; i++) {
            if (!show[i]) continue;
            slotX[i] = PAD + (vertical ? 0 : idx * pitch);
            slotY[i] = PAD + (vertical ? idx * SLOT : 0);
            idx++;
        }
        if (vertical) {
            contentW = SLOT + PAD * 2 + (text ? maxDurW + 3 : 0);
            contentH = Math.max(1, shown) * SLOT + PAD * 2;
        } else {
            contentW = Math.max(1, shown) * pitch + PAD * 2;
            contentH = SLOT + PAD * 2 + (text ? 10 : 0);
        }
        if (shown == 0) { contentW = 24; contentH = 24; }
    }

    @Override
    protected void renderContent(GuiGraphics g, boolean preview) {
        var c = SoverConfig.get().equipmentHud;
        if (!preview && !c.enabled) return;
        if (c.background) Draw.fill(g, 0, 0, contentW, contentH, bgColor);
        if (c.border) Draw.border(g, 0, 0, contentW, contentH, BORDER);
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < 6; i++) {
            if (!show[i]) continue;
            int x = slotX[i], y = slotY[i];
            Draw.fill(g, x + 1, y + 1, x + 17, y + 17, SLOT_BG);
            ItemStack s = snap[i];
            if (s == null || s.isEmpty()) continue;
            Draw.item(g, s, x + 1, y + 1);
            if (c.showDurabilityBar && barW[i] > 0) {
                Draw.fill(g, x + 3, y + 14, x + 16, y + 16, 0xFF000000);
                Draw.fill(g, x + 3, y + 14, x + 3 + Math.min(13, barW[i]), y + 15, 0xFF000000 | barColor[i]);
            }
            if (c.showDurabilityText && durText[i] != null) {
                if (c.orientation == Orientation.VERTICAL) {
                    Draw.text(g, font, durText[i], x + 18, y + 4, 0xFFFFFFFF, true);
                } else {
                    Draw.text(g, font, durText[i], x + 1, y + 18, 0xFFFFFFFF, true);
                }
            }
        }
    }
}
