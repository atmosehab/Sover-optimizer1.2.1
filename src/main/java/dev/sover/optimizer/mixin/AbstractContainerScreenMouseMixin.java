package dev.sover.optimizer.mixin;

import dev.sover.optimizer.mouse.MouseTweaksHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMouseMixin {
    @Shadow protected Slot hoveredSlot;

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true, require = 0)
    private void sover$scroll(double mx, double my, double sx, double sy, CallbackInfoReturnable<Boolean> cir) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        if (hoveredSlot != null && MouseTweaksHandler.onScroll(self, hoveredSlot, sy)) {
            cir.setReturnValue(true);
        }
    }
}
