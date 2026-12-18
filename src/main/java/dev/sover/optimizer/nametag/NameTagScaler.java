package dev.sover.optimizer.nametag;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sover.optimizer.config.SoverConfig;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Nametag scale math + pose push/pop.
 * Default FIXED mode behaves like Nametag Size (simple multiplier on the label).
 */
public final class NameTagScaler {
    private static boolean pushed;
    private static boolean loggedHook;

    private NameTagScaler() {}

    public static float fixedSize() {
        SoverConfig.NameTagSettings c = SoverConfig.get().nameTags;
        return SoverConfig.clamp(c.fixedScale, 0.5f, 4.0f);
    }

    public static float scaleFor(double distSq) {
        SoverConfig.NameTagSettings c = SoverConfig.get().nameTags;
        if (!c.enabled) return 1.0f;
        return switch (c.mode) {
            case FIXED -> fixedSize();
            case DISTANCE -> distanceScale(c, Math.sqrt(distSq));
            case COMBINED -> fixedSize() * distanceScale(c, Math.sqrt(distSq));
        };
    }

    private static float distanceScale(SoverConfig.NameTagSettings c, double dist) {
        float span = Math.max(1.0f, c.distanceEnd - c.distanceStart);
        float t = (float) ((dist - c.distanceStart) / span);
        t = t < 0f ? 0f : Math.min(t, 1f);
        t = t * t * (3f - 2f * t);
        float max = Math.max(c.distanceMaxScale, c.distanceMinScale);
        return c.distanceMinScale + (max - c.distanceMinScale) * t;
    }

    public static boolean shouldHide(Entity entity, double distSq) {
        SoverConfig.NameTagSettings c = SoverConfig.get().nameTags;
        if (!c.enabled) return false;
        boolean player = entity instanceof Player;
        if (player && !c.showPlayers) return true;
        if (!player && !c.showOtherEntities) return true;
        return c.hideBeyond > 0f && distSq > (double) c.hideBeyond * c.hideBeyond;
    }

    public static void begin(EntityRenderState state, PoseStack pose) {
        pushed = false;
        if (!SoverConfig.get().nameTags.enabled || state.nameTag == null) return;
        float s = scaleFor(state.distanceToCameraSq);
        if (Math.abs(s - 1.0f) < 0.001f) return;

        if (!loggedHook) {
            loggedHook = true;
            SoverConfig.LOG.info("Nametag scale hook is active (scale {})", s);
        }
        pose.pushPose();
        Vec3 anchor = state.nameTagAttachment;
        if (anchor != null) {
            pose.translate(anchor.x, anchor.y, anchor.z);
            pose.scale(s, s, s);
            pose.translate(-anchor.x, -anchor.y, -anchor.z);
        } else {
            pose.scale(s, s, s);
        }
        pushed = true;
    }

    public static void end(PoseStack pose) {
        if (pushed) {
            pose.popPose();
            pushed = false;
        }
    }
}
