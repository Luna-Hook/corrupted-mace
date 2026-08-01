package dev.opencraft.corruption.corrupteditems.listener;

import dev.opencraft.corruption.corrupteditems.manager.CorruptionManager;
import dev.opencraft.corruption.corrupteditems.manager.EnchantmentRoller;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

public final class CorruptionListener implements Listener {

    private final CorruptionManager corruptionManager;
    private final EnchantmentRoller roller;

    public CorruptionListener(CorruptionManager corruptionManager, EnchantmentRoller roller) {
        this.corruptionManager = corruptionManager;
        this.roller = roller;
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraftItem(CraftItemEvent event) {
        ItemStack current = event.getCurrentItem();
        if (current == null || current.getType() == Material.AIR) return;
        if (!corruptionManager.isCorruptedItem(current) && !hasConfig(current)) return;
        event.setCurrentItem(corruptionManager.ensureCorrupted(current.clone()));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onCorruptedItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack item = event.getItem().getItemStack();
        if (!corruptionManager.isCorruptedItem(item) && !hasConfig(item)) return;

        corruptionManager.ensureCorrupted(item);

        if (corruptionManager.isExpired(item)) {
            event.setCancelled(true);
            event.getItem().remove();
            return;
        }

        if (corruptionManager.getConfigManager().isShowPickupMessages()) {
            player.sendMessage(Component.text(corruptionManager.buildPickupMessage(item)));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEnchantCorruptedItem(EnchantItemEvent event) {
        ItemStack item = event.getItem();
        if (!corruptionManager.isCorruptedItem(item)) return;

        var config = corruptionManager.getConfig(item);
        if (config == null) return;

        switch (config.enchantmentMode()) {
            case BLOCKLIST -> {
                for (Map.Entry<Enchantment, Integer> entry : event.getEnchantsToAdd().entrySet()) {
                    if (corruptionManager.isBlockedEnchantment(item, entry.getKey(), entry.getValue())) {
                        event.setCancelled(true);
                        event.getEnchanter().sendMessage(Component.text("This item is corrupted... You cannot apply that enchantment!"));
                        return;
                    }
                }
            }
            case PROBABILITY -> {
                for (Map.Entry<Enchantment, Integer> entry : event.getEnchantsToAdd().entrySet()) {
                    if (!corruptionManager.rollEnchantmentProbability(item, entry.getKey())) {
                        event.setCancelled(true);
                        event.getEnchanter().sendMessage(Component.text("The corruption rejects that enchantment!"));
                        return;
                    }
                }
            }
            case WEIGHTED -> {
                Map<Enchantment, Integer> rolled = roller.rollForItem(item, config);
                event.getEnchantsToAdd().clear();
                event.getEnchantsToAdd().putAll(rolled);
            }
        }
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (isBlockedAnvilAttempt(event.getInventory())) {
            event.setResult(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onAnvilClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getView().getTopInventory().getType() != InventoryType.ANVIL) return;
        if (event.getRawSlot() != 2) return;
        if (event.getClick() == ClickType.DOUBLE_CLICK) return;

        AnvilInventory anvil = (AnvilInventory) event.getView().getTopInventory();
        if (isBlockedAnvilAttempt(anvil)) {
            event.setCancelled(true);
            ItemStack target = anvil.getItem(0);
            player.sendMessage(Component.text(target != null ? "The corruption rejects that combination!" : ""));
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        corruptionManager.processInventory(event.getPlayer(), false);
    }

    private boolean isBlockedAnvilAttempt(AnvilInventory inventory) {
        ItemStack target = inventory.getItem(0);
        ItemStack addition = inventory.getItem(1);
        if (addition == null || addition.getType() == Material.AIR) return false;
        if (target == null || target.getType() == Material.AIR) return false;
        if (!corruptionManager.isCorruptedItem(target)) return false;
        return hasBlockedEnchantment(addition, target);
    }

    private boolean hasBlockedEnchantment(ItemStack addition, ItemStack target) {
        for (Map.Entry<Enchantment, Integer> entry : addition.getEnchantments().entrySet()) {
            if (corruptionManager.isBlockedEnchantment(target, entry.getKey(), entry.getValue())) {
                return true;
            }
        }
        if (addition.getItemMeta() instanceof EnchantmentStorageMeta bookMeta) {
            for (Map.Entry<Enchantment, Integer> entry : bookMeta.getStoredEnchants().entrySet()) {
                if (corruptionManager.isBlockedEnchantment(target, entry.getKey(), entry.getValue())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasConfig(ItemStack item) {
        return corruptionManager.getConfigManager().hasConfig(item.getType());
    }
}
