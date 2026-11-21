package net.celestialmc.dungeons.command;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.util.LocationRef;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** /dcadmin - economy, progression, boosters and in-game zone editing. */
public final class AdminCommand implements TabExecutor {

    private static final List<String> ZONE_SUBS = List.of("create", "setspawn", "addmobspawn", "removemobspawn", "setboss", "list");
    private static final List<String> ROOT_SUBS = List.of("reload", "give", "take", "set", "setlevel", "setrebirth", "setenchant",
            "booster", "zone", "create", "setspawn", "addmobspawn", "removemobspawn", "setboss", "setlobby", "info");

    private final CelestialDungeons plugin;

    public AdminCommand(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    private boolean lacks(CommandSender sender, String node) {
        if (sender.hasPermission("dungeons.admin." + node)) return false;
        plugin.messages().send(sender, "general.no-permission");
        return true;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            plugin.messages().send(sender, "admin.help");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                if (lacks(sender, "reload")) return true;
                long start = System.currentTimeMillis();
                plugin.reloadAll();
                plugin.messages().send(sender, "admin.reloaded", "ms", String.valueOf(System.currentTimeMillis() - start));
            }
            case "info" -> {
                if (lacks(sender, "reload")) return true;
                plugin.messages().send(sender, "admin.info",
                        "zones", String.valueOf(plugin.dungeons().all().size()),
                        "sessions", String.valueOf(plugin.dungeons().sessionCount()),
                        "mobs", String.valueOf(plugin.mobs().count()),
                        "enchants", String.valueOf(plugin.enchants().all().size()),
                        "storage", plugin.data().isMysql() ? "MySQL" : "SQLite");
            }
            case "give", "take", "set" -> {
                if (!lacks(sender, "economy")) currency(sender, sub, args);
            }
            case "setlevel" -> {
                if (!lacks(sender, "progress")) setLevel(sender, args);
            }
            case "setrebirth" -> {
                if (!lacks(sender, "progress")) setRebirth(sender, args);
            }
            case "setenchant" -> {
                if (!lacks(sender, "progress")) setEnchant(sender, args);
            }
            case "booster" -> {
                if (!lacks(sender, "booster")) booster(sender, args);
            }
            case "zone" -> {
                if (!lacks(sender, "zones")) zone(sender, Arrays.copyOfRange(args, 1, args.length));
            }
            case "create", "setspawn", "addmobspawn", "removemobspawn", "setboss" -> {
                if (!lacks(sender, "zones")) zone(sender, args);
            }
            case "setlobby" -> {
                if (lacks(sender, "zones")) return true;
                if (!(sender instanceof Player player)) {
                    plugin.messages().send(sender, "general.players-only");
                    return true;
                }
                plugin.getConfig().set("lobby", LocationRef.of(player.getLocation()).serialize());
                plugin.saveConfig();
                plugin.messages().send(sender, "admin.lobby-set");
            }
            default -> plugin.messages().send(sender, "admin.help");
        }
        return true;
    }

    /** Runs the change on the (possibly offline) profile and reports the outcome to the sender. */
    private void modify(CommandSender sender, String target, Consumer<PlayerData> action, Consumer<PlayerData> success) {
        plugin.data().modify(target, action, data -> {
            if (data == null) {
                plugin.messages().send(sender, "general.unknown-player", "player", target);
                return;
            }
            Player online = Bukkit.getPlayer(data.uuid());
            if (online != null) plugin.swords().update(online);
            success.accept(data);
        });
    }

    private void currency(CommandSender sender, String sub, String[] args) {
        if (args.length < 4) {
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin " + sub + " <player> <currency> <amount>");
            return;
        }
        String currency = args[2].toLowerCase(Locale.ROOT);
        double amount = NumberFormatter.parse(args[3]);
        if (!plugin.currencies().exists(currency)) {
            plugin.messages().send(sender, "admin.unknown-currency", "currency", args[2], "currencies", String.join(", ", plugin.currencies().ids()));
            return;
        }
        if (Double.isNaN(amount) || amount < 0) {
            plugin.messages().send(sender, "general.invalid-number", "input", args[3]);
            return;
        }
        modify(sender, args[1], data -> {
            switch (sub) {
                case "give" -> data.add(currency, amount);
                case "take" -> data.setBalance(currency, Math.max(0, data.balance(currency) - amount));
                default -> data.setBalance(currency, amount);
            }
        }, data -> plugin.messages().send(sender, "admin.currency-" + sub, "player", data.name(),
                "amount", plugin.currencies().display(currency, amount),
                "balance", plugin.currencies().display(currency, data.balance(currency))));
    }

    private Integer integer(CommandSender sender, String input) {
        try {
            int value = Integer.parseInt(input);
            if (value >= 0) return value;
        } catch (NumberFormatException ignored) {
            // reported below
        }
        plugin.messages().send(sender, "general.invalid-number", "input", input);
        return null;
    }

    private void setLevel(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin setlevel <player> <level>");
            return;
        }
        Integer level = integer(sender, args[2]);
        if (level == null) return;
        modify(sender, args[1], data -> plugin.levels().setLevel(data, level),
                data -> plugin.messages().send(sender, "admin.level-set", "player", data.name(), "level", String.valueOf(data.level())));
    }

    private void setRebirth(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin setrebirth <player> <rebirths>");
            return;
        }
        Integer rebirths = integer(sender, args[2]);
        if (rebirths == null) return;
        modify(sender, args[1], data -> data.setRebirths(rebirths),
                data -> plugin.messages().send(sender, "admin.rebirth-set", "player", data.name(), "rebirths", String.valueOf(data.rebirths())));
    }

    private void setEnchant(CommandSender sender, String[] args) {
        if (args.length < 4) {
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin setenchant <player> <enchant> <level>");
            return;
        }
        Enchant enchant = plugin.enchants().get(args[2]);
        if (enchant == null) {
            plugin.messages().send(sender, "admin.unknown-enchant", "enchant", args[2]);
            return;
        }
        Integer level = integer(sender, args[3]);
        if (level == null) return;
        int clamped = Math.min(level, enchant.maxLevel());
        modify(sender, args[1], data -> data.setEnchantLevel(enchant.id(), clamped),
                data -> plugin.messages().send(sender, "admin.enchant-set", "player", data.name(),
                        "enchant", enchant.displayName(), "level", String.valueOf(clamped)));
    }

    private void booster(CommandSender sender, String[] args) {
        if (args.length >= 3 && args[1].equalsIgnoreCase("clear")) {
            if (args[2].equalsIgnoreCase("global")) {
                plugin.boosters().clearGlobal();
                plugin.messages().send(sender, "admin.booster-cleared", "target", "global");
            } else {
                modify(sender, args[2], data -> data.boosters().clear(),
                        data -> plugin.messages().send(sender, "admin.booster-cleared", "target", data.name()));
            }
            return;
        }
        if (args.length < 6 || !args[1].equalsIgnoreCase("give")) {
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin booster give <player|global> <target> <multiplier> <duration>");
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin booster clear <player|global>");
            return;
        }
        String target = args[3].toLowerCase(Locale.ROOT);
        if (!plugin.boosters().validTarget(target)) {
            plugin.messages().send(sender, "admin.unknown-booster-target", "target", args[3], "targets", String.join(", ", boosterTargets()));
            return;
        }
        double multiplier = NumberFormatter.parse(args[4]);
        if (Double.isNaN(multiplier) || multiplier <= 1) {
            plugin.messages().send(sender, "admin.invalid-multiplier", "input", args[4]);
            return;
        }
        long duration = Text.parseDuration(args[5]);
        if (duration <= 0) {
            plugin.messages().send(sender, "admin.invalid-duration", "input", args[5]);
            return;
        }
        String multiplierText = NumberFormatter.format(multiplier);
        if (args[2].equalsIgnoreCase("global")) {
            plugin.boosters().giveGlobal(target, multiplier, duration, sender.getName());
            plugin.messages().send(sender, "admin.booster-given", "player", "global", "multiplier", multiplierText,
                    "target", plugin.boosters().targetName(target), "time", Text.duration(duration));
        } else {
            modify(sender, args[2], data -> plugin.boosters().givePersonal(data, target, multiplier, duration, sender.getName()),
                    data -> plugin.messages().send(sender, "admin.booster-given", "player", data.name(), "multiplier", multiplierText,
                            "target", plugin.boosters().targetName(target), "time", Text.duration(duration)));
        }
    }

    private List<String> boosterTargets() {
        List<String> targets = new ArrayList<>(plugin.currencies().ids());
        targets.addAll(List.of("xp", "damage", "all"));
        return targets;
    }

    /** args[0] = create|setspawn|addmobspawn|removemobspawn|setboss|list, args[1] = zone id. */
    private void zone(CommandSender sender, String[] args) {
        if (args.length == 0) {
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin zone <" + String.join("|", ZONE_SUBS) + "> <zone>");
            return;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("list")) {
            for (Dungeon dungeon : plugin.dungeons().all()) {
                plugin.messages().send(sender, "admin.zone-list-line", "id", dungeon.id(), "zone", dungeon.displayName(),
                        "spawns", String.valueOf(dungeon.mobSpawns().size()), "mobs", String.valueOf(dungeon.mobs().size()),
                        "ready", plugin.messages().raw(dungeon.isReady() ? "words.yes" : "words.no"));
            }
            return;
        }
        if (!ZONE_SUBS.contains(sub) || args.length < 2) {
            plugin.messages().send(sender, "admin.usage", "usage", "/dcadmin " + (ZONE_SUBS.contains(sub) ? sub : "zone <action>") + " <zone>");
            return;
        }
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "general.players-only");
            return;
        }
        String id = args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("create")) {
            if (!id.matches("[a-z0-9_]{1,32}")) {
                plugin.messages().send(sender, "admin.zone-invalid-id");
            } else if (plugin.dungeons().get(id) != null) {
                plugin.messages().send(sender, "admin.zone-exists", "zone", id);
            } else if (plugin.dungeons().create(id, player.getLocation())) {
                plugin.messages().send(sender, "admin.zone-created", "zone", id);
            } else {
                plugin.messages().send(sender, "admin.zone-save-failed");
            }
            return;
        }
        if (plugin.dungeons().get(id) == null) {
            plugin.messages().send(sender, "dungeon.unknown", "zone", id);
            return;
        }
        switch (sub) {
            case "setspawn" -> plugin.messages().send(sender,
                    plugin.dungeons().setSpawn(id, player.getLocation()) ? "admin.zone-spawn-set" : "admin.zone-save-failed", "zone", id);
            case "addmobspawn" -> {
                int count = plugin.dungeons().addMobSpawn(id, player.getLocation());
                plugin.messages().send(sender, count > 0 ? "admin.zone-mobspawn-added" : "admin.zone-save-failed",
                        "zone", id, "count", String.valueOf(count));
            }
            case "removemobspawn" -> plugin.messages().send(sender,
                    plugin.dungeons().removeMobSpawn(id, player.getLocation()) ? "admin.zone-mobspawn-removed" : "admin.zone-mobspawn-none", "zone", id);
            case "setboss" -> {
                EntityType type = null;
                if (args.length > 2) {
                    try {
                        type = EntityType.valueOf(args[2].toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException ignored) {
                        // handled below
                    }
                    if (type == null || !type.isAlive() || !type.isSpawnable()) {
                        plugin.messages().send(sender, "admin.unknown-entity", "type", args[2]);
                        return;
                    }
                }
                plugin.messages().send(sender, plugin.dungeons().setBoss(id, player.getLocation(), type) ? "admin.zone-boss-set" : "admin.zone-save-failed", "zone", id);
            }
            default -> plugin.messages().send(sender, "admin.help");
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("dungeons.admin")) return List.of();
        if (args.length == 1) return PlayerCommands.filter(ROOT_SUBS, args[0]);
        String sub = args[0].toLowerCase(Locale.ROOT);
        String last = args[args.length - 1];
        switch (sub) {
            case "give", "take", "set" -> {
                if (args.length == 2) return players(last);
                if (args.length == 3) return PlayerCommands.filter(plugin.currencies().ids(), last);
                if (args.length == 4) return PlayerCommands.filter(List.of("100", "1K", "1M", "1B"), last);
            }
            case "setlevel", "setrebirth" -> {
                if (args.length == 2) return players(last);
                if (args.length == 3) return PlayerCommands.filter(List.of("1", "10", "100"), last);
            }
            case "setenchant" -> {
                if (args.length == 2) return players(last);
                if (args.length == 3) {
                    List<String> ids = new ArrayList<>();
                    for (Enchant enchant : plugin.enchants().all()) ids.add(enchant.id());
                    return PlayerCommands.filter(ids, last);
                }
                if (args.length == 4) return PlayerCommands.filter(List.of("0", "1", "10", "100"), last);
            }
            case "booster" -> {
                if (args.length == 2) return PlayerCommands.filter(List.of("give", "clear"), last);
                if (args.length == 3) {
                    List<String> names = new ArrayList<>(players(""));
                    names.add("global");
                    return PlayerCommands.filter(names, last);
                }
                if (!args[1].equalsIgnoreCase("give")) return List.of();
                if (args.length == 4) return PlayerCommands.filter(boosterTargets(), last);
                if (args.length == 5) return PlayerCommands.filter(List.of("1.5", "2", "3"), last);
                if (args.length == 6) return PlayerCommands.filter(List.of("15m", "30m", "1h", "1d"), last);
            }
            case "zone" -> {
                if (args.length == 2) return PlayerCommands.filter(ZONE_SUBS, last);
                return zoneArgs(args[1].toLowerCase(Locale.ROOT), args.length - 1, last);
            }
            case "create", "setspawn", "addmobspawn", "removemobspawn", "setboss" -> {
                return zoneArgs(sub, args.length, last);
            }
            default -> {
            }
        }
        return List.of();
    }

    /** @param position 2 = the zone id argument, 3 = the optional entity type of setboss */
    private List<String> zoneArgs(String sub, int position, String last) {
        if (position == 2 && !sub.equals("create") && !sub.equals("list")) {
            List<String> ids = new ArrayList<>();
            for (Dungeon dungeon : plugin.dungeons().all()) ids.add(dungeon.id());
            return PlayerCommands.filter(ids, last);
        }
        if (position == 3 && sub.equals("setboss")) {
            List<String> types = new ArrayList<>();
            for (EntityType type : EntityType.values()) {
                if (type.isAlive() && type.isSpawnable()) types.add(type.name().toLowerCase(Locale.ROOT));
            }
            return PlayerCommands.filter(types, last);
        }
        return List.of();
    }

    private List<String> players(String prefix) {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) names.add(player.getName());
        return PlayerCommands.filter(names, prefix);
    }
}
