package com.tozyx.notenoughrainsounds.client.config;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FireworkConfigTest {
    @TempDir Path directory;

    @Test void olderConfigGetsFireworkDefaultsWithoutChangingExistingSettings() throws Exception {
        Files.writeString(directory.resolve("notenoughrainsounds-client.json"),
                "{\"schemaVersion\":1,\"volume\":0.6,\"rain\":{\"radius\":20}}");
        var store = new ConfigStore(directory);
        assertTrue(store.reload());
        var config = store.current();
        assertTrue(config.fireworks.enabled);
        assertEquals(1, config.fireworks.volume);
        assertEquals(48, config.fireworks.farDistance);
        assertTrue(config.fireworks.launch.enabled);
        assertTrue(config.fireworks.blast.enabled);
        assertTrue(config.fireworks.largeBlast.enabled);
        assertTrue(config.fireworks.twinkle.enabled);
        assertEquals(.6, config.volume);
        assertEquals(20, config.rain.radius);
    }

    @Test void oldFireworkSettingsGetDefaultDistanceWithoutLosingOverrides() throws Exception {
        Files.writeString(directory.resolve("notenoughrainsounds-client.json"),
                "{\"fireworks\":{\"volume\":0.4,\"blast\":{\"volume\":0.25}}}");
        var store = new ConfigStore(directory);
        assertTrue(store.reload());
        assertEquals(48, store.current().fireworks.farDistance);
        assertEquals(20, store.current().fireworks.maxConcurrentPerGroup);
        assertTrue(store.current().fireworks.preserveElytraLaunch);
        assertEquals(.4, store.current().fireworks.volume);
        assertEquals(.25, store.current().fireworks.blast.volume);
    }

    @Test void boundsConcurrentSoundsPerGroup() {
        var config = new SoundConfig();
        config.fireworks.maxConcurrentPerGroup = -1;
        config.validate();
        assertEquals(1, config.fireworks.maxConcurrentPerGroup);
        config.fireworks.maxConcurrentPerGroup = 100;
        config.validate();
        assertEquals(50, config.fireworks.maxConcurrentPerGroup);
    }

    @Test void clampsDistanceToSupportedRange() {
        var config = new SoundConfig();
        config.fireworks.farDistance = -1;
        config.validate();
        assertEquals(16, config.fireworks.farDistance);
        config.fireworks.farDistance = Integer.MAX_VALUE;
        config.validate();
        assertEquals(128, config.fireworks.farDistance);
    }

    @Test void repairsExplicitNullSectionsAndBoundsAllVolumes() {
        var config = new SoundConfig();
        config.fireworks = null;
        config.validate();
        assertNotNull(config.fireworks);
        config.fireworks.launch = null;
        config.fireworks.blast = null;
        config.fireworks.largeBlast = null;
        config.fireworks.twinkle = null;
        config.validate();
        assertNotNull(config.fireworks.launch);
        assertNotNull(config.fireworks.blast);
        assertNotNull(config.fireworks.largeBlast);
        assertNotNull(config.fireworks.twinkle);
        config.fireworks.volume = Double.NaN;
        config.fireworks.launch.volume = -1;
        config.fireworks.blast.volume = 2;
        config.fireworks.largeBlast.volume = Double.POSITIVE_INFINITY;
        config.fireworks.twinkle.volume = .4;
        config.validate();
        assertEquals(1, config.fireworks.volume);
        assertEquals(0, config.fireworks.launch.volume);
        assertEquals(1, config.fireworks.blast.volume);
        assertEquals(1, config.fireworks.largeBlast.volume);
        assertEquals(.4, config.fireworks.twinkle.volume);
    }

    @Test void savingAndReloadingPreservesIndependentSettingsAndDetachesDraft() throws Exception {
        var store = new ConfigStore(directory);
        assertTrue(store.reload());
        var draft = store.snapshot();
        draft.fireworks.volume = .7;
        draft.fireworks.farDistance = 72;
        draft.fireworks.maxConcurrentPerGroup = 4;
        draft.fireworks.preserveElytraLaunch = false;
        draft.fireworks.launch.enabled = false;
        draft.fireworks.blast.volume = .4;
        draft.fireworks.largeBlast.volume = .8;
        draft.fireworks.twinkle.enabled = false;
        assertTrue(store.current().fireworks.launch.enabled);
        assertEquals(1, store.current().fireworks.blast.volume);
        store.save(draft);
        draft.fireworks.blast.volume = 1;
        draft.fireworks.twinkle.enabled = true;
        assertTrue(store.reload());
        assertEquals(.7, store.current().fireworks.volume);
        assertEquals(72, store.current().fireworks.farDistance);
        assertEquals(4, store.current().fireworks.maxConcurrentPerGroup);
        assertFalse(store.current().fireworks.preserveElytraLaunch);
        assertFalse(store.current().fireworks.launch.enabled);
        assertEquals(.4, store.current().fireworks.blast.volume);
        assertEquals(.8, store.current().fireworks.largeBlast.volume);
        assertFalse(store.current().fireworks.twinkle.enabled);
    }
}
