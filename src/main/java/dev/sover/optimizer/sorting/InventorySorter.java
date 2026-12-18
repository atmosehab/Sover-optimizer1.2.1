package dev.sover.optimizer.sorting;

import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.config.SoverConfig.SortOrder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client-side inventory / container sorting via simulated slot clicks.
 * Original algorithm for Sover Optimizer (not copied from other mods).
 *
 * Regions:
 *  - storage region  = slots of a chest / barrel / ender chest / shulker / hopper / dispenser
 *  - player region   = the 36 main + hotbar slots of the player inventory (never armor, offhand,
 *                      crafting grid or result slots)
 */
public final class InventorySorter {
    private InventorySorter() {}

    /** Menus whose non-player slots are plain item storage and safe to rearrange. */
    public static boolean isStorageMenu(AbstractContainerMenu menu) {
        return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu
                || menu instanceof HopperMenu || menu instanceof DispenserMenu;
    }

    /** Menu slot indices of the open storage container (empty if this is not a storage menu). */
    private static List<Integer> storageRegion(AbstractContainerMenu menu, Inventory inv) {
        List<Integer> out = new ArrayList<>();
        if (!isStorageMenu(menu)) return out;
        for (int i = 0; i < menu.slots.size(); i++) {
            if (menu.slots.get(i).container != inv) out.add(i);
        }
        return out;
    }

    /** Menu slot indices of inventory slots 0-35 (main + hotbar), in menu order. */
    private static List<Integer> playerRegion(AbstractContainerMenu menu, Inventory inv) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot s = menu.slots.get(i);
            if (s.container == inv && s.getContainerSlot() >= 0 && s.getContainerSlot() < 36) out.add(i);
        }
        return out;
    }

    /** The region the Sort / Merge buttons act on for this screen. */
    private static List<Integer> focusedRegion(AbstractContainerScreen<?> screen) {
        SoverConfig.SortingSettings cfg = SoverConfig.get().sorting;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return List.of();
        AbstractContainerMenu menu = screen.getMenu();
        Inventory inv = player.getInventory();
        List<Integer> storage = storageRegion(menu, inv);
        if (!storage.isEmpty()) {
            return cfg.containers ? storage : List.of();
        }
        return cfg.playerInventory ? playerRegion(menu, inv) : List.of();
    }

    private static boolean usable(AbstractContainerScreen<?> screen) {
        Minecraft mc = Minecraft.getInstance();
        return SoverConfig.get().sorting.enabled && mc.player != null && mc.gameMode != null
                && screen.getMenu().getCarried().isEmpty(); // never mix up with a stack on the cursor
    }

    /** Stack matching items together, then sort. */
    public static void sortFocused(AbstractContainerScreen<?> screen) {
        if (!usable(screen)) return;
        List<Integer> region = focusedRegion(screen);
        if (region.isEmpty()) return;
        mergeRegion(screen, region);
        sortRegion(screen, region);
    }

    /** Merge (stack) matching items in the focused region, then sort. */
    public static void mergeFocused(AbstractContainerScreen<?> screen) {
        sortFocused(screen);
    }

    private static void mergeRegion(AbstractContainerScreen<?> screen, List<Integer> region) {
        AbstractContainerMenu menu = screen.getMenu();
        for (int a = 0; a < region.size(); a++) {
            int ia = region.get(a);
            ItemStack sa = menu.slots.get(ia).getItem();
            if (sa.isEmpty() || sa.getCount() >= sa.getMaxStackSize()) continue;
            for (int b = a + 1; b < region.size(); b++) {
                int ib = region.get(b);
                ItemStack sb = menu.slots.get(ib).getItem();
                if (sb.isEmpty() || !ItemStack.isSameItemSameComponents(sa, sb)) continue;
                click(screen, ib, 0, ClickType.PICKUP);          // pick up the later stack
                click(screen, ia, 0, ClickType.PICKUP);          // drop onto the earlier one (merges)
                if (!menu.getCarried().isEmpty()) {
                    click(screen, ib, 0, ClickType.PICKUP);      // put the remainder back
                }
                sa = menu.slots.get(ia).getItem();
                if (sa.isEmpty() || sa.getCount() >= sa.getMaxStackSize()) break;
            }
        }
    }

    private static void sortRegion(AbstractContainerScreen<?> screen, List<Integer> region) {
        AbstractContainerMenu menu = screen.getMenu();
        List<ItemStack> desired = new ArrayList<>(region.size());
        for (int idx : region) {
            ItemStack s = menu.slots.get(idx).getItem();
            desired.add(s.isEmpty() ? ItemStack.EMPTY : s.copy());
        }

        Comparator<ItemStack> cmp = comparator();
        boolean asc = SoverConfig.get().sorting.ascending;
        desired.sort((a, b) -> {
            if (a.isEmpty() && b.isEmpty()) return 0;
            if (a.isEmpty()) return 1;      // empty slots always go last
            if (b.isEmpty()) return -1;
            int c = cmp.compare(a, b);
            return asc ? c : -c;
        });

        // Selection sort using pickup clicks: swap the wanted stack into each position in turn.
        for (int pos = 0; pos < region.size(); pos++) {
            int slotIndex = region.get(pos);
            ItemStack want = desired.get(pos);
            if (stacksMatch(menu.slots.get(slotIndex).getItem(), want)) continue;

            int source = -1;
            for (int k = pos + 1; k < region.size(); k++) {
                if (stacksMatch(menu.slots.get(region.get(k)).getItem(), want)) {
                    source = region.get(k);
                    break;
                }
            }
            if (source < 0) continue;

            click(screen, source, 0, ClickType.PICKUP);
            click(screen, slotIndex, 0, ClickType.PICKUP);
            if (!menu.getCarried().isEmpty()) {
                click(screen, source, 0, ClickType.PICKUP);
            }
        }
    }

    private static boolean stacksMatch(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        if (a.isEmpty() || b.isEmpty()) return false;
        return ItemStack.isSameItemSameComponents(a, b) && a.getCount() == b.getCount();
    }

    private static void click(AbstractContainerScreen<?> screen, int slotId, int button, ClickType type) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode == null || mc.player == null) return;
        mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slotId, button, type, mc.player);
    }

    private static Comparator<ItemStack> comparator() {
        SortOrder order = SoverConfig.get().sorting.order;
        // Same item: bigger stacks first, so after merging only the last stack is partial.
        Comparator<ItemStack> countDesc = Comparator.comparingInt(ItemStack::getCount).reversed();
        return switch (order) {
            case COUNT -> Comparator
                    .comparingInt(ItemStack::getCount)
                    .thenComparing(InventorySorter::itemId);
            case TYPE -> Comparator
                    .comparing(InventorySorter::itemId)
                    .thenComparing(countDesc);
            case RARITY -> Comparator
                    .comparingInt((ItemStack s) -> s.getRarity().ordinal())
                    .thenComparing(InventorySorter::itemId)
                    .thenComparing(countDesc);
            case NAME -> Comparator
                    .comparing((ItemStack s) -> s.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(InventorySorter::itemId)
                    .thenComparing(countDesc);
        };
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
