package es.celestial.celestialdungeons.command;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.manager.BoosterManager;
import es.celestial.celestialdungeons.manager.BoosterManager.Booster;
import es.celestial.celestialdungeons.manager.BoosterManager.BoosterType;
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
import java.util.Map;

/**
 * Booster command
 * /boosters <list|give|remove>
 */
public class BoosterCommand implements CommandExecutor, TabCompleter {

    private final CelestialDungeons plugin;

    public BoosterCommand(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            MessageUtil.send(sender, "player-only");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            // Open boosters GUI
            plugin.getGuiManager().openBoostersGui(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "list":
                return handleList(player);

            case "give":
                return handleGive(sender, args);

            case "remove":
                return handleRemove(sender, args);

            default:
                MessageUtil.send(player, "errors.command-error");
                return true;
        }
    }

    /**
     * Handle list command
     */
    private boolean handleList(Player player) {
        if (!player.hasPermission("CelestialDungeons.boosters.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        Map<BoosterType, Booster> boosters = plugin.getBoosterManager().getActiveBoosters(player.getUniqueId());

        if (boosters.isEmpty()) {
            MessageUtil.sendRaw(player, MessageUtil.getMessage("boosters.list-empty"));
            return true;
        }

        List<String> messages = new ArrayList<>();
        messages.add(MessageUtil.getMessage("boosters.list-header"));

        for (Map.Entry<BoosterType, Booster> entry : boosters.entrySet()) {
            Booster booster = entry.getValue();
            messages.add(MessageUtil.getMessage("boosters.list-entry")
                .replace("{booster}", booster.getType().getDisplayName())
                .replace("{multiplier}", String.valueOf(booster.getMultiplier()))
                .replace("{time_left}", MessageUtil.formatDuration(booster.getTimeLeft())));
        }

        MessageUtil.sendList(player, messages);
        return true;
    }

    /**
     * Handle give command
     * /boosters give <player> <type> <multiplier> <duration>
     */
    private boolean handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("CelestialDungeons.boosters.give")) {
            MessageUtil.send(sender, "no-permission");
            return true;
        }

        if (args.length < 5) {
            MessageUtil.sendRaw(sender, "&cUsage: /boosters give <player> <type> <multiplier> <duration>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            MessageUtil.send(sender, "errors.invalid-player", "player", args[1]);
            return true;
        }

        BoosterType type;
        try {
            type = BoosterType.valueOf(args[2].toUpperCase());
        } catch (IllegalArgumentException e) {
            MessageUtil.sendRaw(sender, "&cInvalid booster type! Valid types: XP, DAMAGE, CURRENCY, DROP_RATE");
            return true;
        }

        double multiplier;
        try {
            multiplier = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            MessageUtil.send(sender, "errors.invalid-number", "input", args[3]);
            return true;
        }

        long duration;
        try {
            duration = Long.parseLong(args[4]);
        } catch (NumberFormatException e) {
            MessageUtil.send(sender, "errors.invalid-number", "input", args[4]);
            return true;
        }

        plugin.getBoosterManager().activateBooster(target.getUniqueId(), type, multiplier, duration);
        MessageUtil.sendRaw(sender, "&aGave " + type.getDisplayName() + " (" + multiplier + "x, " + duration + "s) to " + target.getName());

        return true;
    }

    /**
     * Handle remove command
     * /boosters remove <player> <type>
     */
    private boolean handleRemove(CommandSender sender, String[] args) {
        if (!sender.hasPermission("CelestialDungeons.boosters.give")) {
            MessageUtil.send(sender, "no-permission");
            return true;
        }

        if (args.length < 3) {
            MessageUtil.sendRaw(sender, "&cUsage: /boosters remove <player> <type>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            MessageUtil.send(sender, "errors.invalid-player", "player", args[1]);
            return true;
        }

        BoosterType type;
        try {
            type = BoosterType.valueOf(args[2].toUpperCase());
        } catch (IllegalArgumentException e) {
            MessageUtil.sendRaw(sender, "&cInvalid booster type! Valid types: XP, DAMAGE, CURRENCY, DROP_RATE");
            return true;
        }

        plugin.getBoosterManager().removeBooster(target.getUniqueId(), type);
        MessageUtil.sendRaw(sender, "&aRemoved " + type.getDisplayName() + " from " + target.getName());

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("list", "give", "remove"));
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("remove"))) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                completions.add(player.getName());
            }
        } else if (args.length == 3 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("remove"))) {
            completions.addAll(Arrays.asList("XP", "DAMAGE", "CURRENCY", "DROP_RATE"));
        }

        return completions;
    }
}
