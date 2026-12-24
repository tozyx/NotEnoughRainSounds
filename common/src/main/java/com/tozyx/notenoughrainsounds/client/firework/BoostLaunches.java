package com.tozyx.notenoughrainsounds.client.firework;

import java.util.ArrayDeque;
import net.minecraft.world.phys.Vec3;

/** Client-thread, single-use matches for launch packets, which carry coordinates but no entity ID. */
final class BoostLaunches {
    private static final int CAPACITY = 32;
    private static final int LIFETIME = 5;
    // The launch sound is offset by half a block at the hand, then quantized to eighths.
    private static final double RADIUS = 1.5;
    private final ArrayDeque<Boost> pending = new ArrayDeque<>();
    private record Boost(int rocketId, Vec3 position, long tick) {}

    void record(int rocketId, Vec3 position, long tick) {
        pending.removeIf(b -> b.rocketId == rocketId);
        if (pending.size() == CAPACITY) pending.removeFirst();
        pending.addLast(new Boost(rocketId, position, tick));
    }

    void expire(long tick) {
        while (!pending.isEmpty() && tick - pending.getFirst().tick >= LIFETIME) pending.removeFirst();
    }

    boolean consume(double x, double y, double z) {
        if (pending.isEmpty()) return false;
        Boost closest = null;
        double best = RADIUS * RADIUS;
        for (Boost boost : pending) {
            double distance = boost.position.distanceToSqr(x, y, z);
            if (distance <= best) {
                best = distance;
                closest = boost;
            }
        }
        return closest != null && pending.remove(closest);
    }

    void clear() {
        pending.clear();
    }
}
