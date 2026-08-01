package dev.opencraft.corruption.corruptedsounds;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;

public final class SoundConfig {

    private boolean enabled;
    private int intervalTicks;
    private final List<Sound> sounds = new ArrayList<>();
    private float volumeMin;
    private float volumeMax;
    private float pitchMin;
    private float pitchMax;
    private int spawnRadiusMin;
    private int spawnRadiusMax;

    public SoundConfig(File configFile, Logger logger) {
        reload(configFile, logger);
    }

    public void reload(File configFile, Logger logger) {
        if (!configFile.exists()) return;

        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        this.enabled = config.getBoolean("enabled", false);
        this.intervalTicks = config.getInt("interval_ticks", 200);

        sounds.clear();
        List<String> rawSounds = config.getStringList("sounds");
        for (String raw : rawSounds) {
            try {
                Sound sound = Sound.valueOf(raw.toUpperCase());
                sounds.add(sound);
            } catch (IllegalArgumentException e) {
                logger.warning("Unknown sound: " + raw);
            }
        }

        this.volumeMin = (float) config.getDouble("volume_min", 0.3);
        this.volumeMax = (float) config.getDouble("volume_max", 0.8);
        this.pitchMin = (float) config.getDouble("pitch_min", 0.6);
        this.pitchMax = (float) config.getDouble("pitch_max", 1.4);
        this.spawnRadiusMin = config.getInt("spawn_radius_min", 5);
        this.spawnRadiusMax = config.getInt("spawn_radius_max", 20);
    }

    public boolean isEnabled() { return enabled; }
    public int getIntervalTicks() { return intervalTicks; }
    public List<Sound> getSounds() { return sounds; }
    public float getVolumeMin() { return volumeMin; }
    public float getVolumeMax() { return volumeMax; }
    public float getPitchMin() { return pitchMin; }
    public float getPitchMax() { return pitchMax; }
    public int getSpawnRadiusMin() { return spawnRadiusMin; }
    public int getSpawnRadiusMax() { return spawnRadiusMax; }
}
