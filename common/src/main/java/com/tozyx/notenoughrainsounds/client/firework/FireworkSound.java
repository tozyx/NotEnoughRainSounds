package com.tozyx.notenoughrainsounds.client.firework;

import com.tozyx.notenoughrainsounds.NotEnoughRainSounds;
import com.tozyx.notenoughrainsounds.client.config.SoundConfig;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Selects near/far events before native scheduling and routes playback to bundled recordings. */
public enum FireworkSound {
    LAUNCH("launch"),
    BLAST("blast"),
    BLAST_FAR("blast_far"),
    LARGE_BLAST("large_blast"),
    LARGE_BLAST_FAR("large_blast_far"),
    TWINKLE("twinkle"),
    TWINKLE_FAR("twinkle_far");

    private final ResourceLocation original;
    private final ResourceLocation replacement;

    FireworkSound(String name) {
        original = ResourceLocation.withDefaultNamespace("entity.firework_rocket." + name);
        replacement = NotEnoughRainSounds.id("firework." + name);
    }

    public ResourceLocation original() { return original; }
    public ResourceLocation replacement() { return replacement; }

    enum Group { LAUNCH, BLAST, TWINKLE }

    Group group() {
        return switch (this) {
            case LAUNCH -> Group.LAUNCH;
            case BLAST, BLAST_FAR, LARGE_BLAST, LARGE_BLAST_FAR -> Group.BLAST;
            case TWINKLE, TWINKLE_FAR -> Group.TWINKLE;
        };
    }

    public SoundConfig.Replacement settings(SoundConfig config) {
        return switch (this) {
            case LAUNCH -> config.fireworks.launch;
            case BLAST, BLAST_FAR -> config.fireworks.blast;
            case LARGE_BLAST, LARGE_BLAST_FAR -> config.fireworks.largeBlast;
            case TWINKLE, TWINKLE_FAR -> config.fireworks.twinkle;
        };
    }

    /** Evaluated when vanilla requests the sound, before its propagation delay is scheduled. */
    public static FireworkSound selectDistanceVariant(ResourceLocation request, SoundConfig config,
                                                      double distanceSquared, Predicate<ResourceLocation> available) {
        if (!config.enabled || !config.fireworks.enabled) return null;
        for (FireworkSound event : values()) {
            if (!event.original.equals(request) || event == LAUNCH) continue;
            if (!event.settings(config).enabled) return null;
            boolean far = distanceSquared >= (double) config.fireworks.farDistance * config.fireworks.farDistance;
            FireworkSound selected = switch (event) {
                case BLAST, BLAST_FAR -> far ? BLAST_FAR : BLAST;
                case LARGE_BLAST, LARGE_BLAST_FAR -> far ? LARGE_BLAST_FAR : LARGE_BLAST;
                case TWINKLE, TWINKLE_FAR -> far ? TWINKLE_FAR : TWINKLE;
                case LAUNCH -> LAUNCH;
            };
            return available.test(selected.replacement) ? selected : null;
        }
        return null;
    }

    public SoundEvent nativeEvent() {
        return switch (this) {
            case LAUNCH -> SoundEvents.FIREWORK_ROCKET_LAUNCH;
            case BLAST -> SoundEvents.FIREWORK_ROCKET_BLAST;
            case BLAST_FAR -> SoundEvents.FIREWORK_ROCKET_BLAST_FAR;
            case LARGE_BLAST -> SoundEvents.FIREWORK_ROCKET_LARGE_BLAST;
            case LARGE_BLAST_FAR -> SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR;
            case TWINKLE -> SoundEvents.FIREWORK_ROCKET_TWINKLE;
            case TWINKLE_FAR -> SoundEvents.FIREWORK_ROCKET_TWINKLE_FAR;
        };
    }

    public enum Action { KEEP_ORIGINAL, REPLACE, MUTE }
    public record Decision(Action action, FireworkSound event, double volumeMultiplier) {}

    public static Decision select(ResourceLocation request, SoundConfig config,
                                  Predicate<ResourceLocation> available) {
        if (config.enabled && config.fireworks.enabled) {
            for (FireworkSound event : values()) {
                if (!event.original.equals(request)) continue;
                SoundConfig.Replacement settings = event.settings(config);
                if (!settings.enabled || !available.test(event.replacement)) break;
                double gain = config.volume * config.fireworks.volume * settings.volume;
                return new Decision(gain > 0 ? Action.REPLACE : Action.MUTE, event, gain);
            }
        }
        return new Decision(Action.KEEP_ORIGINAL, null, 1);
    }
}
