package com.tozyx.notenoughrainsounds.client.firework;

import com.tozyx.notenoughrainsounds.client.config.SoundConfig;
import java.util.ArrayList;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireworkSoundTest {
    @Test void burstsShareSlotsAcrossSizesAndDistancesButNotStages() {
        var voices = new ArrayList<FireworkPlayer.Active>();
        for (int i = 0; i < 100; i++) {
            for (var event : FireworkSound.values()) {
                if (FireworkPlayer.overlapGain(voices, event, 20) > 0) {
                    voices.add(new FireworkPlayer.Active(event, null, 0));
                }
            }
        }
        assertEquals(150, voices.size());
        for (var event : FireworkSound.values()) assertEquals(0, FireworkPlayer.overlapGain(voices, event, 20));
        voices.removeIf(v -> v.event() == FireworkSound.LARGE_BLAST_FAR);
        assertTrue(FireworkPlayer.overlapGain(voices, FireworkSound.BLAST, 20) > 0);
        assertEquals(0, FireworkPlayer.overlapGain(voices, FireworkSound.TWINKLE_FAR, 20));
        assertEquals(0, FireworkPlayer.overlapGain(voices, FireworkSound.LAUNCH, 20));
    }

    @Test void onlyNewVoicesBeyondConfiguredThresholdFadeUntilHardLimit() {
        for (int threshold : new int[]{1, 4, 20, 50}) {
            var voices = new ArrayList<FireworkPlayer.Active>();
            double previous = 1;
            for (int n = 1; n <= 50; n++) {
                double gain = FireworkPlayer.overlapGain(voices, FireworkSound.BLAST, threshold);
                if (n <= threshold) assertEquals(1, gain);
                else assertTrue(gain > 0 && gain < previous);
                previous = gain;
                voices.add(new FireworkPlayer.Active(FireworkSound.BLAST_FAR, null, 0));
            }
            assertEquals(0, FireworkPlayer.overlapGain(voices, FireworkSound.BLAST, threshold));
            voices.subList(threshold - 1, voices.size()).clear();
            assertEquals(1, FireworkPlayer.overlapGain(voices, FireworkSound.BLAST, threshold));
        }
    }

    @Test void distanceThresholdAppliesToEveryFamilyAndIncludesExactBoundary() {
        var config = new SoundConfig();
        var pairs = new FireworkSound[][] {
                {FireworkSound.BLAST, FireworkSound.BLAST_FAR},
                {FireworkSound.LARGE_BLAST, FireworkSound.LARGE_BLAST_FAR},
                {FireworkSound.TWINKLE, FireworkSound.TWINKLE_FAR}};
        for (var pair : pairs) {
            for (var nativeEvent : pair) {
                assertSame(pair[0], FireworkSound.selectDistanceVariant(nativeEvent.original(), config, 16 * 16, id -> true));
                assertSame(pair[0], FireworkSound.selectDistanceVariant(nativeEvent.original(), config, 48 * 48 - .01, id -> true));
                assertSame(pair[1], FireworkSound.selectDistanceVariant(nativeEvent.original(), config, 48 * 48, id -> true));
            }
        }
        config.fireworks.farDistance = 96;
        assertSame(FireworkSound.BLAST, FireworkSound.selectDistanceVariant(
                FireworkSound.BLAST_FAR.original(), config, 64 * 64, id -> true));
        assertSame(FireworkSound.BLAST_FAR, FireworkSound.selectDistanceVariant(
                FireworkSound.BLAST.original(), config, 96 * 96, id -> true));
    }

    @Test void distanceOverrideRetainsVanillaForDisabledGroupsOrMissingPreferredAssets() {
        var config = new SoundConfig();
        config.fireworks.blast.enabled = false;
        assertNull(FireworkSound.selectDistanceVariant(FireworkSound.BLAST_FAR.original(), config,
                20 * 20, id -> { fail("Disabled groups must keep native selection"); return false; }));
        assertSame(FireworkSound.LARGE_BLAST, FireworkSound.selectDistanceVariant(
                FireworkSound.LARGE_BLAST_FAR.original(), config, 20 * 20, id -> true));
        assertNull(FireworkSound.selectDistanceVariant(FireworkSound.TWINKLE_FAR.original(), config,
                20 * 20, id -> false));
        config.fireworks.enabled = false;
        assertNull(FireworkSound.selectDistanceVariant(FireworkSound.LARGE_BLAST_FAR.original(), config,
                20 * 20, id -> { fail("Disabled fireworks must keep native selection"); return false; }));
        config.fireworks.enabled = true;
        config.enabled = false;
        assertNull(FireworkSound.selectDistanceVariant(FireworkSound.LARGE_BLAST_FAR.original(), config,
                20 * 20, id -> true));
    }

    @Test void distanceOverrideDoesNotTouchLaunchOrUnrelatedEvents() {
        var config = new SoundConfig();
        for (var request : new ResourceLocation[] {FireworkSound.LAUNCH.original(),
                ResourceLocation.parse("othermod:entity.firework_rocket.blast"),
                ResourceLocation.parse("minecraft:entity.firework_rocket.shoot"), FireworkSound.BLAST.replacement()}) {
            assertNull(FireworkSound.selectDistanceVariant(request, config, 100 * 100,
                    id -> { fail("Unrelated sounds must keep native selection"); return false; }));
        }
    }

    @Test void mapsEveryNativeEventToItsMatchingReplacement() {
        var config = new SoundConfig();
        for (var event : FireworkSound.values()) {
            var requested = new ArrayList<ResourceLocation>();
            var decision = FireworkSound.select(event.original(), config, id -> { requested.add(id); return true; });
            assertEquals(FireworkSound.Action.REPLACE, decision.action());
            assertSame(event, decision.event());
            assertEquals(java.util.List.of(event.replacement()), requested);
        }
    }

    @Test void doesNotInterceptShootOtherModsOrReplacementRequests() {
        var config = new SoundConfig();
        for (String id : new String[] {"minecraft:entity.firework_rocket.shoot",
                "othermod:entity.firework_rocket.blast", "notenoughrainsounds:firework.blast",
                "minecraft:ambient.weather.rain", "minecraft:entity.firework_rocket.blast_custom"}) {
            assertEquals(FireworkSound.Action.KEEP_ORIGINAL,
                    FireworkSound.select(ResourceLocation.parse(id), config, ignored -> {
                        fail("Unrelated events must not resolve replacement resources"); return false;
                    }).action());
        }
    }

    @Test void switchesRestoreVanillaWithoutLookingUpResources() {
        for (int disabled = 0; disabled < 3; disabled++) {
            var config = new SoundConfig();
            if (disabled == 0) config.enabled = false;
            if (disabled == 1) config.fireworks.enabled = false;
            if (disabled == 2) config.fireworks.blast.enabled = false;
            assertEquals(FireworkSound.Action.KEEP_ORIGINAL,
                    FireworkSound.select(FireworkSound.BLAST.original(), config, ignored -> {
                        fail("Disabled replacement must not resolve resources"); return false;
                    }).action());
        }
    }

    @Test void missingFarAssetFallsBackWithoutDisablingNearAsset() {
        var config = new SoundConfig();
        java.util.function.Predicate<ResourceLocation> available = FireworkSound.BLAST.replacement()::equals;
        assertEquals(FireworkSound.Action.REPLACE,
                FireworkSound.select(FireworkSound.BLAST.original(), config, available).action());
        assertEquals(FireworkSound.Action.KEEP_ORIGINAL,
                FireworkSound.select(FireworkSound.BLAST_FAR.original(), config, available).action());
    }

    @Test void masterAndCategoryVolumesMultiplyIndependentlyOfWeatherAndMaterials() {
        var config = new SoundConfig();
        config.volume = .8;
        config.fireworks.volume = .5;
        config.fireworks.blast.volume = .25;
        config.rain.enabled = false;
        config.rain.volume = 0;
        config.weather.rain.enabled = false;
        config.weather.thunder.volume = 0;
        for (var event : new FireworkSound[] {FireworkSound.BLAST, FireworkSound.BLAST_FAR}) {
            var decision = FireworkSound.select(event.original(), config, ignored -> true);
            assertEquals(FireworkSound.Action.REPLACE, decision.action());
            assertEquals(.1, decision.volumeMultiplier(), 1e-9);
        }
    }

    @Test void zeroVolumeMutesInsteadOfRestoringVanilla() {
        for (int muted = 0; muted < 3; muted++) {
            var config = new SoundConfig();
            if (muted == 0) config.volume = 0;
            if (muted == 1) config.fireworks.volume = 0;
            if (muted == 2) config.fireworks.twinkle.volume = 0;
            assertEquals(FireworkSound.Action.MUTE,
                    FireworkSound.select(FireworkSound.TWINKLE_FAR.original(), config, ignored -> true).action());
            assertEquals(FireworkSound.Action.KEEP_ORIGINAL,
                    FireworkSound.select(FireworkSound.TWINKLE_FAR.original(), config, ignored -> false).action());
        }
    }

    @Test void categorySettingsAreSharedByNearAndFarOnly() {
        var config = new SoundConfig();
        assertSame(config.fireworks.launch, FireworkSound.LAUNCH.settings(config));
        assertSame(config.fireworks.blast, FireworkSound.BLAST.settings(config));
        assertSame(FireworkSound.BLAST.settings(config), FireworkSound.BLAST_FAR.settings(config));
        assertSame(config.fireworks.largeBlast, FireworkSound.LARGE_BLAST.settings(config));
        assertSame(FireworkSound.LARGE_BLAST.settings(config), FireworkSound.LARGE_BLAST_FAR.settings(config));
        assertSame(config.fireworks.twinkle, FireworkSound.TWINKLE.settings(config));
        assertSame(FireworkSound.TWINKLE.settings(config), FireworkSound.TWINKLE_FAR.settings(config));
        config.fireworks.largeBlast.enabled = false;
        assertEquals(FireworkSound.Action.KEEP_ORIGINAL,
                FireworkSound.select(FireworkSound.LARGE_BLAST_FAR.original(), config, ignored -> true).action());
        assertEquals(FireworkSound.Action.REPLACE,
                FireworkSound.select(FireworkSound.BLAST_FAR.original(), config, ignored -> true).action());
    }
}
