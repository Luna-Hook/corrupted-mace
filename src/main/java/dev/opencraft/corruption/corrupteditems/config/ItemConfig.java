package dev.opencraft.corruption.corrupteditems.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;

public record ItemConfig(
    Material material,
    boolean enabled,
    long corruptionDurationMillis,
    EnchantmentMode enchantmentMode,
    List<Enchantment> blockedEnchantments,
    Map<Enchantment, EnchantmentRule> enchantmentRules,
    EnchantmentRule defaultRule,
    List<EnchantmentPool> enchantmentPools,
    SpecialProperties special
) {
    public ItemConfig {
        if (blockedEnchantments == null) blockedEnchantments = Collections.emptyList();
        if (enchantmentRules == null) enchantmentRules = Collections.emptyMap();
        if (enchantmentPools == null) enchantmentPools = Collections.emptyList();
        if (special == null) special = new SpecialProperties(null, null, null, null, null, null, null);
    }

    public static ItemConfig load(ConfigurationSection section, Logger logger) {
        String materialName = section.getString("material");
        if (materialName == null) {
            logger.warning("Item config missing 'material' field, skipping");
            return null;
        }
        Material material = Material.getMaterial(materialName.toUpperCase());
        if (material == null) {
            logger.warning("Unknown material: " + materialName);
            return null;
        }

        boolean enabled = section.getBoolean("enabled", true);
        long durationMillis = Duration.ofDays(section.getInt("corruption_duration_days", 7)).toMillis();

        ConfigurationSection enchSection = section.getConfigurationSection("enchantments");
        EnchantmentMode mode = EnchantmentMode.BLOCKLIST;
        List<Enchantment> blocked = new ArrayList<>();
        Map<Enchantment, EnchantmentRule> rules = new LinkedHashMap<>();
        EnchantmentRule defaultRule = null;
        List<EnchantmentPool> pools = new ArrayList<>();

        if (enchSection != null) {
            String modeStr = enchSection.getString("mode", "blocklist");
            try {
                mode = EnchantmentMode.valueOf(modeStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                logger.warning("Unknown enchantment mode '" + modeStr + "' for " + material + ", using BLOCKLIST");
                mode = EnchantmentMode.BLOCKLIST;
            }

            switch (mode) {
                case BLOCKLIST -> {
                    List<String> blockedRaw = enchSection.getStringList("blocked");
                    for (String name : blockedRaw) {
                        Enchantment ench = parseEnchantment(name);
                        if (ench != null) blocked.add(ench);
                        else logger.warning("Unknown enchantment '" + name + "' in blocklist for " + material);
                    }
                }
                case PROBABILITY -> {
                    ConfigurationSection rulesSection = enchSection.getConfigurationSection("rules");
                    if (rulesSection != null) {
                        for (String key : rulesSection.getKeys(false)) {
                            ConfigurationSection ruleSec = rulesSection.getConfigurationSection(key);
                            if (ruleSec == null) continue;
                            Enchantment ench = parseEnchantment(key);
                            if (ench == null) {
                                if (key.equalsIgnoreCase("default")) {
                                    defaultRule = loadRule(ruleSec);
                                } else {
                                    logger.warning("Unknown enchantment '" + key + "' in probability rules for " + material);
                                }
                                continue;
                            }
                            rules.put(ench, loadRule(ruleSec));
                        }
                    }
                }
                case WEIGHTED -> {
                    List<?> poolListRaw = enchSection.getList("pools");
                    if (poolListRaw != null) {
                        for (Object obj : poolListRaw) {
                            if (obj instanceof ConfigurationSection poolSec) {
                                EnchantmentPool pool = loadPool(poolSec, logger, material);
                                if (pool != null) pools.add(pool);
                            }
                        }
                    }
                }
            }
        }

        SpecialProperties special = SpecialPropertiesLoader.load(section.getConfigurationSection("special"));

        return new ItemConfig(material, enabled, durationMillis, mode, blocked, rules, defaultRule, pools, special);
    }

    private static EnchantmentRule loadRule(ConfigurationSection section) {
        boolean allowed = section.getBoolean("allowed", true);
        double probability = section.getDouble("probability", 1.0);
        int minLevel = section.getInt("min_level", 1);
        int maxLevel = section.getInt("max_level", Integer.MAX_VALUE);

        ConfigurationSection levelSec = section.getConfigurationSection("level_probabilities");
        Map<Integer, Double> levelProbs = new LinkedHashMap<>();
        if (levelSec != null) {
            for (String key : levelSec.getKeys(false)) {
                try {
                    levelProbs.put(Integer.parseInt(key), levelSec.getDouble(key));
                } catch (NumberFormatException ignored) {}
            }
        }

        return new EnchantmentRule(allowed, probability, minLevel, maxLevel, levelProbs);
    }

    private static EnchantmentPool loadPool(ConfigurationSection section, Logger logger, Material material) {
        int weight = section.getInt("weight", 1);
        String name = section.getString("name", "unnamed");
        int minEnch = section.getInt("min_enchantments", 1);
        int maxEnch = section.getInt("max_enchantments", 1);
        ConfigurationSection enchantsSec = section.getConfigurationSection("enchants");
        if (enchantsSec == null) {
            logger.warning("Pool '" + name + "' for " + material + " has no enchants section");
            return null;
        }
        Map<String, EnchantmentPool.PoolEntry> enchants = new LinkedHashMap<>();
        for (String key : enchantsSec.getKeys(false)) {
            ConfigurationSection entrySec = enchantsSec.getConfigurationSection(key);
            if (entrySec != null) {
                int eWeight = entrySec.getInt("weight", 1);
                int eMaxLevel = entrySec.getInt("max_level", 1);
                enchants.put(key, new EnchantmentPool.PoolEntry(eWeight, eMaxLevel));
            }
        }
        if (enchants.isEmpty()) {
            logger.warning("Pool '" + name + "' for " + material + " has no valid enchants");
            return null;
        }
        return new EnchantmentPool(weight, name, minEnch, maxEnch, enchants);
    }

    public static Enchantment parseEnchantment(String name) {
        return Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name.toLowerCase().replace("_", "").replace("-", "")));
    }

    private static final class SpecialPropertiesLoader {
        static SpecialProperties load(ConfigurationSection section) {
            if (section == null) return new SpecialProperties(null, null, null, null, null, null, null);
            return new SpecialProperties(
                section.contains("max_place_count") ? section.getInt("max_place_count") : null,
                section.contains("max_equip_count") ? section.getInt("max_equip_count") : null,
                section.contains("max_use_count") ? section.getInt("max_use_count") : null,
                section.contains("max_eat_count") ? section.getInt("max_eat_count") : null,
                section.contains("max_shot_count") ? section.getInt("max_shot_count") : null,
                section.contains("max_fish_count") ? section.getInt("max_fish_count") : null,
                section.contains("max_shear_count") ? section.getInt("max_shear_count") : null
            );
        }
    }

    public String buildSpecialLore() {
        if (!special.hasAny()) return null;
        var parts = new java.util.ArrayList<String>();
        if (special.maxPlaceCount() != null) parts.add("Places: " + special.maxPlaceCount());
        if (special.maxEquipCount() != null) parts.add("Equips: " + special.maxEquipCount());
        if (special.maxUseCount() != null) parts.add("Uses: " + special.maxUseCount());
        if (special.maxEatCount() != null) parts.add("Eats: " + special.maxEatCount());
        if (special.maxShotCount() != null) parts.add("Shots: " + special.maxShotCount());
        if (special.maxFishCount() != null) parts.add("Casts: " + special.maxFishCount());
        if (special.maxShearCount() != null) parts.add("Shears: " + special.maxShearCount());
        return String.join(", ", parts);
    }
}
