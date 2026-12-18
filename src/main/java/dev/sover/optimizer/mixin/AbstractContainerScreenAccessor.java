package dev.sover.optimizer.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos") int sover$leftPos();
    @Accessor("topPos") int sover$topPos();
    @Accessor("imageWidth") int sover$imageWidth();
}
