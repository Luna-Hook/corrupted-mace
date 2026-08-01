package dev.opencraft.corruption;

import dev.opencraft.corruption.command.CorruptionCommand;
import dev.opencraft.corruption.corrupteditems.config.ConfigManager;
import dev.opencraft.corruption.corrupteditems.listener.CorruptionListener;
import dev.opencraft.corruption.corrupteditems.listener.UsageListener;
import dev.opencraft.corruption.corrupteditems.manager.CorruptionManager;
import dev.opencraft.corruption.corrupteditems.manager.EnchantmentRoller;
import dev.opencraft.corruption.corruptedsounds.SoundConfig;
import dev.opencraft.corruption.corruptedsounds.SoundPlayer;
import java.io.File;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class CorruptionPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private CorruptionManager corruptionManager;
    private EnchantmentRoller enchantmentRoller;
    private SoundConfig soundConfig;
    private SoundPlayer soundPlayer;
    private int taskId = -1;

    @Override
    public void onEnable() {
        configManager = new ConfigManager(this);
        configManager.loadAll();

        corruptionManager = new CorruptionManager(this);
        enchantmentRoller = new EnchantmentRoller();

        Bukkit.getPluginManager().registerEvents(
            new CorruptionListener(corruptionManager, enchantmentRoller), this);
        Bukkit.getPluginManager().registerEvents(
            new UsageListener(corruptionManager), this);

        taskId = Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                corruptionManager.processInventory(player, false);
            }
        }, 0L, configManager.getScanIntervalTicks()).getTaskId();

        File soundsFile = new File(getDataFolder(), "corruptedsounds/config.yml");
        soundConfig = new SoundConfig(soundsFile, getLogger());
        soundPlayer = new SoundPlayer(this, soundConfig);
        if (soundConfig.isEnabled()) {
            soundPlayer.start();
        }

        getCommand("corruption").setExecutor(new CorruptionCommand(this));

        getLogger().info("Corruption v" + getDescription().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (taskId != -1) {
            Bukkit.getScheduler().cancelTask(taskId);
        }
        if (soundPlayer != null) {
            soundPlayer.stop();
        }
    }

    public ConfigManager getConfigManager() { return configManager; }
    public CorruptionManager getCorruptionManager() { return corruptionManager; }
    public EnchantmentRoller getEnchantmentRoller() { return enchantmentRoller; }
    public SoundConfig getSoundConfig() { return soundConfig; }
}
