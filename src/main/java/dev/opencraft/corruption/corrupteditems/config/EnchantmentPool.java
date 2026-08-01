package dev.opencraft.corruption.corrupteditems.config;

import java.util.Map;

public record EnchantmentPool(
    int weight,
    String name,
    int minEnchantments,
    int maxEnchantments,
    Map<String, PoolEntry> enchants
) {
    public record PoolEntry(int weight, int maxLevel) {}
}
