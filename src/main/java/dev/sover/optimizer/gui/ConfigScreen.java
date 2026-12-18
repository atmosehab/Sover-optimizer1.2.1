package dev.sover.optimizer.gui;

import dev.sover.optimizer.compat.Draw;
import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.config.SoverConfig.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Tabbed settings screen with a cleaner layout.
 * Tabs: Nametags, Items, Inv, Equip, Totem, Sort, Combat, Info
 */
public final class ConfigScreen extends Screen {
    private enum Page { NAMETAGS, ITEM_SCALE, INVENTORY, EQUIPMENT, TOTEM, SORTING, COMBAT, INFO }

    private static Page page = Page.NAMETAGS;
    private final Screen parent;

    private static final int ACCENT = 0xFFD4A537;
    private static final int PANEL = 0xC0101018;
    private static final int PANEL_EDGE = 0xFF2A2A3A;
    private static final int TAB_ON = 0xFF2A2418;
    private static final int TAB_OFF = 0xFF16161E;

    public ConfigScreen(Screen parent) {
        super(Component.literal("Sover Optimizer"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        String[] names = {"Nametags", "Items", "Inv", "Equip", "Totem", "Sort", "Combat", "Info"};
        int tabW = Math.max(30, Math.min(48, (width - 16 - (names.length - 1) * 4) / names.length));
        int total = names.length * tabW + (names.length - 1) * 4;
        int tabX = cx - total / 2;
        for (Page p : Page.values()) {
            boolean on = p == page;
            Button b = Button.builder(Component.literal(names[p.ordinal()]), btn -> {
                page = p;
                rebuildWidgets();
            }).bounds(tabX + p.ordinal() * (tabW + 4), 28, tabW, 20).build();
            addRenderableWidget(b);
        }

        switch (page) {
            case NAMETAGS -> buildNameTags();
            case ITEM_SCALE -> buildItemScale();
            case INVENTORY -> buildInventory();
            case EQUIPMENT -> buildEquipment();
            case TOTEM -> buildTotem();
            case SORTING -> buildSorting();
            case COMBAT -> buildCombat();
            case INFO -> buildInfo();
        }

        int by = height - 28;
        addRenderableWidget(Button.builder(Component.literal("HUD Editor"),
                b -> { SoverConfig.save(); Draw.openScreen(new HudEditorScreen(this)); })
                .bounds(cx - 155, by, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset Positions"),
                b -> SoverConfig.get().resetPlacements())
                .bounds(cx - 50, by, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx + 55, by, 100, 20).build());
    }

    private void buildNameTags() {
        NameTagSettings c = SoverConfig.get().nameTags;
        place(0, 0, toggle("Custom nametags", () -> c.enabled, v -> c.enabled = v));
        place(1, 0, cycle(() -> "Mode: " + c.mode, () -> c.mode = ScaleMode.values()[(c.mode.ordinal() + 1) % ScaleMode.values().length]));
        place(0, 1, slider("Size (Fixed/Combined)", 0.5f, 4f, c.fixedScale, v -> c.fixedScale = v));
        place(1, 1, slider("Hide beyond (0=off)", 0f, 128f, c.hideBeyond, v -> c.hideBeyond = v));
        place(0, 2, slider("Min scale (Distance)", 0.5f, 4f, c.distanceMinScale, v -> { c.distanceMinScale = v; if (c.distanceMaxScale < v) c.distanceMaxScale = v; }));
        place(1, 2, slider("Max scale (Distance)", 1f, 8f, c.distanceMaxScale, v -> c.distanceMaxScale = Math.max(v, c.distanceMinScale)));
        place(0, 3, slider("Scale starts (m)", 0f, 64f, c.distanceStart, v -> { c.distanceStart = v; if (c.distanceEnd <= v) c.distanceEnd = v + 1f; }));
        place(1, 3, slider("Max scale at (m)", 8f, 128f, c.distanceEnd, v -> c.distanceEnd = Math.max(v, c.distanceStart + 1f)));
        place(0, 4, toggle("Show on players", () -> c.showPlayers, v -> c.showPlayers = v));
        place(1, 4, toggle("Show on other mobs", () -> c.showOtherEntities, v -> c.showOtherEntities = v));
    }

    private void buildItemScale() {
        ItemScaleSettings c = SoverConfig.get().itemScale;
        place(0, 0, toggle("Scale dropped items", () -> c.enabled, v -> c.enabled = v));
        place(1, 0, slider("General scale", 0.25f, 4f, c.generalScale, v -> c.generalScale = v));
        place(0, 1, slider("Distance factor", 0f, 0.25f, c.distanceScale, v -> c.distanceScale = v));
        place(1, 1, slider("Min scale clamp", 0.1f, 2f, c.minScale, v -> c.minScale = v));
        place(0, 2, slider("Max scale clamp", 1f, 16f, c.maxScale, v -> c.maxScale = Math.max(v, c.minScale)));
        place(0, 4, cycle(() -> "Tip: 1.5–2.0 is a good default size", () -> {}));
    }

    private void buildInventory() {
        InventorySettings c = SoverConfig.get().inventoryHud;
        place(0, 0, toggle("Inventory HUD", () -> c.enabled, v -> c.enabled = v));
        place(1, 0, cycle(() -> "Layout: " + c.orientation, () -> c.orientation = c.orientation == Orientation.HORIZONTAL ? Orientation.VERTICAL : Orientation.HORIZONTAL));
        place(0, 1, toggle("Main inventory", () -> c.showMain, v -> c.showMain = v));
        place(1, 1, toggle("Hotbar", () -> c.showHotbar, v -> c.showHotbar = v));
        place(0, 2, toggle("Armor", () -> c.showArmor, v -> c.showArmor = v));
        place(1, 2, toggle("Offhand", () -> c.showOffhand, v -> c.showOffhand = v));
        place(0, 3, toggle("Background", () -> c.background, v -> c.background = v));
        place(1, 3, toggle("Border", () -> c.border, v -> c.border = v));
        place(0, 4, toggle("Slot backgrounds", () -> c.slotBackground, v -> c.slotBackground = v));
        place(1, 4, toggle("Item count", () -> c.showCount, v -> c.showCount = v));
        place(0, 5, toggle("Durability bar", () -> c.showDurability, v -> c.showDurability = v));
        place(1, 5, slider("Background opacity", 0f, 1f, c.backgroundOpacity, v -> c.backgroundOpacity = v));
    }

    private void buildSorting() {
        SortingSettings c = SoverConfig.get().sorting;
        place(0, 0, toggle("Sorting buttons", () -> c.enabled, v -> c.enabled = v));
        place(1, 0, toggle("Show Sort", () -> c.showSortButton, v -> c.showSortButton = v));
        place(0, 1, toggle("Show Merge", () -> c.showMergeButton, v -> c.showMergeButton = v));
        place(1, 1, toggle("Show Save/Load layout", () -> Boolean.TRUE.equals(c.showLayoutButtons), v -> c.showLayoutButtons = v));
        place(0, 2, cycle(() -> "Order: " + c.order, () -> c.order = SortOrder.values()[(c.order.ordinal() + 1) % SortOrder.values().length]));
        place(1, 2, toggle("Ascending", () -> c.ascending, v -> c.ascending = v));
        place(0, 3, toggle("On containers", () -> c.containers, v -> c.containers = v));
        place(1, 3, toggle("On player inventory", () -> c.playerInventory, v -> c.playerInventory = v));
        place(0, 4, cycle(() -> {
            int n = dev.sover.optimizer.sorting.LayoutKit.savedSlotCount();
            return n > 0 ? ("Saved layout: " + n + " items") : "No layout saved yet";
        }, () -> {}));
        place(1, 4, Button.builder(Component.literal("Clear saved layout"), b -> {
            dev.sover.optimizer.sorting.LayoutKit.clear();
            rebuildWidgets();
        }).bounds(0, 0, 150, 20).build());
        place(0, 5, cycle(() -> "Save = kit save · Load = restore slots", () -> {}));
    }


    private void buildEquipment() {
        var c = SoverConfig.get().equipmentHud;
        place(0, 0, toggle("Equipment HUD", () -> c.enabled, v -> c.enabled = v));
        place(1, 0, cycle(() -> "Layout: " + c.orientation, () -> c.orientation = c.orientation == Orientation.HORIZONTAL ? Orientation.VERTICAL : Orientation.HORIZONTAL));
        place(0, 1, toggle("Show armor", () -> c.showArmor, v -> c.showArmor = v));
        place(1, 1, toggle("Main hand", () -> c.showMainHand, v -> c.showMainHand = v));
        place(0, 2, toggle("Off hand", () -> c.showOffhand, v -> c.showOffhand = v));
        place(1, 2, toggle("Durability text", () -> c.showDurabilityText, v -> c.showDurabilityText = v));
        place(0, 3, toggle("Durability bar", () -> c.showDurabilityBar, v -> c.showDurabilityBar = v));
        place(1, 3, toggle("Background", () -> c.background, v -> c.background = v));
        place(0, 4, toggle("Border", () -> c.border, v -> c.border = v));
        place(1, 4, slider("Background opacity", 0f, 1f, c.backgroundOpacity, v -> c.backgroundOpacity = v));
    }

    private void buildTotem() {
        var t = SoverConfig.get().totemHud;
        var p = SoverConfig.get().popHud;
        place(0, 0, toggle("Totem count HUD", () -> t.enabled, v -> t.enabled = v));
        place(1, 0, toggle("Show totem icon", () -> t.showIcon, v -> t.showIcon = v));
        place(0, 1, toggle("Totem background", () -> t.background, v -> t.background = v));
        place(1, 1, slider("Totem BG opacity", 0f, 1f, t.backgroundOpacity, v -> t.backgroundOpacity = v));
        place(0, 2, toggle("Pop tracker HUD", () -> p.enabled, v -> p.enabled = v));
        place(1, 2, toggle("Pop background", () -> p.background, v -> p.background = v));
        place(0, 3, slider("Max pop entries", 1f, 12f, p.maxEntries, v -> p.maxEntries = Math.round(v)));
        place(1, 3, slider("Entry time (sec)", 2f, 30f, p.entryTimeMs / 1000f, v -> p.entryTimeMs = Math.round(v * 1000)));
        place(0, 4, Button.builder(Component.literal("Clear pop stats"), b -> dev.sover.optimizer.pop.TotemPopTracker.clear()).bounds(0, 0, 150, 20).build());
    }

    private void buildCombat() {
        var h = SoverConfig.get().hitbox;
        var m = SoverConfig.get().mouseTweaks;
        place(0, 0, toggle("Custom hitboxes", () -> h.enabled, v -> h.enabled = v));
        place(1, 0, toggle("Players only", () -> h.playersOnly, v -> h.playersOnly = v));
        place(0, 1, slider("Line width", 0.5f, 4f, h.lineWidth, v -> h.lineWidth = v));
        place(1, 1, slider("Opacity", 0.1f, 1f, h.alpha, v -> h.alpha = v));
        place(0, 2, slider("Red", 0f, 1f, h.red, v -> h.red = v));
        place(1, 2, slider("Green", 0f, 1f, h.green, v -> h.green = v));
        place(0, 3, slider("Blue", 0f, 1f, h.blue, v -> h.blue = v));
        place(1, 3, toggle("Mouse tweaks", () -> m.enabled, v -> m.enabled = v));
        place(0, 4, toggle("Scroll transfer (chests)", () -> m.scrollTransfer, v -> m.scrollTransfer = v));
    }

    private void buildInfo() {
        InfoSettings c = SoverConfig.get().infoHud;
        place(0, 0, toggle("Ping/FPS HUD", () -> c.enabled, v -> c.enabled = v));
        place(1, 0, cycle(() -> "Layout: " + c.orientation, () -> c.orientation = c.orientation == Orientation.HORIZONTAL ? Orientation.VERTICAL : Orientation.HORIZONTAL));
        place(0, 1, toggle("Show FPS", () -> c.showFps, v -> c.showFps = v));
        place(1, 1, toggle("Show ping", () -> c.showPing, v -> c.showPing = v));
        place(0, 2, toggle("Color by value", () -> c.colorByValue, v -> c.colorByValue = v));
        place(1, 2, toggle("Text shadow", () -> c.textShadow, v -> c.textShadow = v));
        place(0, 3, toggle("Background", () -> c.background, v -> c.background = v));
        place(1, 3, slider("Background opacity", 0f, 1f, c.backgroundOpacity, v -> c.backgroundOpacity = v));
        place(0, 4, toggle("Ping packet (real RTT)", () -> c.usePingPacket, v -> c.usePingPacket = v));
    }

    private void place(int col, int row, AbstractWidget w) {
        w.setX(width / 2 - 155 + col * 160);
        w.setY(58 + row * 24);
        addRenderableWidget(w);
    }

    private static Component onOff(String label, boolean v) {
        return Component.literal(label + ": " + (v ? "§aON" : "§cOFF"));
    }

    private Button toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        return Button.builder(onOff(label, get.getAsBoolean()), b -> {
            boolean v = !get.getAsBoolean();
            set.accept(v);
            SoverConfig.touch();
            b.setMessage(onOff(label, v));
        }).bounds(0, 0, 150, 20).build();
    }

    private Button cycle(Supplier<String> text, Runnable next) {
        return Button.builder(Component.literal(text.get()), b -> {
            next.run();
            SoverConfig.touch();
            b.setMessage(Component.literal(text.get()));
        }).bounds(0, 0, 150, 20).build();
    }

    private AbstractWidget slider(String label, float min, float max, float init, Consumer<Float> apply) {
        return new FloatSlider(label, min, max, init, apply);
    }

    private static final class FloatSlider extends AbstractSliderButton {
        private final String label;
        private final float min, max;
        private final Consumer<Float> apply;

        FloatSlider(String label, float min, float max, float init, Consumer<Float> apply) {
            super(0, 0, 150, 20, Component.empty(), (SoverConfig.clamp(init, min, max) - min) / (max - min));
            this.label = label; this.min = min; this.max = max; this.apply = apply;
            updateMessage();
        }

        private float val() { return min + (float) value * (max - min); }

        @Override protected void updateMessage() {
            setMessage(Component.literal(label + ": " + String.format(java.util.Locale.ROOT, "%.2f", val())));
        }

        @Override protected void applyValue() {
            apply.accept(val());
            SoverConfig.touch();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // soft panel behind options
        int cx = width / 2;
        Draw.fill(g, cx - 170, 52, cx + 170, height - 36, PANEL);
        Draw.border(g, cx - 170, 52, cx + 170, height - 36, PANEL_EDGE);

        super.render(g, mouseX, mouseY, delta);

        Draw.centeredText(g, font, "Sover Optimizer", width / 2, 8, ACCENT);
        String subtitle = switch (page) {
            case NAMETAGS -> "Nametag size & visibility";
            case ITEM_SCALE -> "Dropped item world scale";
            case INVENTORY -> "Always-on inventory HUD (no armor)";
            case EQUIPMENT -> "Armor, hands & durability";
            case TOTEM -> "Totem count & pop tracker";
            case SORTING -> "Sort, merge, save/load layout";
            case COMBAT -> "Hitboxes & mouse tweaks";
            case INFO -> "FPS and real ping overlay";
        };
        Draw.centeredText(g, font, subtitle, width / 2, 18, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        SoverConfig.save();
        Draw.openScreen(parent);
    }
}
