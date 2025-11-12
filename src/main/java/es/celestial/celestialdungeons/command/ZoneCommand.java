package es.celestial.celestialdungeons.command;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.Zone;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Zone command
 * /zones <join|leave|list|info>
 */
public class ZoneCommand implements CommandExecutor, TabCompleter {

    private final CelestialDungeons plugin;

    public ZoneCommand(CelestialDungeons plugin) {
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
            // Open zones GUI
            plugin.getGuiManager().openZonesGui(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "join":
                return handleJoin(player, args);

            case "leave":
                return handleLeave(player);

            case "list":
                return handleList(player);

            case "info":
                return handleInfo(player, args);

            default:
                MessageUtil.send(player, "errors.command-error");
                return true;
        }
    }

    /**
     * Handle join command
     */
    private boolean handleJoin(Player player, String[] args) {
        if (!player.hasPermission("CelestialDungeons.zones.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        if (args.length < 2) {
            MessageUtil.sendRaw(player, "&cUsage: /zones join <zone>");
            return true;
        }

        String zoneId = args[1];
        plugin.getZoneManager().joinZone(player, zoneId);
        return true;
    }

    /**
     * Handle leave command
     */
    private boolean handleLeave(Player player) {
        if (!player.hasPermission("CelestialDungeons.zones.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        plugin.getZoneManager().leaveZone(player);
        return true;
    }

    /**
     * Handle list command
     */
    private boolean handleList(Player player) {
        if (!player.hasPermission("CelestialDungeons.zones.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        List<String> messages = new ArrayList<>();
        messages.add(MessageUtil.getMessage("zones.list-header"));

        for (Zone zone : plugin.getZoneManager().getAllZones()) {
            if (!zone.isEnabled()) {
                continue;
            }

            messages.add(MessageUtil.getMessage("zones.list-entry")
                .replace("{zone}", zone.getDisplayName())
                .replace("{description}", zone.getDescription()));
        }

        messages.add(MessageUtil.getMessage("zones.list-footer"));
        MessageUtil.sendList(player, messages);
        return true;
    }

    /**
     * Handle info command
     */
    private boolean handleInfo(Player player, String[] args) {
        if (!player.hasPermission("CelestialDungeons.zones.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        if (args.length < 2) {
            MessageUtil.sendRaw(player, "&cUsage: /zones info <zone>");
            return true;
        }

        String zoneId = args[1];
        Zone zone = plugin.getZoneManager().getZone(zoneId);

        if (zone == null) {
            MessageUtil.send(player, "zones.zone-not-found", "zone", zoneId);
            return true;
        }

        List<String> messages = new ArrayList<>();
        messages.add(MessageUtil.getMessage("zones.info-header"));
        messages.add(MessageUtil.getMessage("zones.info-name")
            .replace("{zone}", zone.getDisplayName()));
        messages.add(MessageUtil.getMessage("zones.info-description")
            .replace("{description}", zone.getDescription()));
        messages.add(MessageUtil.getMessage("zones.info-stages")
            .replace("{stages}", String.valueOf(zone.getStages().size())));

        MessageUtil.sendList(player, messages);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("join", "leave", "list", "info"));
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("join") || args[0].equalsIgnoreCase("info"))) {
            for (Zone zone : plugin.getZoneManager().getAllZones()) {
                if (zone.isEnabled()) {
                    completions.add(zone.getId());
                }
            }
        }

        return completions;
    }
}
