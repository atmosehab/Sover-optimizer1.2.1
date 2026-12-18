package dev.sover.optimizer.mixin;

import dev.sover.optimizer.itemscale.ItemScaleState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements ItemScaleState {
    @Unique
    private float sover$itemScale = 1.0f;

    @Override
    public float sover$getItemScale() {
        return sover$itemScale;
    }

    @Override
    public void sover$setItemScale(float scale) {
        this.sover$itemScale = scale;
    }
}
