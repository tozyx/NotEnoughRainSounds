package com.tozyx.notenoughrainsounds.client.firework;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BoostLaunchesTest {
    private final BoostLaunches boosts = new BoostLaunches();

    @Test void handOffsetMatchesOnceAndDoesNotConsumeNearbyLaunchesOutsideRadius() {
        boosts.record(10, new Vec3(10.03, 90.08, -20.09), 0);
        assertFalse(boosts.consume(12, 90, -20));
        assertTrue(boosts.consume(10.5, 90, -20));
        assertFalse(boosts.consume(10.5, 90, -20));
    }

    @Test void closestMatchWinsAndRepeatedDataDoesNotMultiplyEntries() {
        boosts.record(1, Vec3.ZERO, 0);
        boosts.record(2, new Vec3(1, 0, 0), 0);
        boosts.record(2, new Vec3(1, 0, 0), 0);
        assertTrue(boosts.consume(.9, 0, 0));
        assertFalse(boosts.consume(2, 0, 0));
        assertTrue(boosts.consume(0, 0, 0));
    }

    @Test void expiryAndWorldResetDiscardPendingBoosts() {
        boosts.record(1, Vec3.ZERO, 12);
        boosts.record(2, new Vec3(8, 0, 0), 13);
        boosts.expire(17);
        assertFalse(boosts.consume(0, 0, 0));
        assertTrue(boosts.consume(8, 0, 0));
        boosts.record(3, Vec3.ZERO, 17);
        boosts.clear();
        assertFalse(boosts.consume(0, 0, 0));
    }

    @Test void overflowDropsOldestOnly() {
        for (int i = 0; i < 33; i++) boosts.record(i, new Vec3(i * 4, 0, 0), 0);
        assertFalse(boosts.consume(0, 0, 0));
        for (int i = 1; i < 33; i++) assertTrue(boosts.consume(i * 4, 0, 0));
    }
}
