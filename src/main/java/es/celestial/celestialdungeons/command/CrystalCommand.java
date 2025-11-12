package es.celestial.celestialdungeons.command;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Crystal command
 * /crystals <give|list>
 */
public class CrystalCommand implements CommandExecutor, TabCompleter {

    private final CelestialDungeons plugin;

    public CrystalCommand(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            MessageUtil.sendRaw(sender, "&cUsage: /crystals <give|list>");
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "give":
                return handleGive(sender, args);

            case "list":
                return handleList(sender, args);

            default:
                MessageUtil.send(sender, "errors.command-error");
                return true;
        }
    }

    /**
     * Handle give command
     * /crystals give <player> <type> <amount>
     */
    private boolean handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("CelestialDungeons.crystals.give")) {
            MessageUtil.send(sender, "no-permission");
            return true;
        }

        if (args.length < 4) {
            MessageUtil.sendRaw(sender, "&cUsage: /crystals give <player> <type> <amount>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            MessageUtil.send(sender, "errors.invalid-player", "player", args[1]);
            return true;
        }

        String crystalType = args[2];

        int amount;
        try {
            amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            MessageUtil.send(sender, "errors.invalid-number", "input", args[3]);
            return true;
        }

        plugin.getCrystalManager().addCrystals(target.getUniqueId(), crystalType, amount);
        MessageUtil.sendRaw(sender, "&aGave " + amount + " " + crystalType + " crystals to " + target.getName());
        MessageUtil.sendRaw(target, "&aYou received " + amount + " " + crystalType + " crystals!");

        return true;
    }

    /**
     * Handle list command
     * /crystals list [player]
     */
    private boolean handleList(CommandSender sender, String[] args) {
        if (!sender.hasPermission("CelestialDungeons.crystals.use")) {
            MessageUtil.send(sender, "no-permission");
            return true;
        }

        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                MessageUtil.send(sender, "errors.invalid-player", "player", args[1]);
                return true;
            }
        } else {
            if (!(sender instanceof Player)) {
                MessageUtil.send(sender, "player-only");
                return true;
            }
            target = (Player) sender;
        }

        MessageUtil.sendRaw(sender, "&6&m          &r &e&lCrystals &6&m          ");
        MessageUtil.sendRaw(sender, "&ePlayer: &f" + target.getName());

        java.util.Map<String, Integer> crystals = plugin.getCrystalManager().getAllCrystals(target.getUniqueId());
        if (crystals.isEmpty()) {
            MessageUtil.sendRaw(sender, "&7No crystals");
        } else {
            for (java.util.Map.Entry<String, Integer> entry : crystals.entrySet()) {
                MessageUtil.sendRaw(sender, "&8• &e" + entry.getKey() + "&7: &f" + entry.getValue());
            }
        }

        MessageUtil.sendRaw(sender, "&6&m                                    ");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("give", "list"));
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("list"))) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                completions.add(player.getName());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            completions.addAll(Arrays.asList("attack", "defense", "speed", "health"));
        }

        return completions;
    }
}
