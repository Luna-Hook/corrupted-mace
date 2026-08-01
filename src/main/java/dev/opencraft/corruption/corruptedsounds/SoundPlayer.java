package dev.opencraft.corruption.corruptedsounds;

import java.util.List;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class SoundPlayer implements Runnable {

    private final JavaPlugin plugin;
    private final SoundConfig config;
    private final Random random = new Random();
    private int taskId = -1;

    public SoundPlayer(JavaPlugin plugin, SoundConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void start() {
        stop();
        taskId = Bukkit.getScheduler().runTaskTimer(plugin, this, 0L, config.getIntervalTicks()).getTaskId();
    }

    public void stop() {
        if (taskId != -1) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = -1;
        }
    }

    @Override
    public void run() {
        if (!config.isEnabled()) return;

        List<Sound> sounds = config.getSounds();
        if (sounds.isEmpty()) return;

        for (Player player : Bukkit.getOnlinePlayers()) {
            Sound sound = sounds.get(random.nextInt(sounds.size()));
            Location loc = player.getLocation().clone();

            double angle = random.nextDouble() * 2 * Math.PI;
            int radius = config.getSpawnRadiusMin()
                + random.nextInt(config.getSpawnRadiusMax() - config.getSpawnRadiusMin() + 1);
            double dx = Math.cos(angle) * radius;
            double dz = Math.sin(angle) * radius;

            loc.add(dx, random.nextInt(4) - 1, dz);

            float volume = config.getVolumeMin()
                + random.nextFloat() * (config.getVolumeMax() - config.getVolumeMin());
            float pitch = config.getPitchMin()
                + random.nextFloat() * (config.getPitchMax() - config.getPitchMin());

            player.playSound(loc, sound, volume, pitch);
        }
    }
}
