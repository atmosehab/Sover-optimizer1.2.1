package dev.sover.optimizer.network;

import dev.sover.optimizer.config.SoverConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;

/**
 * Real round-trip latency.
 * <p>
 * Every 2 s we send the vanilla {@code ServerboundPingRequestPacket} (the one the F3 ping chart uses)
 * with a tagged token and time how long the matching {@code ClientboundPongResponsePacket} takes
 * ({@link dev.sover.optimizer.mixin.ClientPacketListenerMixin}). That is a genuine RTT measured with
 * {@code System.nanoTime()}. If the server/proxy never answers, we fall back to the server-reported
 * tab-list latency of our own player entry. Nothing here is hardcoded or faked; -1 means "unknown".
 */
public final class PingTracker {
    private PingTracker() {}

    private static final long TAG = 0x534F_5645_0000_0000L; // "SOVE" in the high 32 bits
    private static final int INTERVAL_TICKS = 40;
    private static final long STALE_NANOS = 8_000_000_000L;

    private static volatile long pendingToken;
    private static volatile long pendingSentNanos;
    private static volatile long lastPongNanos;
    private static volatile int rttMs = -1;

    private static int counter;
    private static int tickTimer;
    private static int fallbackMs = -1;

    /** Client tick. */
    public static void tick(Minecraft mc) {
        ClientPacketListener conn = mc.getConnection();
        if (conn == null || mc.player == null) {
            reset();
            return;
        }

        PlayerInfo info = conn.getPlayerInfo(mc.player.getUUID());
        fallbackMs = info == null ? -1 : info.getLatency();

        if (!SoverConfig.get().infoHud.usePingPacket || !SoverConfig.get().infoHud.showPing) return;

        long now = System.nanoTime();
        if (pendingToken != 0 && now - pendingSentNanos > 5_000_000_000L) pendingToken = 0; // lost

        if (++tickTimer >= INTERVAL_TICKS && pendingToken == 0) {
            tickTimer = 0;
            long token = TAG | (++counter & 0xFFFFFFFFL);
            pendingSentNanos = now;
            pendingToken = token;
            conn.send(new ServerboundPingRequestPacket(token));
        }
    }

    /** Called from the packet mixin (may be netty thread). Returns true if the pong was ours. */
    public static boolean onPong(long token) {
        if ((token & 0xFFFFFFFF00000000L) != TAG) return false;
        if (token == pendingToken) {
            long now = System.nanoTime();
            int sample = (int) Math.max(0L, (now - pendingSentNanos) / 1_000_000L);
            int prev = rttMs;
            rttMs = prev < 0 ? sample : Math.round(prev * 0.5f + sample * 0.5f); // light smoothing
            lastPongNanos = now;
            pendingToken = 0;
        }
        return true;
    }

    /** Milliseconds, or -1 if unknown. */
    public static int pingMs() {
        long age = System.nanoTime() - lastPongNanos;
        if (rttMs >= 0 && lastPongNanos != 0 && age < STALE_NANOS) return rttMs;
        return fallbackMs;
    }

    private static void reset() {
        pendingToken = 0;
        rttMs = -1;
        lastPongNanos = 0;
        fallbackMs = -1;
        tickTimer = 0;
    }
}
