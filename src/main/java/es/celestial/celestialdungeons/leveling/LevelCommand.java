package es.celestial.celestialdungeons.leveling;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.commands.AbstractCommand;
import es.celestial.celestialdungeons.commands.annotations.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command for managing player levels and experience
 */
@Command(
    name = "edlevel",
    aliases = {"edlvl", "edxp"},
    description = "Manage player levels and XP",
    permission = "CelestialDungeons.level"
)
public class LevelCommand extends AbstractCommand {

    public LevelCommand(CelestialDungeons plugin) {
        super(plugin);
    }

    @CommandBase
    public void onBase(CommandSender sender) {
        sendMessage(sender, "§7§m                                  ");
        sendMessage(sender, "§6EdDungeons Level Commands");
        sendMessage(sender, "");
        sendMessage(sender, "§7- §6/edlevel check <player> §7- §eCheck level");
        sendMessage(sender, "§7- §6/edlevel set <player> <level> §7- §eSet level");
        sendMessage(sender, "§7- §6/edlevel add <player> <levels> §7- §eAdd levels");
        sendMessage(sender, "§7- §6/edlevel remove <player> <levels> §7- §eRemove levels");
        sendMessage(sender, "§7- §6/edlevel addxp <player> <xp> §7- §eAdd XP");
        sendMessage(sender, "§7- §6/edlevel setxp <player> <xp> §7- §eSet XP");
        sendMessage(sender, "§7- §6/edlevel reset <player> §7- §eReset level and XP");
        sendMessage(sender, "§7§m                                  ");
    }

    @SubCommand(
        name = "check",
        aliases = {"info", "view"},
        description = "Check player level and XP",
        permission = "CelestialDungeons.level.check"
    )
    @CommandUsage("/edlevel check <player>")
    public void onCheck(CommandSender sender, @Arg(name = "player") String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        int level = plugin.getLevelingManager().getLevel(target.getUniqueId());
        double xp = plugin.getLevelingManager().getXP(target.getUniqueId());
        // TODO: implement getXPForLevel in LevelingManager
        // double xpForNext = plugin.getLevelingManager().getXPForLevel(level + 1);
        // double progress = (xp / xpForNext) * 100;

        sendMessage(sender, "§6Level info for §e" + target.getName() + "§6:");
        sendMessage(sender, "§7- §6Level§7: §e" + level);
        sendMessage(sender, "§7- §6XP§7: §e" + String.format("%.1f", xp));
        // sendMessage(sender, "§7- §6XP§7: §e" + String.format("%.1f", xp) + " / " + String.format("%.1f", xpForNext) + " §7(" + String.format("%.1f", progress) + "%)");
    }

    @SubCommand(
        name = "set",
        aliases = {"setlevel"},
        description = "Set player level",
        permission = "CelestialDungeons.level.set"
    )
    @CommandUsage("/edlevel set <player> <level>")
    public void onSet(CommandSender sender,
                     @Arg(name = "player") String playerName,
                     @Arg(name = "level") int level) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (level < 1) {
            sendMessage(sender, "§cLevel must be at least 1");
            return;
        }

        plugin.getLevelingManager().setLevel(target.getUniqueId(), level);
        sendMessage(sender, "§aSet §e" + target.getName() + "'s §alevel to §e" + level);

        if (target.isOnline()) {
            sendMessage(target, "§aYour level was set to §e" + level);
        }
    }

    @SubCommand(
        name = "add",
        aliases = {"addlevel", "give"},
        description = "Add levels to a player",
        permission = "CelestialDungeons.level.add"
    )
    @CommandUsage("/edlevel add <player> <levels>")
    public void onAdd(CommandSender sender,
                     @Arg(name = "player") String playerName,
                     @Arg(name = "levels") int levels) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (levels <= 0) {
            sendMessage(sender, "§cLevels must be greater than 0");
            return;
        }

        int currentLevel = plugin.getLevelingManager().getLevel(target.getUniqueId());
        plugin.getLevelingManager().setLevel(target.getUniqueId(), currentLevel + levels);

        sendMessage(sender, "§aAdded §e" + levels + " levels §ato §e" + target.getName() + " §7(now " + (currentLevel + levels) + ")");

        if (target.isOnline()) {
            sendMessage(target, "§aYou gained §e" + levels + " levels!");
        }
    }

    @SubCommand(
        name = "remove",
        aliases = {"take", "subtract"},
        description = "Remove levels from a player",
        permission = "CelestialDungeons.level.remove"
    )
    @CommandUsage("/edlevel remove <player> <levels>")
    public void onRemove(CommandSender sender,
                        @Arg(name = "player") String playerName,
                        @Arg(name = "levels") int levels) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (levels <= 0) {
            sendMessage(sender, "§cLevels must be greater than 0");
            return;
        }

        int currentLevel = plugin.getLevelingManager().getLevel(target.getUniqueId());
        int newLevel = Math.max(1, currentLevel - levels);

        plugin.getLevelingManager().setLevel(target.getUniqueId(), newLevel);

        sendMessage(sender, "§aRemoved §e" + levels + " levels §afrom §e" + target.getName() + " §7(now " + newLevel + ")");

        if (target.isOnline()) {
            sendMessage(target, "§cYou lost §e" + levels + " levels");
        }
    }

    @SubCommand(
        name = "addxp",
        aliases = {"givexp"},
        description = "Add XP to a player",
        permission = "CelestialDungeons.level.addxp"
    )
    @CommandUsage("/edlevel addxp <player> <xp>")
    public void onAddXP(CommandSender sender,
                       @Arg(name = "player") String playerName,
                       @Arg(name = "xp") double xp) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (xp <= 0) {
            sendMessage(sender, "§cXP must be greater than 0");
            return;
        }

        org.bukkit.entity.Player onlinePlayer = org.bukkit.Bukkit.getPlayer(target.getUniqueId());
        if (onlinePlayer != null) {
            plugin.getLevelingManager().addXP(onlinePlayer, xp);
        }
        sendMessage(sender, "§aAdded §e" + String.format("%.1f", xp) + " XP §ato §e" + target.getName());

        if (target.isOnline()) {
            sendMessage(target, "§aYou gained §e" + String.format("%.1f", xp) + " XP!");
        }
    }

    @SubCommand(
        name = "setxp",
        description = "Set player XP",
        permission = "CelestialDungeons.level.setxp"
    )
    @CommandUsage("/edlevel setxp <player> <xp>")
    public void onSetXP(CommandSender sender,
                       @Arg(name = "player") String playerName,
                       @Arg(name = "xp") double xp) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (xp < 0) {
            sendMessage(sender, "§cXP cannot be negative");
            return;
        }

        plugin.getLevelingManager().setXP(target.getUniqueId(), xp);
        sendMessage(sender, "§aSet §e" + target.getName() + "'s §aXP to §e" + String.format("%.1f", xp));

        if (target.isOnline()) {
            sendMessage(target, "§aYour XP was set to §e" + String.format("%.1f", xp));
        }
    }

    @SubCommand(
        name = "reset",
        description = "Reset player level and XP",
        permission = "CelestialDungeons.level.reset"
    )
    @CommandUsage("/edlevel reset <player>")
    public void onReset(CommandSender sender, @Arg(name = "player") String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        plugin.getLevelingManager().setLevel(target.getUniqueId(), 1);
        plugin.getLevelingManager().setXP(target.getUniqueId(), 0);

        sendMessage(sender, "§aReset level and XP for §e" + target.getName());

        if (target.isOnline()) {
            sendMessage(target, "§cYour level and XP were reset");
        }
    }
}
