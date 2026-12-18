package dev.sover.optimizer.sorting;

import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;

/** Registers Sort / Merge / Save Layout / Load Layout buttons on container screens. */
public final class SortingButtons {
    private SortingButtons() {}

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)) return;
            // The creative inventory swaps its slot set per tab; sorting there would scramble it.
            if (screen instanceof CreativeModeInventoryScreen) return;
            SoverConfig.SortingSettings cfg = SoverConfig.get().sorting;
            if (!cfg.enabled) return;

            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) container;
            int x = acc.sover$leftPos() + acc.sover$imageWidth() + 4;
            int y = acc.sover$topPos() + 6;
            int w = 52;
            int h = 16;

            if (cfg.showSortButton) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Sort"),
                        b -> InventorySorter.sortFocused(container)).bounds(x, y, w, h).build());
                y += 18;
            }
            if (cfg.showMergeButton) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Merge"),
                        b -> InventorySorter.mergeFocused(container)).bounds(x, y, w, h).build());
                y += 18;
            }
            if (Boolean.TRUE.equals(cfg.showLayoutButtons)) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Save"),
                        b -> LayoutKit.saveFromPlayer()).bounds(x, y, w, h).build());
                y += 18;
                String loadLabel = LayoutKit.hasSavedLayout()
                        ? "Load (" + LayoutKit.savedSlotCount() + ")"
                        : "Load";
                Screens.getButtons(screen).add(Button.builder(Component.literal(loadLabel), b -> {
                    if (LayoutKit.hasSavedLayout()) {
                        LayoutKit.loadInto(container);
                    }
                }).bounds(x, y, w, h).build());
            }
        });
    }
}
