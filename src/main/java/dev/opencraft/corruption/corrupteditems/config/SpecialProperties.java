package dev.opencraft.corruption.corrupteditems.config;

public record SpecialProperties(
    Integer maxPlaceCount,
    Integer maxEquipCount,
    Integer maxUseCount,
    Integer maxEatCount,
    Integer maxShotCount,
    Integer maxFishCount,
    Integer maxShearCount
) {
    public boolean hasAny() {
        return maxPlaceCount != null || maxEquipCount != null || maxUseCount != null
            || maxEatCount != null || maxShotCount != null || maxFishCount != null
            || maxShearCount != null;
    }
}
