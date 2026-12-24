package com.tozyx.notenoughrainsounds.client;

import com.tozyx.notenoughrainsounds.NotEnoughRainSounds;
import com.tozyx.notenoughrainsounds.client.config.ConfigStore;
import com.tozyx.notenoughrainsounds.client.config.SoundConfig;
import java.io.IOException;
import com.tozyx.notenoughrainsounds.client.firework.FireworkPlayer;
import com.tozyx.notenoughrainsounds.client.firework.FireworkSound;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import com.tozyx.notenoughrainsounds.client.rain.RainPlayer;
import com.tozyx.notenoughrainsounds.client.rain.RainSampler;
import com.tozyx.notenoughrainsounds.client.weather.WeatherPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEngine.PlayResult;
import org.jspecify.annotations.Nullable;

/** Shared client lifecycle; loader modules supply only their configuration directory. */
public final class NotEnoughRainSoundsClient {
    private static final RainSampler RAIN = new RainSampler();
    private static final RainPlayer PLAYER = new RainPlayer();
    private static final WeatherPlayer WEATHER = new WeatherPlayer();
    private static final FireworkPlayer FIREWORKS = new FireworkPlayer();
    private static ConfigStore config;
    private NotEnoughRainSoundsClient() {
    }

    public static void init(Path configDirectory) {
        config = new ConfigStore(configDirectory);
        reloadConfig();
        NotEnoughRainSounds.LOGGER.info("Not Enough Rain Sounds client initialized ({})", NotEnoughRainSounds.id("client"));
    }

    public static void reloadConfig() {
        if (config == null) return;
        PLAYER.clear(Minecraft.getInstance().getSoundManager());
        WEATHER.clear(Minecraft.getInstance().getSoundManager());
        FIREWORKS.clear(Minecraft.getInstance().getSoundManager());
        // A broken first-launch file still leaves valid defaults available.
        if (config.reload()) NotEnoughRainSounds.LOGGER.info("Rain sound config loaded");
        RAIN.configure(config.current().rain);
    }

    public static SoundConfig configSnapshot() {
        return config == null ? new SoundConfig() : config.snapshot();
    }

    /** Write successfully before replacing live settings or clearing any active sounds. */
    public static void saveConfig(SoundConfig draft) throws IOException {
        if (config == null) throw new IOException("Client configuration is not initialized");
        config.save(draft);
        PLAYER.clear(Minecraft.getInstance().getSoundManager());
        WEATHER.clear(Minecraft.getInstance().getSoundManager());
        FIREWORKS.clear(Minecraft.getInstance().getSoundManager());
        RAIN.configure(config.current().rain);
    }

    /** Global pause smoothing is independent of material, background and thunder switches. */
    public static boolean smoothPauseEnabled() {
        return config != null && config.current().enabled && config.current().smoothPause;
    }

    public static @Nullable PlayResult replaceWeatherSound(SoundInstance sound) {
        return config == null ? null : WEATHER.replace(Minecraft.getInstance(), config.current(), sound);
    }

    /** Keep native timing and distance delay; select only the near/far recording family. */
    public static SoundEvent fireworkSoundAtDistance(SoundEvent original, double x, double y, double z) {
        if (config == null) return original;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return original;
        double distanceSquared = minecraft.gameRenderer.mainCamera().position().distanceToSqr(x, y, z);
        FireworkSound selected = FireworkSound.selectDistanceVariant(original.location(), config.current(),
                distanceSquared, id -> WeatherPlayer.available(minecraft.getSoundManager(), id));
        return selected == null ? original : selected.nativeEvent();
    }

    public static void recordElytraBoost(FireworkRocketEntity rocket) {
        if (config == null) return;
        SoundConfig settings = config.current();
        if (!settings.enabled || !settings.fireworks.enabled || !settings.fireworks.launch.enabled
                || !settings.fireworks.preserveElytraLaunch) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (rocket.level() == minecraft.level) FIREWORKS.recordBoost(minecraft, rocket.getId(), rocket.position());
    }

    public static @Nullable PlayResult replaceFireworkSound(SoundInstance sound) {
        return config == null ? null : FIREWORKS.replace(Minecraft.getInstance(), config.current(), sound);
    }

    public static void tick(Minecraft minecraft) {
        if (config == null) return;
        WEATHER.tick(minecraft, config.current());
        FIREWORKS.tick(minecraft, config.current());
        if (!config.current().enabled || minecraft.level == null || minecraft.player == null) {
            RAIN.clear();
            PLAYER.clear(minecraft.getSoundManager());
            return;
        }
        if (minecraft.isPaused()) return;
        var listener = minecraft.gameRenderer.mainCamera().position();
        RAIN.tick(minecraft.level, listener);
        PLAYER.tick(minecraft, RAIN, config.current(), listener);
    }
}
