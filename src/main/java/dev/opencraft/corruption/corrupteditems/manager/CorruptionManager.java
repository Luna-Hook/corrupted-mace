package dev.opencraft.corruption.corrupteditems.manager;

import dev.opencraft.corruption.CorruptionPlugin;
import dev.opencraft.corruption.corrupteditems.config.ConfigManager;
import dev.opencraft.corruption.corrupteditems.config.EnchantmentMode;
import dev.opencraft.corruption.corrupteditems.config.EnchantmentRule;
import dev.opencraft.corruption.corrupteditems.config.ItemConfig;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class CorruptionManager {

    private static final String LORE_PREFIX = "Corruption remaining: ";
    private static final String SPECIAL_PREFIX = "Corruption uses: ";
    private static final PlainTextComponentSerializer PLAIN_TEXT = PlainTextComponentSerializer.plainText();

    private final CorruptionPlugin plugin;

    private static final NamespacedKey CREATED_AT_KEY = key("created_at");
    private static final NamespacedKey CONFIG_KEY_KEY = key("config_key");
    private static final NamespacedKey DURATION_KEY = key("duration");

    private static final NamespacedKey REMAINING_PLACES = key("remaining_places");
    private static final NamespacedKey REMAINING_EQUIPS = key("remaining_equips");
    private static final NamespacedKey REMAINING_USES = key("remaining_uses");
    private static final NamespacedKey REMAINING_EATS = key("remaining_eats");
    private static final NamespacedKey REMAINING_SHOTS = key("remaining_shots");
    private static final NamespacedKey REMAINING_FISHES = key("remaining_fishes");
    private static final NamespacedKey REMAINING_SHEARS = key("remaining_shears");

    private static final NamespacedKey OLD_CREATED_AT = oldKey("created_at");
    private static final NamespacedKey OLD_ELYTRA_CREATED_AT = oldKey("elytra_created_at");
    private static final NamespacedKey OLD_UNBREAKING_MAX = oldKey("unbreaking_max_level");

    private static NamespacedKey key(String k) {
        return new NamespacedKey("corruption", k);
    }

    private static NamespacedKey oldKey(String k) {
        return new NamespacedKey("corruptedmace", k);
    }

    public CorruptionManager(CorruptionPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isCorruptedItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.has(CREATED_AT_KEY, PersistentDataType.LONG);
    }

    public ItemConfig getConfig(ItemStack item) {
        if (!isCorruptedItem(item)) return null;
        String configKey = getConfigKey(item);
        if (configKey != null) {
            Material mat = Material.getMaterial(configKey);
            if (mat != null) {
                ItemConfig cfg = plugin.getConfigManager().getConfig(mat);
                if (cfg != null) return cfg;
            }
        }
        return plugin.getConfigManager().getConfig(item.getType());
    }

    public String getConfigKey(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer()
            .get(CONFIG_KEY_KEY, PersistentDataType.STRING);
    }

    public long getCreatedAt(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0L;
        Long val = item.getItemMeta().getPersistentDataContainer()
            .get(CREATED_AT_KEY, PersistentDataType.LONG);
        return val != null ? val : 0L;
    }

    public ItemStack ensureCorrupted(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return item;
        migrateOldData(item);

        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        ItemConfig config = plugin.getConfigManager().getConfig(item.getType());

        if (!pdc.has(CREATED_AT_KEY, PersistentDataType.LONG)) {
            long now = System.currentTimeMillis();
            pdc.set(CREATED_AT_KEY, PersistentDataType.LONG, now);
            pdc.set(CONFIG_KEY_KEY, PersistentDataType.STRING, item.getType().name());

            long duration = config != null ? config.corruptionDurationMillis()
                : plugin.getConfigManager().getDefaultDurationMillis();
            pdc.set(DURATION_KEY, PersistentDataType.LONG, duration);

            if (config != null && config.enchantmentMode() != null
                && config.enchantmentMode().name().equals("WEIGHTED")) {
                meta.getEnchants().keySet().forEach(e -> meta.removeEnchant(e));
            }
        }

        if (config != null) {
            initSpecialCounters(pdc, config);
        }

        if (meta.hasEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING)) {
            meta.removeEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING);
        }
        if (meta.hasEnchant(org.bukkit.enchantments.Enchantment.MENDING)) {
            meta.removeEnchant(org.bukkit.enchantments.Enchantment.MENDING);
        }

        updateLore(meta, item);
        item.setItemMeta(meta);
        return item;
    }

    private void initSpecialCounters(PersistentDataContainer pdc, ItemConfig config) {
        var s = config.special();
        if (s.maxPlaceCount() != null && !pdc.has(REMAINING_PLACES, PersistentDataType.INTEGER))
            pdc.set(REMAINING_PLACES, PersistentDataType.INTEGER, s.maxPlaceCount());
        if (s.maxEquipCount() != null && !pdc.has(REMAINING_EQUIPS, PersistentDataType.INTEGER))
            pdc.set(REMAINING_EQUIPS, PersistentDataType.INTEGER, s.maxEquipCount());
        if (s.maxUseCount() != null && !pdc.has(REMAINING_USES, PersistentDataType.INTEGER))
            pdc.set(REMAINING_USES, PersistentDataType.INTEGER, s.maxUseCount());
        if (s.maxEatCount() != null && !pdc.has(REMAINING_EATS, PersistentDataType.INTEGER))
            pdc.set(REMAINING_EATS, PersistentDataType.INTEGER, s.maxEatCount());
        if (s.maxShotCount() != null && !pdc.has(REMAINING_SHOTS, PersistentDataType.INTEGER))
            pdc.set(REMAINING_SHOTS, PersistentDataType.INTEGER, s.maxShotCount());
        if (s.maxFishCount() != null && !pdc.has(REMAINING_FISHES, PersistentDataType.INTEGER))
            pdc.set(REMAINING_FISHES, PersistentDataType.INTEGER, s.maxFishCount());
        if (s.maxShearCount() != null && !pdc.has(REMAINING_SHEARS, PersistentDataType.INTEGER))
            pdc.set(REMAINING_SHEARS, PersistentDataType.INTEGER, s.maxShearCount());
    }

    private void migrateOldData(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        Long oldMace = pdc.get(OLD_CREATED_AT, PersistentDataType.LONG);
        if (oldMace != null) {
            if (!pdc.has(CREATED_AT_KEY, PersistentDataType.LONG)) {
                pdc.set(CREATED_AT_KEY, PersistentDataType.LONG, oldMace);
                pdc.set(CONFIG_KEY_KEY, PersistentDataType.STRING, Material.MACE.name());
                pdc.set(DURATION_KEY, PersistentDataType.LONG, plugin.getConfigManager().getDefaultDurationMillis());
            }
            pdc.remove(OLD_CREATED_AT);
            pdc.remove(OLD_UNBREAKING_MAX);
        }

        Long oldElytra = pdc.get(OLD_ELYTRA_CREATED_AT, PersistentDataType.LONG);
        if (oldElytra != null) {
            if (!pdc.has(CREATED_AT_KEY, PersistentDataType.LONG)) {
                pdc.set(CREATED_AT_KEY, PersistentDataType.LONG, oldElytra);
                pdc.set(CONFIG_KEY_KEY, PersistentDataType.STRING, Material.ELYTRA.name());
                pdc.set(DURATION_KEY, PersistentDataType.LONG, plugin.getConfigManager().getDefaultDurationMillis());
            }
            pdc.remove(OLD_ELYTRA_CREATED_AT);
        }

        if (oldMace != null || oldElytra != null) {
            item.setItemMeta(meta);
        }
    }

    public long getTimeRemaining(ItemStack item) {
        if (!isCorruptedItem(item)) return 0L;
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        Long createdAt = pdc.get(CREATED_AT_KEY, PersistentDataType.LONG);
        Long duration = pdc.get(DURATION_KEY, PersistentDataType.LONG);
        if (createdAt == null || duration == null) return 0L;
        return Math.max(0L, createdAt + duration - System.currentTimeMillis());
    }

    public boolean isExpired(ItemStack item) {
        return isCorruptedItem(item) && getTimeRemaining(item) <= 0L;
    }

    public String formatRemaining(long millis) {
        long totalMinutes = millis / 60000L;
        long days = totalMinutes / (24L * 60L);
        long hours = (totalMinutes % (24L * 60L)) / 60L;
        long minutes = totalMinutes % 60L;
        return days + " days and " + hours + " hours and " + minutes + " minutes";
    }

    public String buildPickupMessage(ItemStack item) {
        return "This item is corrupted... It will last another "
            + formatRemaining(getTimeRemaining(item))
            + " before the corruption takes it over!";
    }

    public boolean isBlockedEnchantment(ItemStack item, org.bukkit.enchantments.Enchantment enchantment, int level) {
        ItemConfig config = getConfig(item);
        if (config == null) return false;
        return switch (config.enchantmentMode()) {
            case BLOCKLIST -> config.blockedEnchantments().contains(enchantment);
            case PROBABILITY -> {
                EnchantmentRule rule = config.enchantmentRules().get(enchantment);
                if (rule == null) rule = config.defaultRule();
                if (rule == null) yield false;
                if (!rule.allowed()) yield true;
                yield false;
            }
            case WEIGHTED -> false;
        };
    }

    public boolean rollEnchantmentProbability(ItemStack item, org.bukkit.enchantments.Enchantment enchantment) {
        ItemConfig config = getConfig(item);
        if (config == null) return true;
        if (config.enchantmentMode() != EnchantmentMode.PROBABILITY) return true;
        EnchantmentRule rule = config.enchantmentRules().get(enchantment);
        if (rule == null) rule = config.defaultRule();
        if (rule == null) return true;
        return Math.random() < rule.probability();
    }

    public void processInventory(Player player, boolean sendPickupMessage) {
        ItemStack[] contents = player.getInventory().getContents();
        boolean changed = false;

        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (!isCorruptedItem(item)) continue;

            if (isExpired(item)) {
                contents[slot] = null;
                changed = true;
                continue;
            }

            if (sendPickupMessage) {
                player.sendMessage(Component.text(buildPickupMessage(item)));
            }

            updateLoreIfNeeded(item);
        }

        if (changed) {
            player.getInventory().setContents(contents);
        }
    }

    private void updateLoreIfNeeded(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        updateLore(meta, item);
        item.setItemMeta(meta);
    }

    private void updateLore(ItemMeta meta, ItemStack item) {
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.removeIf(line -> {
            String text = PLAIN_TEXT.serialize(line);
            return text.startsWith(LORE_PREFIX) || text.startsWith(SPECIAL_PREFIX);
        });

        lore.add(Component.text(LORE_PREFIX + formatRemaining(getTimeRemaining(item))));

        ItemConfig config = getConfig(item);
        if (config != null) {
            String specialLore = buildSpecialRemainingLore(item, config);
            if (specialLore != null) {
                lore.add(Component.text(specialLore));
            }
        }

        meta.lore(lore);
    }

    private String buildSpecialRemainingLore(ItemStack item, ItemConfig config) {
        if (!config.special().hasAny()) return null;
        var parts = new ArrayList<String>();
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        if (config.special().maxPlaceCount() != null)
            parts.add("Places: " + pdc.getOrDefault(REMAINING_PLACES, PersistentDataType.INTEGER, 0));
        if (config.special().maxEquipCount() != null)
            parts.add("Equips: " + pdc.getOrDefault(REMAINING_EQUIPS, PersistentDataType.INTEGER, 0));
        if (config.special().maxUseCount() != null)
            parts.add("Uses: " + pdc.getOrDefault(REMAINING_USES, PersistentDataType.INTEGER, 0));
        if (config.special().maxEatCount() != null)
            parts.add("Eats: " + pdc.getOrDefault(REMAINING_EATS, PersistentDataType.INTEGER, 0));
        if (config.special().maxShotCount() != null)
            parts.add("Shots: " + pdc.getOrDefault(REMAINING_SHOTS, PersistentDataType.INTEGER, 0));
        if (config.special().maxFishCount() != null)
            parts.add("Casts: " + pdc.getOrDefault(REMAINING_FISHES, PersistentDataType.INTEGER, 0));
        if (config.special().maxShearCount() != null)
            parts.add("Shears: " + pdc.getOrDefault(REMAINING_SHEARS, PersistentDataType.INTEGER, 0));

        return parts.isEmpty() ? null : SPECIAL_PREFIX + String.join(", ", parts);
    }

    private int getRemaining(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) return 0;
        return item.getItemMeta().getPersistentDataContainer()
            .getOrDefault(key, PersistentDataType.INTEGER, 0);
    }

    private void setRemaining(ItemStack item, NamespacedKey key, int value) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, value);
        item.setItemMeta(meta);
    }

    public int getRemainingPlaces(ItemStack item) { return getRemaining(item, REMAINING_PLACES); }
    public int getRemainingEquips(ItemStack item) { return getRemaining(item, REMAINING_EQUIPS); }
    public int getRemainingUses(ItemStack item) { return getRemaining(item, REMAINING_USES); }
    public int getRemainingEats(ItemStack item) { return getRemaining(item, REMAINING_EATS); }
    public int getRemainingShots(ItemStack item) { return getRemaining(item, REMAINING_SHOTS); }
    public int getRemainingFishes(ItemStack item) { return getRemaining(item, REMAINING_FISHES); }
    public int getRemainingShears(ItemStack item) { return getRemaining(item, REMAINING_SHEARS); }

    public void setRemainingPlaces(ItemStack item, int v) { setRemaining(item, REMAINING_PLACES, v); }
    public void setRemainingEquips(ItemStack item, int v) { setRemaining(item, REMAINING_EQUIPS, v); }
    public void setRemainingUses(ItemStack item, int v) { setRemaining(item, REMAINING_USES, v); }
    public void setRemainingEats(ItemStack item, int v) { setRemaining(item, REMAINING_EATS, v); }
    public void setRemainingShots(ItemStack item, int v) { setRemaining(item, REMAINING_SHOTS, v); }
    public void setRemainingFishes(ItemStack item, int v) { setRemaining(item, REMAINING_FISHES, v); }
    public void setRemainingShears(ItemStack item, int v) { setRemaining(item, REMAINING_SHEARS, v); }

    public ConfigManager getConfigManager() {
        return plugin.getConfigManager();
    }

    public void handleExpiredSpecial(Player player, ItemStack item, String usageType) {
        player.sendMessage(Component.text("The corruption has consumed this item's " + usageType + "!"));
        item.setAmount(0);
        player.getInventory().remove(item);
    }
}
