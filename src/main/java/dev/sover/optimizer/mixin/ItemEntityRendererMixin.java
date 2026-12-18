package dev.sover.optimizer.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sover.optimizer.config.SoverConfig;
import dev.sover.optimizer.itemscale.ItemScaleState;
import dev.sover.optimizer.itemscale.ItemScaler;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scales dropped items in the world. Hooks are non-fatal (defaultRequire = 0).
 * Original implementation for Sover Optimizer.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    @Unique
    private boolean sover$scaled;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void sover$storeScale(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
        float scale = SoverConfig.get().itemScale.enabled
                ? ItemScaler.baseScale(entity.getItem())
                : 1.0f;
        ((ItemScaleState) state).sover$setItemScale(scale);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At("HEAD"), require = 0)
    private void sover$pushScale(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                 CameraRenderState camera, CallbackInfo ci) {
        sover$scaled = false;
        if (!SoverConfig.get().itemScale.enabled) return;
        float scale = ItemScaler.renderScale(((ItemScaleState) state).sover$getItemScale(), state.distanceToCameraSq);
        if (Math.abs(scale - 1.0f) < 0.001f) return;
        pose.pushPose();
        pose.scale(scale, scale, scale);
        sover$scaled = true;
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At("RETURN"), require = 0)
    private void sover$popScale(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                CameraRenderState camera, CallbackInfo ci) {
        if (sover$scaled) {
            pose.popPose();
            sover$scaled = false;
        }
    }
}
