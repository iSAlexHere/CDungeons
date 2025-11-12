package es.celestial.celestialdungeons.command;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rebirth command
 * /rebirth <info|perform|upgrade>
 */
public class RebirthCommand implements CommandExecutor, TabCompleter {

    private final CelestialDungeons plugin;

    public RebirthCommand(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            MessageUtil.send(sender, "player-only");
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("celestialdungeons.rebirth.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            // Open rebirth GUI
            plugin.getGuiManager().openRebirthGui(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "info":
                return handleInfo(player);

            case "perform":
            case "do":
                return handlePerform(player);

            case "upgrade":
                return handleUpgrade(player, args);

            default:
                MessageUtil.send(player, "errors.command-error");
                return true;
        }
    }

    /**
     * Handle info command - show current rebirth stats
     */
    private boolean handleInfo(Player player) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("rebirths", String.valueOf(edPlayer.getRebirths()));
        placeholders.put("points", String.valueOf(edPlayer.getRebirthPoints()));
        placeholders.put("money", String.format("%.2f", edPlayer.getCurrency("money")));
        placeholders.put("required", String.format("%.2f",
            plugin.getRebirthManager().getMoneyRequired(edPlayer.getRebirths())));

        // Get upgrade levels
        placeholders.put("souls_level", String.valueOf(edPlayer.getRebirthUpgrade("souls")));
        placeholders.put("essence_level", String.valueOf(edPlayer.getRebirthUpgrade("essence")));
        placeholders.put("enchant_level", String.valueOf(edPlayer.getRebirthUpgrade("enchant")));
        placeholders.put("damage_level", String.valueOf(edPlayer.getRebirthUpgrade("damage")));

        // Get multipliers
        placeholders.put("money_mult", String.format("%.2fx",
            plugin.getRebirthManager().getMoneyMultiplier(edPlayer)));
        placeholders.put("souls_mult", String.format("%.2fx",
            plugin.getRebirthManager().getSoulsMultiplier(edPlayer)));
        placeholders.put("essence_mult", String.format("%.2fx",
            plugin.getRebirthManager().getEssenceMultiplier(edPlayer)));
        placeholders.put("enchant_mult", String.format("%.2fx",
            plugin.getRebirthManager().getEnchantMultiplier(edPlayer)));
        placeholders.put("damage_mult", String.format("%.2fx",
            plugin.getRebirthManager().getDamageMultiplier(edPlayer)));

        MessageUtil.send(player, "rebirth.info", placeholders);
        return true;
    }

    /**
     * Handle perform command - do a rebirth
     */
    private boolean handlePerform(Player player) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());

        double required = plugin.getRebirthManager().getMoneyRequired(edPlayer.getRebirths());
        double current = edPlayer.getCurrency("money");

        if (current < required) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("required", String.format("%.2f", required));
            placeholders.put("current", String.format("%.2f", current));
            MessageUtil.send(player, "rebirth.not-enough-money", placeholders);
            return true;
        }

        // Perform rebirth
        plugin.getRebirthManager().performRebirth(player);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("rebirths", String.valueOf(edPlayer.getRebirths()));
        MessageUtil.send(player, "rebirth.success", placeholders);

        return true;
    }

    /**
     * Handle upgrade command - upgrade a rebirth stat
     * /rebirth upgrade <souls|essence|enchant|damage>
     */
    private boolean handleUpgrade(Player player, String[] args) {
        if (args.length < 2) {
            MessageUtil.sendRaw(player, "&cUsage: /rebirth upgrade <souls|essence|enchant|damage>");
            return true;
        }

        String upgradeType = args[1].toLowerCase();
        if (!Arrays.asList("souls", "essence", "enchant", "damage").contains(upgradeType)) {
            MessageUtil.sendRaw(player, "&cInvalid upgrade type! Valid types: souls, essence, enchant, damage");
            return true;
        }

        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        int currentLevel = edPlayer.getRebirthUpgrade(upgradeType);
        int cost = plugin.getRebirthManager().getUpgradeCost(upgradeType, currentLevel);

        if (edPlayer.getRebirthPoints() < cost) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("upgrade", upgradeType);
            placeholders.put("cost", String.valueOf(cost));
            placeholders.put("points", String.valueOf(edPlayer.getRebirthPoints()));
            MessageUtil.send(player, "rebirth.not-enough-points", placeholders);
            return true;
        }

        // Purchase upgrade
        edPlayer.removeRebirthPoints(cost);
        edPlayer.addRebirthUpgrade(upgradeType, 1);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("upgrade", upgradeType);
        placeholders.put("level", String.valueOf(edPlayer.getRebirthUpgrade(upgradeType)));
        MessageUtil.send(player, "rebirth.upgrade-success", placeholders);

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("info", "perform", "upgrade"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("upgrade")) {
            completions.addAll(Arrays.asList("souls", "essence", "enchant", "damage"));
        }

        return completions;
    }
}
