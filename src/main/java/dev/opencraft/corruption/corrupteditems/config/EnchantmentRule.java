package dev.opencraft.corruption.corrupteditems.config;

import java.util.Collections;
import java.util.Map;

public record EnchantmentRule(
    boolean allowed,
    double probability,
    int minLevel,
    int maxLevel,
    Map<Integer, Double> levelProbabilities
) {
    public EnchantmentRule {
        if (levelProbabilities == null) levelProbabilities = Collections.emptyMap();
    }

    public int rollLevel() {
        if (!levelProbabilities.isEmpty()) {
            double roll = Math.random();
            double cumulative = 0.0;
            for (var entry : levelProbabilities.entrySet()) {
                cumulative += entry.getValue();
                if (roll <= cumulative) {
                    return Math.min(entry.getKey(), maxLevel);
                }
            }
        }
        return maxLevel;
    }
}
