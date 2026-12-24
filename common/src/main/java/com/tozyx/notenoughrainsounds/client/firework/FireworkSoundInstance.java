package com.tozyx.notenoughrainsounds.client.firework;

import com.tozyx.notenoughrainsounds.client.mixin.AbstractSoundInstanceAccessor;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.util.RandomSource;

/** One native-timed recording with a gain slider independent of vanilla's range volume. */
final class FireworkSoundInstance extends AbstractSoundInstance {
    private final int nativeRange;
    private boolean resolved;
    private WeighedSoundEvents event;
    private float resourceVolume = 1;
    private float resourcePitch = 1;

    FireworkSoundInstance(SoundInstance original, FireworkSound replacement, double multiplier) {
        super(replacement.replacement(), original.getSource(), RandomSource.create());
        nativeRange = range(original.getVolume(), original.getSound().getAttenuationDistance());
        float nativeVolume = original instanceof AbstractSoundInstanceAccessor properties
                ? properties.notenoughrainsounds$getBaseVolume() : original.getVolume();
        pitch = original instanceof AbstractSoundInstanceAccessor properties
                ? properties.notenoughrainsounds$getBasePitch() : original.getPitch();
        volume = gain(nativeVolume, multiplier);
        x = original.getX();
        y = original.getY();
        z = original.getZ();
        relative = original.isRelative();
        attenuation = original.getAttenuation();
        looping = original.isLooping();
        delay = original.getDelay();
    }

    @Override public float getVolume() { return volume * resourceVolume; }
    @Override public float getPitch() { return pitch * resourcePitch; }

    @Override
    public WeighedSoundEvents getOrResolve(SoundManager manager) {
        if (resolved) return event;
        event = super.getOrResolve(manager);
        resolved = true;
        if (event != null && sound != SoundManager.EMPTY_SOUND && sound != SoundManager.INTENTIONALLY_EMPTY_SOUND) {
            resourceVolume = sound.getVolume().sample(random);
            resourcePitch = sound.getPitch().sample(random);
            sound = new Sound(sound.getLocation(), sound.getVolume(), sound.getPitch(), sound.getWeight(),
                    sound.getType(), sound.shouldStream(), sound.shouldPreload(), nativeRange);
        }
        return event;
    }

    static float gain(float nativeVolume, double multiplier) {
        if (!Float.isFinite(nativeVolume) || !Double.isFinite(multiplier)) return 0;
        return (float) (Math.clamp(nativeVolume, 0, 1) * Math.clamp(multiplier, 0, 1));
    }

    static int range(float nativeVolume, int attenuationDistance) {
        if (!Float.isFinite(nativeVolume)) nativeVolume = 1;
        return (int) Math.clamp(Math.max(1.0, nativeVolume) * Math.max(1, attenuationDistance),
                1, Integer.MAX_VALUE);
    }
}
