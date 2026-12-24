package com.tozyx.notenoughrainsounds.client.firework;

import net.minecraft.SharedConstants;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireworkPlaybackTest {
    @Test void largeNativeVolumeDoesNotSaturateUserSlider() {
        assertEquals(.25F, FireworkSoundInstance.gain(20, .25));
        assertEquals(.125F, FireworkSoundInstance.gain(.5F, .25));
        assertEquals(0, FireworkSoundInstance.gain(20, 0));
        assertEquals(1, FireworkSoundInstance.gain(20, 2));
        assertEquals(0, FireworkSoundInstance.gain(Float.NaN, 1));
        assertEquals(0, FireworkSoundInstance.gain(1, Double.POSITIVE_INFINITY));
    }

    @Test void nativeRangeIsIndependentOfUserGain() {
        assertEquals(320, FireworkSoundInstance.range(20, 16));
        assertEquals(48, FireworkSoundInstance.range(3, 16));
        assertEquals(16, FireworkSoundInstance.range(.25F, 16));
        assertEquals(Integer.MAX_VALUE, FireworkSoundInstance.range(Float.MAX_VALUE, 256));
        assertEquals(1, FireworkSoundInstance.range(-1, 0));
        assertEquals(16, FireworkSoundInstance.range(Float.NaN, 16));
    }

    @Test void replacementPreservesNativePositionPitchCategoryAndPlaybackProperties() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var original = new SimpleSoundInstance(FireworkSound.BLAST.original(), SoundSource.AMBIENT,
                20, .97F, RandomSource.create(1), true, 7, SoundInstance.Attenuation.LINEAR,
                12, 75, -30, true) {
            @Override public float getVolume() { return 20; }
            @Override public float getPitch() { return .97F; }
            @Override public Sound getSound() {
                return new Sound(getIdentifier(), ConstantFloat.of(1), ConstantFloat.of(1),
                        1, Sound.Type.FILE, false, false, 16);
            }
        };
        var replacement = new FireworkSoundInstance(original, FireworkSound.BLAST, .25);
        assertEquals(FireworkSound.BLAST.replacement(), replacement.getIdentifier());
        assertEquals(SoundSource.AMBIENT, replacement.getSource());
        assertEquals(12, replacement.getX());
        assertEquals(75, replacement.getY());
        assertEquals(-30, replacement.getZ());
        assertEquals(.97F, replacement.getPitch());
        assertEquals(.25F, replacement.getVolume());
        assertEquals(original.getAttenuation(), replacement.getAttenuation());
        assertTrue(replacement.isRelative());
        assertTrue(replacement.isLooping());
        assertEquals(7, replacement.getDelay());
    }
}
