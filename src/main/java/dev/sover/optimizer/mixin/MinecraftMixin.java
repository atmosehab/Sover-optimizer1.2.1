package dev.sover.optimizer.mixin;

import dev.sover.optimizer.compat.FpsSource;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    /** One call per rendered frame; feeds the FPS counter. */
    @Inject(method = "runTick", at = @At("HEAD"), require = 0)
    private void sover$frame(boolean renderLevel, CallbackInfo ci) {
        FpsSource.onFrame();
    }
}
