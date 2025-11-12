package es.celestial.celestialdungeons.command;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Main command for CelestialDungeons
 * /CelestialDungeons <reload|help|debug>
 */
public class MainCommand implements CommandExecutor, TabCompleter {

    private final CelestialDungeons plugin;

    public MainCommand(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "reload":
                return handleReload(sender);

            case "debug":
                return handleDebug(sender);

            case "help":
                sendHelp(sender);
                return true;

            default:
                MessageUtil.send(sender, "errors.command-error");
                return true;
        }
    }

    /**
     * Handle reload command
     */
    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("CelestialDungeons.admin")) {
            MessageUtil.send(sender, "no-permission");
            return true;
        }

        plugin.reload();
        MessageUtil.send(sender, "reload-success");
        return true;
    }

    /**
     * Handle debug command
     */
    private boolean handleDebug(CommandSender sender) {
        if (!sender.hasPermission("CelestialDungeons.admin")) {
            MessageUtil.send(sender, "no-permission");
            return true;
        }

        boolean newState = !plugin.isDebugMode();
        plugin.setDebugMode(newState);

        if (newState) {
            MessageUtil.send(sender, "debug-enabled");
        } else {
            MessageUtil.send(sender, "debug-disabled");
        }

        return true;
    }

    /**
     * Send help message
     */
    private void sendHelp(CommandSender sender) {
        List<String> messages = new ArrayList<>();
        messages.add(MessageUtil.getMessage("help.header"));
        messages.add(MessageUtil.getMessage("help.CelestialDungeons"));
        messages.add(MessageUtil.getMessage("help.CelestialDungeons-debug"));
        messages.add(MessageUtil.getMessage("help.zones-join"));
        messages.add(MessageUtil.getMessage("help.zones-leave"));
        messages.add(MessageUtil.getMessage("help.zones-list"));
        messages.add(MessageUtil.getMessage("help.boosters-list"));
        messages.add(MessageUtil.getMessage("help.footer"));

        MessageUtil.sendList(sender, messages);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("reload", "debug", "help"));
        }

        return completions;
    }
}
