package com.tozyx.notenoughrainsounds.client.firework;

import com.tozyx.notenoughrainsounds.client.config.SoundConfig;
import com.tozyx.notenoughrainsounds.client.weather.WeatherPlayer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Replaces native playback requests after vanilla's distance delay has elapsed. */
public final class FireworkPlayer {
    private final List<Active> active = new ArrayList<>();
    private final BoostLaunches boosts = new BoostLaunches();
    private ClientLevel level;
    private long ticks;

    public void clear(SoundManager sounds) {
        for (Active voice : active) sounds.stop(voice.sound());
        active.clear();
        boosts.clear();
        level = null;
        ticks = 0;
    }

    public void recordBoost(Minecraft minecraft, int rocketId, Vec3 position) {
        if (level != minecraft.level) {
            clear(minecraft.getSoundManager());
            level = minecraft.level;
        }
        boosts.record(rocketId, position, ticks);
    }

    public void tick(Minecraft minecraft, SoundConfig config) {
        SoundManager sounds = minecraft.getSoundManager();
        if (level != minecraft.level || !config.enabled || !config.fireworks.enabled
                || config.volume * config.fireworks.volume <= 0) {
            clear(sounds);
            level = minecraft.level;
        }
        if (minecraft.isPaused()) return;
        long tick = ticks++;
        boosts.expire(ticks);
        active.removeIf(voice -> {
            SoundConfig.Replacement settings = voice.event().settings(config);
            if (!settings.enabled || settings.volume <= 0) {
                sounds.stop(voice.sound());
                return true;
            }
            return tick - voice.started() > 20 && !sounds.isActive(voice.sound());
        });
    }

    public boolean replace(Minecraft minecraft, SoundConfig config, SoundInstance original) {
        if (minecraft.level == null || minecraft.player == null) return false;
        SoundManager sounds = minecraft.getSoundManager();
        if (level == minecraft.level && config.fireworks.preserveElytraLaunch
                && original.getSource() == SoundSource.AMBIENT && !original.isRelative()
                && FireworkSound.LAUNCH.original().equals(original.getLocation())
                && boosts.consume(original.getX(), original.getY(), original.getZ())) return false;
        var decision = FireworkSound.select(original.getLocation(), config,
                id -> WeatherPlayer.available(sounds, id));
        if (decision.action() == FireworkSound.Action.KEEP_ORIGINAL) return false;
        if (decision.action() == FireworkSound.Action.MUTE || !original.canPlaySound()) return true;
        if (level != minecraft.level) {
            clear(sounds);
            level = minecraft.level;
        }
        double gain = overlapGain(active, decision.event(), config.fireworks.maxConcurrentPerGroup);
        if (gain == 0) return true; // Consume the request so vanilla cannot bypass the cap.
        if (original.resolve(sounds) == null || original.getSound() == SoundManager.EMPTY_SOUND
                || original.getSound() == SoundManager.INTENTIONALLY_EMPTY_SOUND) return false;
        var replacement = new FireworkSoundInstance(original, decision.event(), decision.volumeMultiplier() * gain);
        if (replacement.resolve(sounds) == null || replacement.getSound() == SoundManager.EMPTY_SOUND
                || replacement.getSound() == SoundManager.INTENTIONALLY_EMPTY_SOUND) return false;
        // Reserve before play so synchronous callbacks also see this voice.
        Active voice = new Active(decision.event(), replacement, ticks);
        active.add(voice);
        try {
            sounds.play(replacement);
        } catch (RuntimeException | Error failure) {
            active.remove(voice);
            throw failure;
        }
        return true;
    }

    // Count at playback time, after propagation delay. Existing sounds keep their gain and tails.
    static double overlapGain(List<Active> active, FireworkSound event, int fullVolumeCount) {
        int occupied = 0;
        for (Active voice : active) {
            if (voice.event().group() == event.group()) occupied++;
        }
        if (occupied >= SoundConfig.Fireworks.MAX_PER_GROUP) return 0;
        return occupied < fullVolumeCount ? 1 : Math.sqrt((double) fullVolumeCount / (occupied + 1));
    }

    record Active(FireworkSound event, FireworkSoundInstance sound, long started) {}
}
