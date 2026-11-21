package net.celestialmc.dungeons.command;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.gui.TopMenu;
import net.celestialmc.dungeons.leaderboard.TopEntry;
import net.celestialmc.dungeons.util.NumberFormatter;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /dungeons, /dungeon, /enchants, /rebirth, /autofight, /boosters, /stats and /dtop. */
public final class PlayerCommands implements TabExecutor {

    private final CelestialDungeons plugin;

    public PlayerCommands(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    static List<String> filter(Iterable<String> options, String prefix) {
        List<String> result = new ArrayList<>();
        String lower = prefix.toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) result.add(option);
        }
        return result;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("dtop") && !(sender instanceof Player)) {
            printTop(sender, args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "kills");
            return true;
        }
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.players-only");
            return true;
        }
        PlayerData data = plugin.data().get(player);
        if (data == null) {
            plugin.messages().send(player, "general.data-not-loaded");
            return true;
        }
        switch (name) {
            case "dungeons" -> plugin.guis().open(player, "main");
            case "enchants" -> plugin.guis().open(player, "enchants");
            case "boosters" -> plugin.guis().open(player, "boosters");
            case "dungeon" -> dungeon(player, args);
            case "rebirth" -> rebirth(player, data, args);
            case "autofight" -> autofight(player);
            case "stats" -> stats(player, args);
            case "dtop" -> {
                if (args.length == 0) {
                    plugin.guis().open(player, "top");
                } else if (plugin.leaderboards().isType(args[0].toLowerCase(Locale.ROOT))) {
                    plugin.guis().openTop(player, args[0]);
                } else {
                    plugin.messages().send(player, "top.unknown-type", "types", String.join(", ", plugin.leaderboards().types()));
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void dungeon(Player player, String[] args) {
        if (args.length == 0) {
            plugin.guis().open(player, "zones");
            return;
        }
        if (args[0].equalsIgnoreCase("leave")) {
            if (plugin.dungeons().session(player) == null) {
                plugin.messages().send(player, "dungeon.not-inside");
                return;
            }
            plugin.dungeons().leave(player, DungeonLeaveEvent.Reason.COMMAND, true);
            plugin.messages().send(player, "dungeon.left");
            return;
        }
        Dungeon dungeon = plugin.dungeons().get(args[0]);
        if (dungeon == null) {
            plugin.messages().send(player, "dungeon.unknown", "zone", args[0]);
            return;
        }
        plugin.dungeons().enter(player, dungeon);
    }

    private void rebirth(Player player, PlayerData data, String[] args) {
        if (args.length == 0) {
            plugin.guis().open(player, "rebirth");
        } else if (args[0].equalsIgnoreCase("confirm")) {
            plugin.rebirths().rebirth(player, false);
        } else if (args[0].equalsIgnoreCase("auto")) {
            if (!player.hasPermission("dungeons.autorebirth")) {
                plugin.messages().send(player, "general.no-permission");
                return;
            }
            data.setAutoRebirth(!data.autoRebirth());
            plugin.messages().send(player, data.autoRebirth() ? "rebirth.auto-enabled" : "rebirth.auto-disabled");
        } else {
            plugin.messages().send(player, "rebirth.usage");
        }
    }

    private void autofight(Player player) {
        boolean enabled = plugin.autofight().toggle(player);
        if (enabled) {
            plugin.messages().send(player, "autofight.enabled",
                    "interval", String.valueOf(plugin.autofight().interval(player)),
                    "range", NumberFormatter.format(plugin.autofight().range(player)));
        } else {
            plugin.messages().send(player, "autofight.disabled");
        }
    }

    private void stats(Player player, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase(player.getName())) {
            plugin.guis().open(player, "stats");
            return;
        }
        if (!player.hasPermission("dungeons.stats.others")) {
            plugin.messages().send(player, "general.no-permission");
            return;
        }
        String target = args[0];
        // Offline profiles are read on the database thread; the callback is back on the main thread.
        plugin.data().lookup(target, found -> {
            if (!player.isOnline()) return;
            if (found == null) {
                plugin.messages().send(player, "general.unknown-player", "player", target);
                return;
            }
            plugin.guis().open(player, "stats", found);
        });
    }

    private void printTop(CommandSender sender, String type) {
        if (!plugin.leaderboards().isType(type)) {
            plugin.messages().send(sender, "top.unknown-type", "types", String.join(", ", plugin.leaderboards().types()));
            return;
        }
        plugin.messages().send(sender, "top.header", "type", TopMenu.typeName(plugin, type));
        List<TopEntry> entries = plugin.leaderboards().top(type);
        for (int i = 0; i < Math.min(10, entries.size()); i++) {
            plugin.messages().send(sender, "top.line", "position", String.valueOf(i + 1), "player", entries.get(i).name(),
                    "value", NumberFormatter.format(entries.get(i).value()));
        }
        if (entries.isEmpty()) plugin.messages().send(sender, "top.empty");
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length != 1) return List.of();
        return switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "dungeon" -> {
                List<String> options = new ArrayList<>();
                for (Dungeon dungeon : plugin.dungeons().all()) options.add(dungeon.id());
                options.add("leave");
                yield filter(options, args[0]);
            }
            case "rebirth" -> filter(List.of("confirm", "auto"), args[0]);
            case "dtop" -> filter(plugin.leaderboards().types(), args[0]);
            case "stats" -> {
                if (!sender.hasPermission("dungeons.stats.others")) yield List.of();
                List<String> names = new ArrayList<>();
                for (Player online : Bukkit.getOnlinePlayers()) names.add(online.getName());
                yield filter(names, args[0]);
            }
            default -> List.of();
        };
    }
}
