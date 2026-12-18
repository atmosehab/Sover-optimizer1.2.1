package dev.sover.optimizer.mixin;

import dev.sover.optimizer.network.PingTracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    /** Catch our own tagged pongs; cancel them so vanilla's debug ping chart never sees a foreign token. */
    @Inject(method = "handlePongResponse", at = @At("HEAD"), cancellable = true, require = 0)
    private void sover$onPong(ClientboundPongResponsePacket packet, CallbackInfo ci) {
        if (PingTracker.onPong(packet.time())) ci.cancel();
    }
}
