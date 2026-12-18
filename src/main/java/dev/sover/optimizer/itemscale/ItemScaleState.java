package dev.sover.optimizer.itemscale;

/** Duck interface injected onto ItemEntityRenderState so scale survives extract → submit. */
public interface ItemScaleState {
    float sover$getItemScale();
    void sover$setItemScale(float scale);
}
