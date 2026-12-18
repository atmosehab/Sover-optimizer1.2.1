package dev.sover.optimizer.sorting;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.sover.optimizer.config.SoverConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Save / load exact player-inventory layouts (main + hotbar), kit-style.
 * <p>
 * Every slot 0-35 is stored with the game's own item codec (id, count AND data components), so
 * enchanted / damaged / renamed items are restored exactly, not just by item id.
 * File: {@code config/sover_optimizer_kits.json}. Older files that only held id + count still load.
 */
public final class LayoutKit {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sover_optimizer_kits.json");

    /** Inventory slot index (0-35) -> encoded stack, null = empty slot. */
    private static final JsonElement[] layout = new JsonElement[36];
    private static boolean hasLayout;
    private static boolean loadedFromDisk;

    private LayoutKit() {}

    public static boolean hasSavedLayout() {
        ensureLoaded();
        return hasLayout;
    }

    public static int savedSlotCount() {
        ensureLoaded();
        int n = 0;
        for (JsonElement e : layout) if (e != null) n++;
        return n;
    }

    private static RegistryOps<JsonElement> ops(LocalPlayer player) {
        return player.level().registryAccess().createSerializationContext(JsonOps.INSTANCE);
    }

    /** Capture current player inventory main+hotbar (slots 0-35). */
    public static void saveFromPlayer() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        ensureLoaded();
        Inventory inv = player.getInventory();
        RegistryOps<JsonElement> ops = ops(player);
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inv.getItem(i);
            layout[i] = stack.isEmpty() ? null
                    : ItemStack.CODEC.encodeStart(ops, stack).resultOrPartial(
                            err -> SoverConfig.LOG.warn("Could not encode slot stack: {}", err)).orElse(null);
        }
        hasLayout = true;
        saveDisk();
        SoverConfig.LOG.info("Saved inventory layout ({} non-empty slots)", savedSlotCount());
    }

    /**
     * Rearrange the open screen's player-inventory slots to match the saved layout.
     * Only touches inventory indices 0-35 (main + hotbar).
     */
    public static void loadInto(AbstractContainerScreen<?> screen) {
        ensureLoaded();
        if (!hasLayout) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) return;

        AbstractContainerMenu menu = screen.getMenu();
        if (!menu.getCarried().isEmpty()) return; // a stack on the cursor would get mixed into the swaps

        // inventory slot 0-35 -> menu slot index
        int[] menuOf = new int[36];
        for (int i = 0; i < 36; i++) menuOf[i] = -1;
        for (int mi = 0; mi < menu.slots.size(); mi++) {
            Slot slot = menu.slots.get(mi);
            if (slot.container == player.getInventory()) {
                int invIdx = slot.getContainerSlot();
                if (invIdx >= 0 && invIdx < 36) menuOf[invIdx] = mi;
            }
        }

        RegistryOps<JsonElement> ops = ops(player);
        ItemStack[] want = new ItemStack[36];
        for (int i = 0; i < 36; i++) {
            want[i] = layout[i] == null ? ItemStack.EMPTY
                    : ItemStack.CODEC.parse(ops, layout[i]).resultOrPartial(
                            err -> SoverConfig.LOG.warn("Could not decode saved stack: {}", err)).orElse(ItemStack.EMPTY);
        }

        // Selection-sort style swaps using pickup clicks.
        for (int targetInv = 0; targetInv < 36; targetInv++) {
            int targetMenu = menuOf[targetInv];
            if (targetMenu < 0) continue;
            ItemStack desired = want[targetInv];
            if (match(menu.slots.get(targetMenu).getItem(), desired)) continue;

            int sourceMenu = -1;
            // Only look at slots we have not finalised yet; earlier ones are already correct.
            for (int srcInv = targetInv + 1; srcInv < 36; srcInv++) {
                int sm = menuOf[srcInv];
                if (sm < 0) continue;
                ItemStack there = menu.slots.get(sm).getItem();
                if (match(there, desired) && !match(there, want[srcInv])) {
                    sourceMenu = sm;
                    break;
                }
            }
            if (sourceMenu < 0) { // fall back to any match, even one that sits in its own spot
                for (int srcInv = targetInv + 1; srcInv < 36; srcInv++) {
                    int sm = menuOf[srcInv];
                    if (sm >= 0 && match(menu.slots.get(sm).getItem(), desired)) { sourceMenu = sm; break; }
                }
            }
            if (sourceMenu < 0 || sourceMenu == targetMenu) continue;

            click(screen, sourceMenu);
            click(screen, targetMenu);
            if (!menu.getCarried().isEmpty()) click(screen, sourceMenu);
        }
        SoverConfig.LOG.info("Loaded inventory layout");
    }

    public static void clear() {
        ensureLoaded();
        for (int i = 0; i < 36; i++) layout[i] = null;
        hasLayout = false;
        saveDisk();
    }

    private static void click(AbstractContainerScreen<?> screen, int slotId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode == null || mc.player == null) return;
        mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slotId, 0, ClickType.PICKUP, mc.player);
    }

    private static boolean match(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        if (a.isEmpty() || b.isEmpty()) return false;
        return ItemStack.isSameItemSameComponents(a, b) && a.getCount() == b.getCount();
    }

    private static void ensureLoaded() {
        if (loadedFromDisk) return;
        loadedFromDisk = true;
        loadDisk();
    }

    private static void loadDisk() {
        for (int i = 0; i < 36; i++) layout[i] = null;
        hasLayout = false;
        if (!Files.exists(FILE)) return;
        try {
            String raw = Files.readString(FILE, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
            if (!root.has("slots")) return;
            for (JsonElement el : root.getAsJsonArray("slots")) {
                JsonObject o = el.getAsJsonObject();
                int idx = o.get("slot").getAsInt();
                if (idx < 0 || idx > 35) continue;
                if (o.has("stack")) {
                    layout[idx] = o.get("stack");
                } else if (o.has("id") && !o.get("id").getAsString().isEmpty()
                        && (!o.has("count") || o.get("count").getAsInt() > 0)) {
                    // legacy v1 entry: id + count only
                    JsonObject legacy = new JsonObject();
                    legacy.addProperty("id", o.get("id").getAsString());
                    legacy.addProperty("count", o.has("count") ? o.get("count").getAsInt() : 1);
                    layout[idx] = legacy;
                }
                hasLayout = true; // the file holds a layout (even if some slots are empty)
            }
        } catch (Exception e) {
            SoverConfig.LOG.warn("Could not read kit file {}", FILE, e);
        }
    }

    private static void saveDisk() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("version", 2);
            JsonArray arr = new JsonArray();
            if (hasLayout) {
                for (int i = 0; i < 36; i++) {
                    JsonObject o = new JsonObject();
                    o.addProperty("slot", i);
                    if (layout[i] != null) o.add("stack", layout[i]);
                    arr.add(o);
                }
            }
            root.add("slots", arr);
            Files.writeString(FILE, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            SoverConfig.LOG.warn("Could not save kit file {}", FILE, e);
        }
    }
}
