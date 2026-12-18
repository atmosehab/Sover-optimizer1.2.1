package dev.sover.optimizer.mixin;

import dev.sover.optimizer.pop.TotemPopTracker;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "attack", at = @At("HEAD"), require = 0)
    private void sover$attack(Player player, Entity target, CallbackInfo ci) {
        TotemPopTracker.onAttackedEntity(target);
    }
}
