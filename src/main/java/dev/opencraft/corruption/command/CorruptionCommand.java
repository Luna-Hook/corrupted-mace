package dev.opencraft.corruption.command;

import dev.opencraft.corruption.CorruptionPlugin;
import dev.opencraft.corruption.corrupteditems.config.ItemConfig;
import java.io.File;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class CorruptionCommand implements CommandExecutor {

    private final CorruptionPlugin plugin;

    public CorruptionCommand(CorruptionPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("§6§lCorruption §7v" + plugin.getDescription().getVersion()));
            sender.sendMessage(Component.text("§7/corruption reload §f- Reload all configs"));
            sender.sendMessage(Component.text("§7/corruption give <player> <material> [days] §f- Give corrupted item"));
            sender.sendMessage(Component.text("§7/corruption check §f- Check held item"));
            sender.sendMessage(Component.text("§7/corruption guide §f- Generate config guide"));
            sender.sendMessage(Component.text("§7/corruption sounds reload §f- Reload sounds config"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> handleReload(sender);
            case "give" -> handleGive(sender, args);
            case "check" -> handleCheck(sender);
            case "guide" -> handleGuide(sender);
            case "sounds" -> {
                if (args.length >= 2 && args[1].equalsIgnoreCase("reload")) {
                    handleSoundsReload(sender);
                } else {
                    sender.sendMessage(Component.text("§cUsage: /corruption sounds reload"));
                }
            }
            default -> sender.sendMessage(Component.text("§cUnknown subcommand. Use /corruption"));
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("corruption.reload")) {
            sender.sendMessage(Component.text("§cYou don't have permission."));
            return;
        }
        plugin.getConfigManager().loadAll();
        plugin.getCorruptionManager();
        sender.sendMessage(Component.text("§aCorruption configs reloaded."));
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("corruption.give")) {
            sender.sendMessage(Component.text("§cYou don't have permission."));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(Component.text("§cUsage: /corruption give <player> <material> [days]"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("§cPlayer not found: " + args[1]));
            return;
        }

        String materialName = args[2].toUpperCase();
        Material material = Material.getMaterial(materialName);
        if (material == null) {
            sender.sendMessage(Component.text("§cUnknown material: " + args[2]));
            return;
        }

        ItemStack item = new ItemStack(material);
        plugin.getCorruptionManager().ensureCorrupted(item);

        target.getInventory().addItem(item);
        sender.sendMessage(Component.text("§aGave corrupted " + materialName + " to " + target.getName()));
    }

    private void handleCheck(CommandSender sender) {
        if (!sender.hasPermission("corruption.check")) {
            sender.sendMessage(Component.text("§cYou don't have permission."));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("§cOnly players can use this."));
            return;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType() == Material.AIR) {
            sender.sendMessage(Component.text("§cYou're not holding anything."));
            return;
        }

        var cm = plugin.getCorruptionManager();
        if (!cm.isCorruptedItem(item)) {
            sender.sendMessage(Component.text("§eThis item is not corrupted."));
            return;
        }

        sender.sendMessage(Component.text("§6=== Corruption Info ==="));
        sender.sendMessage(Component.text("§7Duration remaining: §f" + cm.formatRemaining(cm.getTimeRemaining(item))));
        sender.sendMessage(Component.text("§7Config key: §f" + cm.getConfigKey(item)));

        ItemConfig config = cm.getConfig(item);
        if (config != null) {
            sender.sendMessage(Component.text("§7Mode: §f" + config.enchantmentMode().name()));
            if (!config.blockedEnchantments().isEmpty()) {
                String blocked = config.blockedEnchantments().stream()
                    .map(e -> e.getKey().getKey())
                    .collect(Collectors.joining(", "));
                sender.sendMessage(Component.text("§7Blocked enchants: §f" + blocked));
            }
            if (config.special().hasAny()) {
                var parts = new java.util.ArrayList<String>();
                var s = config.special();
                if (s.maxPlaceCount() != null) parts.add("Places: " + cm.getRemainingPlaces(item) + "/" + s.maxPlaceCount());
                if (s.maxEquipCount() != null) parts.add("Equips: " + cm.getRemainingEquips(item) + "/" + s.maxEquipCount());
                if (s.maxUseCount() != null) parts.add("Uses: " + cm.getRemainingUses(item) + "/" + s.maxUseCount());
                if (s.maxEatCount() != null) parts.add("Eats: " + cm.getRemainingEats(item) + "/" + s.maxEatCount());
                if (s.maxShotCount() != null) parts.add("Shots: " + cm.getRemainingShots(item) + "/" + s.maxShotCount());
                if (s.maxFishCount() != null) parts.add("Casts: " + cm.getRemainingFishes(item) + "/" + s.maxFishCount());
                if (s.maxShearCount() != null) parts.add("Shears: " + cm.getRemainingShears(item) + "/" + s.maxShearCount());
                sender.sendMessage(Component.text("§7Special: §f" + String.join(", ", parts)));
            }
        }
    }

    private void handleGuide(CommandSender sender) {
        if (!sender.hasPermission("corruption.guide")) {
            sender.sendMessage(Component.text("§cYou don't have permission."));
            return;
        }
        File guideFile = new File(plugin.getDataFolder(), "guide.md");
        if (guideFile.exists()) {
            sender.sendMessage(Component.text("§aGuide already exists at: " + guideFile.getAbsolutePath()));
            sender.sendMessage(Component.text("§7Delete it and run again to regenerate."));
        } else {
            plugin.getConfigManager().loadAll();
            sender.sendMessage(Component.text("§aGuide generated at: " + guideFile.getAbsolutePath()));
        }
    }

    private void handleSoundsReload(CommandSender sender) {
        if (!sender.hasPermission("corruption.sounds.reload")) {
            sender.sendMessage(Component.text("§cYou don't have permission."));
            return;
        }
        File soundsFile = new File(plugin.getDataFolder(), "corruptedsounds/config.yml");
        plugin.getSoundConfig().reload(soundsFile, plugin.getLogger());
        sender.sendMessage(Component.text("§aSounds config reloaded."));
    }
}
