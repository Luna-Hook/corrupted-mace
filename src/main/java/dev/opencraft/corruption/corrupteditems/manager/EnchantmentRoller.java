package dev.opencraft.corruption.corrupteditems.manager;

import dev.opencraft.corruption.corrupteditems.config.EnchantmentMode;
import dev.opencraft.corruption.corrupteditems.config.EnchantmentPool;
import dev.opencraft.corruption.corrupteditems.config.ItemConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

public final class EnchantmentRoller {

    private static final Random RANDOM = new Random();

    public Map<Enchantment, Integer> rollForItem(ItemStack item, ItemConfig config) {
        if (config == null || config.enchantmentMode() != EnchantmentMode.WEIGHTED) {
            return Map.of();
        }
        return rollWeighted(config);
    }

    private Map<Enchantment, Integer> rollWeighted(ItemConfig config) {
        List<EnchantmentPool> pools = config.enchantmentPools();
        if (pools.isEmpty()) return Map.of();

        EnchantmentPool selected = selectPool(pools);
        if (selected == null) return Map.of();

        return selectEnchants(selected);
    }

    private EnchantmentPool selectPool(List<EnchantmentPool> pools) {
        int totalWeight = pools.stream().mapToInt(EnchantmentPool::weight).sum();
        if (totalWeight <= 0) return pools.get(0);

        int roll = RANDOM.nextInt(totalWeight);
        int cumulative = 0;
        for (EnchantmentPool pool : pools) {
            cumulative += pool.weight();
            if (roll < cumulative) return pool;
        }
        return pools.get(pools.size() - 1);
    }

    private Map<Enchantment, Integer> selectEnchants(EnchantmentPool pool) {
        int count = pool.minEnchantments() + RANDOM.nextInt(
            Math.max(1, pool.maxEnchantments() - pool.minEnchantments() + 1)
        );

        List<Map.Entry<String, EnchantmentPool.PoolEntry>> entries = new ArrayList<>(pool.enchants().entrySet());
        if (entries.isEmpty()) return Map.of();

        Map<Enchantment, Integer> result = new LinkedHashMap<>();
        for (int i = 0; i < count && !entries.isEmpty(); i++) {
            int total = entries.stream().mapToInt(e -> e.getValue().weight()).sum();
            if (total <= 0) {
                var entry = entries.get(0);
                addEnchantment(result, entry.getKey(), entry.getValue());
                entries.remove(0);
                continue;
            }
            int roll = RANDOM.nextInt(total);
            int cumulative = 0;
            int idx = 0;
            for (int j = 0; j < entries.size(); j++) {
                cumulative += entries.get(j).getValue().weight();
                if (roll < cumulative) {
                    idx = j;
                    break;
                }
            }
            var entry = entries.get(idx);
            addEnchantment(result, entry.getKey(), entry.getValue());
            entries.remove(idx);
        }

        return result;
    }

    private void addEnchantment(Map<Enchantment, Integer> result, String name, EnchantmentPool.PoolEntry entry) {
        Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name.toLowerCase()));
        if (ench != null) {
            result.put(ench, entry.maxLevel());
        }
    }
}
