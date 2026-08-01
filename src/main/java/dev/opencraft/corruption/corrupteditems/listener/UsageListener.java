package dev.opencraft.corruption.corrupteditems.listener;

import dev.opencraft.corruption.corrupteditems.config.ItemConfig;
import dev.opencraft.corruption.corrupteditems.manager.CorruptionManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class UsageListener implements Listener {

    private final CorruptionManager cm;

    public UsageListener(CorruptionManager cm) {
        this.cm = cm;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        if (!cm.isCorruptedItem(item)) return;
        handleSpecialCount(event.getPlayer(), item, cm.getRemainingPlaces(item),
            cm::setRemainingPlaces, "place count");
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!cm.isCorruptedItem(item)) return;
        handleSpecialCount(player, item, cm.getRemainingUses(item),
            cm::setRemainingUses, "uses");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerItemConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (!cm.isCorruptedItem(item)) return;
        handleSpecialCount(event.getPlayer(), item, cm.getRemainingEats(item),
            cm::setRemainingEats, "eats");
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityShootBow(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack item = event.getBow();
        if (!cm.isCorruptedItem(item)) return;
        handleSpecialCount(player, item, cm.getRemainingShots(item),
            cm::setRemainingShots, "shots");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.FISHING) return;
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!cm.isCorruptedItem(item)) {
            item = player.getInventory().getItemInOffHand();
            if (!cm.isCorruptedItem(item)) return;
        }
        handleSpecialCount(player, item, cm.getRemainingFishes(item),
            cm::setRemainingFishes, "casts");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerShearEntity(PlayerShearEntityEvent event) {
        ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
        if (!cm.isCorruptedItem(item)) return;
        handleSpecialCount(event.getPlayer(), item, cm.getRemainingShears(item),
            cm::setRemainingShears, "shears");
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getView().getType() != InventoryType.CRAFTING) return;

        int slot = event.getRawSlot();
        if (slot < 5 || slot > 8) return;

        ItemStack cursor = event.getCursor();
        if (cursor != null && cursor.getType() != Material.AIR && cm.isCorruptedItem(cursor)) {
            handleSpecialCount(player, cursor, cm.getRemainingEquips(cursor),
                cm::setRemainingEquips, "equip count");
        }

        ItemStack current = event.getCurrentItem();
        if (current != null && current.getType() != Material.AIR && cm.isCorruptedItem(current)) {
            if (event.isShiftClick()) {
                handleSpecialCount(player, current, cm.getRemainingEquips(current),
                    cm::setRemainingEquips, "equip count");
            }
        }
    }

    @EventHandler
    public void onPlayerItemBreak(PlayerItemBreakEvent event) {
        ItemStack item = event.getBrokenItem();
        if (!cm.isCorruptedItem(item)) return;
        cm.handleExpiredSpecial(event.getPlayer(), item, "use");
    }

    private void handleSpecialCount(Player player, ItemStack item, int remaining, java.util.function.BiConsumer<ItemStack, Integer> setter, String label) {
        if (remaining <= 0) {
            cm.handleExpiredSpecial(player, item, label);
            return;
        }
        setter.accept(item, remaining - 1);
    }
}
