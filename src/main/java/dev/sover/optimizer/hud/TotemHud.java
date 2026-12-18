package dev.sover.optimizer.hud;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.config.HudPlacement;
import dev.sover.optimizer.config.SoverConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Cached totem-of-undying count from the player inventory. */
public final class TotemHud extends MovableHud {
    private int count = -1;
    private String text = "0";
    private int textW;
    private int bgColor;
    private int lastRev = -1;
    private ItemStack icon;

    @Override protected HudPlacement placement() { return SoverConfig.get().totemHud.placement; }
    @Override public boolean isEnabled() { return SoverConfig.get().totemHud.enabled; }
    @Override public String displayName() { return "Totem HUD"; }

    public void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null) return;
        Inventory inv = p.getInventory();
        // main inventory + hotbar (0-35) and the offhand
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount();
        }
        ItemStack off = p.getOffhandItem();
        if (off.is(Items.TOTEM_OF_UNDYING)) n += off.getCount();

        int rev = SoverConfig.revision();
        if (n == count && rev == lastRev) return;
        count = n;
        lastRev = rev;
        text = Integer.toString(n);
        textW = mc.font.width(text);
        var c = SoverConfig.get().totemHud;
        bgColor = ((int) (c.backgroundOpacity * 255f) << 24);
        contentW = (c.showIcon ? 20 : 4) + textW + 6;
        contentH = 18;
    }

    @Override
    protected void renderContent(GuiGraphics g, boolean preview) {
        var c = SoverConfig.get().totemHud;
        if (!preview && !c.enabled) return;
        if (c.background) Draw.fill(g, 0, 0, contentW, contentH, bgColor);
        Font font = Minecraft.getInstance().font;
        int x = 2;
        if (c.showIcon) {
            if (icon == null) icon = new ItemStack(Items.TOTEM_OF_UNDYING);
            Draw.item(g, icon, x, 1);
            x += 18;
        }
        Draw.text(g, font, text, x, 5, count > 0 ? 0xFF55FF55 : 0xFFFF5555, true);
    }
}
