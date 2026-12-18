package dev.sover.optimizer.mouse;

import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.sorting.InventorySorter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Mouse-Tweaks-style wheel transfer (original implementation), only on chest-like screens
 * (chest, barrel, ender chest, shulker box, hopper, dispenser) while the cursor is empty:
 * <ul>
 *   <li>scroll UP over a stack: move ONE item of it to the other inventory (container &harr; you)</li>
 *   <li>scroll DOWN over a stack: pull ONE matching item from the other inventory into this side</li>
 * </ul>
 */
public final class MouseTweaksHandler {
    private MouseTweaksHandler() {}

    /** @return true if the scroll was used (so vanilla must not also handle it). */
    public static boolean onScroll(AbstractContainerScreen<?> screen, Slot hovered, double scrollY) {
        var c = SoverConfig.get().mouseTweaks;
        if (!c.enabled || !c.scrollTransfer || hovered == null || scrollY == 0) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode == null || mc.player == null) return false;

        AbstractContainerMenu menu = screen.getMenu();
        if (!InventorySorter.isStorageMenu(menu)) return false;
        if (!menu.getCarried().isEmpty()) return false;

        ItemStack stack = hovered.getItem();
        // Bundles use the wheel to pick an entry; leave that to vanilla.
        if (stack.isEmpty() || stack.has(DataComponents.BUNDLE_CONTENTS)) return false;

        Inventory inv = mc.player.getInventory();
        boolean hoveredIsPlayer = isPlayerSlot(hovered, inv);
        int hoveredIdx = menu.slots.indexOf(hovered);
        if (hoveredIdx < 0) return false;

        if (scrollY > 0) {
            int dest = findDestination(menu, inv, !hoveredIsPlayer, stack, hoveredIdx);
            if (dest < 0) return false;
            moveOne(screen, hoveredIdx, dest);
            return true;
        } else {
            int src = findSource(menu, inv, !hoveredIsPlayer, stack);
            if (src < 0) return false;
            int dest = findDestination(menu, inv, hoveredIsPlayer, stack, src);
            if (dest < 0) return false;
            moveOne(screen, src, dest);
            return true;
        }
    }

    private static boolean isPlayerSlot(Slot s, Inventory inv) {
        return s.container == inv && s.getContainerSlot() >= 0 && s.getContainerSlot() < 36;
    }

    /** A slot on the wanted side that can take one more of {@code stack}: merge target first, else first empty. */
    private static int findDestination(AbstractContainerMenu menu, Inventory inv, boolean playerSide,
                                       ItemStack stack, int exclude) {
        int empty = -1;
        for (int i = 0; i < menu.slots.size(); i++) {
            if (i == exclude) continue;
            Slot s = menu.slots.get(i);
            if (isPlayerSlot(s, inv) != playerSide) continue;
            if (!s.mayPlace(stack)) continue;
            ItemStack t = s.getItem();
            if (t.isEmpty()) {
                if (empty < 0) empty = i;
            } else if (ItemStack.isSameItemSameComponents(t, stack)
                    && t.getCount() < Math.min(t.getMaxStackSize(), s.getMaxStackSize(t))) {
                return i;
            }
        }
        return empty;
    }

    /** First slot on the wanted side that holds the same item as {@code stack}. */
    private static int findSource(AbstractContainerMenu menu, Inventory inv, boolean playerSide, ItemStack stack) {
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot s = menu.slots.get(i);
            if (isPlayerSlot(s, inv) != playerSide) continue;
            ItemStack t = s.getItem();
            if (!t.isEmpty() && ItemStack.isSameItemSameComponents(t, stack)) return i;
        }
        return -1;
    }

    /** Move exactly one item: pick the stack up, right-click one into the target, put the rest back. */
    private static void moveOne(AbstractContainerScreen<?> screen, int from, int to) {
        click(screen, from, 0, ClickType.PICKUP);
        click(screen, to, 1, ClickType.PICKUP);
        if (!screen.getMenu().getCarried().isEmpty()) {
            click(screen, from, 0, ClickType.PICKUP);
        }
    }

    private static void click(AbstractContainerScreen<?> screen, int slotId, int button, ClickType type) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode == null || mc.player == null) return;
        mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slotId, button, type, mc.player);
    }
}
