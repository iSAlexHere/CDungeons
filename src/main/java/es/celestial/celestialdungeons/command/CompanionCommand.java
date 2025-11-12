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
import java.util.List;
import java.util.UUID;

/**
 * Companion command
 * /companions [gui|info|fuse]
 */
public class CompanionCommand implements CommandExecutor, TabCompleter {

    private final CelestialDungeons plugin;

    public CompanionCommand(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            MessageUtil.send(sender, "player-only");
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("celestialdungeons.companions.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            // Open companion GUI
            plugin.getGuiManager().openCompanionGui(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "gui":
            case "menu":
                return handleGui(player);

            case "info":
            case "list":
                return handleInfo(player);

            case "fuse":
            case "fusion":
            case "merge":
                return handleFuse(player, args);

            default:
                MessageUtil.sendRaw(player, "&cUsage: /companions [gui|info|fuse <id1> <id2>]");
                return true;
        }
    }

    /**
     * Handle GUI command
     */
    private boolean handleGui(Player player) {
        plugin.getGuiManager().openCompanionGui(player);
        return true;
    }

    /**
     * Handle info command - show companion list
     */
    private boolean handleInfo(Player player) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return false;

        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&e&l========== COMPANIONS ==========");
        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&eTotal Companions: &f" + edPlayer.getCompanions().size() + "/" +
            edPlayer.getCompanionSlots());
        MessageUtil.sendRaw(player, "&eActive Multiplier: &a+" +
            String.format("%.2f", (edPlayer.getCompanionMoneyMultiplier() - 1.0)) + "x Money");
        MessageUtil.sendRaw(player, "");

        if (edPlayer.getCompanions().isEmpty()) {
            MessageUtil.sendRaw(player, "&7You don't have any companions yet!");
            MessageUtil.sendRaw(player, "&7Kill mobs to get companion eggs!");
        } else {
            MessageUtil.sendRaw(player, "&eYour Companions:");
            MessageUtil.sendRaw(player, "");

            int count = 1;
            for (es.celestial.celestialdungeons.model.Companion companion : edPlayer.getCompanions().values()) {
                String active = companion.isActive() ? " &a&l✔ ACTIVE" : "";
                MessageUtil.sendRaw(player, "&f" + count + ". " + companion.getDisplayName() + active);
                MessageUtil.sendRaw(player, "   &7Level: &f" + companion.getLevel() +
                    " &8| &7Multiplier: &a+" + String.format("%.2f", companion.getMoneyMultiplier()) + "x");
                MessageUtil.sendRaw(player, "   &8ID: " + companion.getCompanionId().toString().substring(0, 8));
                count++;
            }
        }

        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&7Use &e/companions gui &7to manage your companions!");
        MessageUtil.sendRaw(player, "&e&l================================");
        MessageUtil.sendRaw(player, "");

        return true;
    }

    /**
     * Handle fuse command - fuse two companions
     * /companions fuse <id1> <id2>
     */
    private boolean handleFuse(Player player, String[] args) {
        if (args.length < 3) {
            MessageUtil.sendRaw(player, "&cUsage: /companions fuse <id1> <id2>");
            MessageUtil.sendRaw(player, "&7Use &e/companions info &7to see companion IDs");
            return true;
        }

        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return false;

        String id1Str = args[1];
        String id2Str = args[2];

        // Find companions by partial ID match
        UUID companionId1 = findCompanionByPartialId(edPlayer, id1Str);
        UUID companionId2 = findCompanionByPartialId(edPlayer, id2Str);

        if (companionId1 == null) {
            MessageUtil.sendRaw(player, "&cCouldn't find companion with ID: " + id1Str);
            return true;
        }

        if (companionId2 == null) {
            MessageUtil.sendRaw(player, "&cCouldn't find companion with ID: " + id2Str);
            return true;
        }

        if (companionId1.equals(companionId2)) {
            MessageUtil.sendRaw(player, "&cYou can't fuse a companion with itself!");
            return true;
        }

        // Try to fuse
        boolean success = plugin.getCompanionManager().fuseCompanions(player, companionId1, companionId2);

        if (success) {
            // Show title
            plugin.getTitleManager().sendTitle(player, "&6&lCOMPANIONS FUSED!",
                "&eYour companion has been upgraded!", 10, 50, 10);
        }

        return true;
    }

    /**
     * Find companion by partial ID
     */
    private UUID findCompanionByPartialId(EdPlayer edPlayer, String partialId) {
        for (UUID id : edPlayer.getCompanions().keySet()) {
            if (id.toString().startsWith(partialId) ||
                id.toString().substring(0, 8).equals(partialId)) {
                return id;
            }
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("gui", "info", "fuse"));
        }

        return completions;
    }
}
