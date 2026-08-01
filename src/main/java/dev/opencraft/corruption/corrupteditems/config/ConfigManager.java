package dev.opencraft.corruption.corrupteditems.config;

import dev.opencraft.corruption.CorruptionPlugin;
import dev.opencraft.corruption.shared.ConfigLoader;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

public final class ConfigManager {

    private final CorruptionPlugin plugin;
    private final File itemsFolder;
    private final File mainConfigFile;
    private final File guideFile;
    private YamlConfiguration mainConfig;
    private final Map<Material, ItemConfig> itemConfigs = new HashMap<>();

    private boolean moduleEnabled = true;
    private long defaultDurationMillis;
    private int scanIntervalTicks;
    private boolean showPickupMessages;

    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;

    public ConfigManager(CorruptionPlugin plugin) {
        this.plugin = plugin;
        File dataFolder = plugin.getDataFolder();
        this.itemsFolder = new File(dataFolder, "corrupteditems/items");
        this.mainConfigFile = new File(dataFolder, "corrupteditems/config.yml");
        this.guideFile = new File(dataFolder, "guide.md");
    }

    public void loadAll() {
        itemConfigs.clear();
        saveDefaults();
        loadMainConfig();
        loadItemConfigs();
    }

    private void saveDefaults() {
        save("corrupteditems/config.yml", mainConfigFile);
        save("corrupteditems/items/mace.yml", new File(itemsFolder, "mace.yml"));
        save("corrupteditems/items/elytra.yml", new File(itemsFolder, "elytra.yml"));
        save("guide.md", guideFile);
    }

    private void save(String resourcePath, File target) {
        if (target.exists()) return;
        InputStream is = plugin.getResource("config/" + resourcePath);
        if (is != null) {
            try {
                target.getParentFile().mkdirs();
                java.nio.file.Files.copy(is, target.toPath());
            } catch (java.io.IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not save default: " + resourcePath, e);
            }
        }
    }

    private void loadMainConfig() {
        mainConfig = YamlConfiguration.loadConfiguration(mainConfigFile);
        moduleEnabled = mainConfig.getBoolean("enabled", true);
        defaultDurationMillis = mainConfig.getInt("default_corruption_duration_days", 7) * DAY_MILLIS;
        scanIntervalTicks = mainConfig.getInt("scan_interval_ticks", 1200);
        showPickupMessages = mainConfig.getBoolean("show_pickup_messages", true);
    }

    private void loadItemConfigs() {
        if (!itemsFolder.exists()) {
            itemsFolder.mkdirs();
            return;
        }
        File[] files = itemsFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;
        for (File file : files) {
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
                ItemConfig itemConfig = ItemConfig.load(config, plugin.getLogger());
                if (itemConfig != null) {
                    itemConfigs.put(itemConfig.material(), itemConfig);
                    plugin.getLogger().info("Loaded corruption config for: " + itemConfig.material());
                }
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Could not load item config: " + file.getName(), e);
            }
        }
    }

    public ItemConfig getConfig(Material material) {
        return itemConfigs.get(material);
    }

    public boolean hasConfig(Material material) {
        return itemConfigs.containsKey(material);
    }

    public boolean isModuleEnabled() {
        return moduleEnabled;
    }

    public long getDefaultDurationMillis() {
        return defaultDurationMillis;
    }

    public int getScanIntervalTicks() {
        return scanIntervalTicks;
    }

    public boolean isShowPickupMessages() {
        return showPickupMessages;
    }

    public Map<Material, ItemConfig> getItemConfigs() {
        return itemConfigs;
    }
}
