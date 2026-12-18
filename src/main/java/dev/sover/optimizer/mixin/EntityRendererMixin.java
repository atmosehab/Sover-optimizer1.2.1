package dev.sover.optimizer.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sover.optimizer.nametag.NameTagScaler;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nametag visibility + scale. Hooks are non-fatal (require = 0); NameTagScaler logs once when the
 * scale hook actually fires so a broken target is easy to spot in latest.log.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    /** Visibility: drop the nametag from the render state before it is submitted. */
    @Inject(method = "extractRenderState", at = @At("RETURN"), require = 0)
    private void sover$filterNameTag(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        if (state.nameTag != null && NameTagScaler.shouldHide(entity, state.distanceToCameraSq)) {
            state.nameTag = null;
        }
    }

    /** Preferred: wrap only the nametag submission. */
    @Inject(method = "submit", at = @At(value = "INVOKE", target = "submitNameTag", shift = At.Shift.BEFORE), require = 0)
    private void sover$scaleBeginNamed(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                       CameraRenderState camera, CallbackInfo ci) {
        NameTagScaler.begin(state, pose);
    }

    @Inject(method = "submit", at = @At(value = "INVOKE", target = "submitNameTag", shift = At.Shift.AFTER), require = 0)
    private void sover$scaleEndNamed(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                     CameraRenderState camera, CallbackInfo ci) {
        NameTagScaler.end(pose);
    }
}
