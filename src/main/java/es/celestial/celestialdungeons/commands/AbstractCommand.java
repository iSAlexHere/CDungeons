package es.celestial.celestialdungeons.commands;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for all commands using the annotation system
 */
public abstract class AbstractCommand implements CommandExecutor, TabCompleter {

    protected final CelestialDungeons plugin;

    public AbstractCommand(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
        return CommandProcessor.processCommand(this, sender, command, label, args);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, org.bukkit.command.Command command, String alias, String[] args) {
        return CommandProcessor.processTabComplete(this, sender, command, alias, args);
    }

    /**
     * Send a message to the sender
     */
    protected void sendMessage(CommandSender sender, String message) {
        if (message != null && !message.isEmpty()) {
            sender.sendMessage(MessageUtil.colorize(message));
        }
    }

    /**
     * Send a message from messages.yml
     */
    protected void sendMessageKey(CommandSender sender, String key) {
        String message = MessageUtil.getMessage(key);
        sendMessage(sender, message);
    }

    /**
     * Send a message with placeholders
     */
    protected void sendMessageKey(CommandSender sender, String key, String... placeholders) {
        // Convert String[] to Map
        java.util.Map<String, String> placeholderMap = new java.util.HashMap<>();
        for (int i = 0; i < placeholders.length - 1; i += 2) {
            placeholderMap.put(placeholders[i], placeholders[i + 1]);
        }
        String message = MessageUtil.getMessage(key, placeholderMap);
        sendMessage(sender, message);
    }

    /**
     * Check if sender has permission
     */
    protected boolean hasPermission(CommandSender sender, String permission) {
        if (permission == null || permission.isEmpty()) {
            return true;
        }
        return sender.hasPermission(permission);
    }

    /**
     * Check if sender is a player
     */
    protected boolean isPlayer(CommandSender sender) {
        return sender instanceof Player;
    }

    /**
     * Get sender as player
     */
    protected Player getPlayer(CommandSender sender) {
        return (Player) sender;
    }
}
