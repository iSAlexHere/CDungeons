package es.celestial.celestialdungeons.currencies;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.commands.AbstractCommand;
import es.celestial.celestialdungeons.commands.annotations.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command for managing player currencies
 */
@Command(
    name = "edcurrency",
    aliases = {"edcur", "edmoney"},
    description = "Manage player currencies",
    permission = "CelestialDungeons.currency"
)
public class CurrencyCommand extends AbstractCommand {

    public CurrencyCommand(CelestialDungeons plugin) {
        super(plugin);
    }

    @CommandBase
    public void onBase(CommandSender sender) {
        sendMessage(sender, "§7§m                                  ");
        sendMessage(sender, "§6EdDungeons Currency Commands");
        sendMessage(sender, "");
        sendMessage(sender, "§7- §6/edcurrency balance <player> [currency] §7- §eCheck balance");
        sendMessage(sender, "§7- §6/edcurrency give <player> <currency> <amount> §7- §eGive currency");
        sendMessage(sender, "§7- §6/edcurrency take <player> <currency> <amount> §7- §eTake currency");
        sendMessage(sender, "§7- §6/edcurrency set <player> <currency> <amount> §7- §eSet currency");
        sendMessage(sender, "§7- §6/edcurrency reset <player> [currency] §7- §eReset currency");
        sendMessage(sender, "§7§m                                  ");
    }

    @SubCommand(
        name = "balance",
        aliases = {"bal", "check"},
        description = "Check player currency balance",
        permission = "CelestialDungeons.currency.balance"
    )
    @CommandUsage("/edcurrency balance <player> [currency]")
    public void onBalance(CommandSender sender,
                         @Arg(name = "player") String playerName,
                         @Arg(name = "currency", optional = true) @DefaultString("all") String currencyType) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (currencyType.equalsIgnoreCase("all")) {
            // Show all currencies
            sendMessage(sender, "§6Currency balance for §e" + target.getName() + "§6:");
            sendMessage(sender, "§7- §6Coins§7: §e" + plugin.getCurrencyManager().getCurrency(target.getUniqueId(), "coins"));
            sendMessage(sender, "§7- §6Tokens§7: §e" + plugin.getCurrencyManager().getCurrency(target.getUniqueId(), "tokens"));
            sendMessage(sender, "§7- §6Souls§7: §e" + plugin.getCurrencyManager().getCurrency(target.getUniqueId(), "souls"));
        } else {
            double amount = plugin.getCurrencyManager().getCurrency(target.getUniqueId(), currencyType);
            sendMessage(sender, "§6" + target.getName() + "'s " + currencyType + "§7: §e" + amount);
        }
    }

    @SubCommand(
        name = "give",
        aliases = {"add"},
        description = "Give currency to a player",
        permission = "CelestialDungeons.currency.give"
    )
    @CommandUsage("/edcurrency give <player> <currency> <amount>")
    public void onGive(CommandSender sender,
                      @Arg(name = "player") String playerName,
                      @Arg(name = "currency") String currencyType,
                      @Arg(name = "amount") double amount) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (amount <= 0) {
            sendMessage(sender, "§cAmount must be greater than 0");
            return;
        }

        plugin.getCurrencyManager().addCurrency(target.getUniqueId(), currencyType, amount);
        sendMessage(sender, "§aGave §e" + amount + " " + currencyType + " §ato §e" + target.getName());

        if (target.isOnline()) {
            sendMessage(target, "§aYou received §e" + amount + " " + currencyType);
        }
    }

    @SubCommand(
        name = "take",
        aliases = {"remove", "subtract"},
        description = "Take currency from a player",
        permission = "CelestialDungeons.currency.take"
    )
    @CommandUsage("/edcurrency take <player> <currency> <amount>")
    public void onTake(CommandSender sender,
                      @Arg(name = "player") String playerName,
                      @Arg(name = "currency") String currencyType,
                      @Arg(name = "amount") double amount) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (amount <= 0) {
            sendMessage(sender, "§cAmount must be greater than 0");
            return;
        }

        plugin.getCurrencyManager().removeCurrency(target.getUniqueId(), currencyType, amount);
        sendMessage(sender, "§aTook §e" + amount + " " + currencyType + " §afrom §e" + target.getName());

        if (target.isOnline()) {
            sendMessage(target, "§c" + amount + " " + currencyType + " was taken from you");
        }
    }

    @SubCommand(
        name = "set",
        description = "Set player currency to a specific amount",
        permission = "CelestialDungeons.currency.set"
    )
    @CommandUsage("/edcurrency set <player> <currency> <amount>")
    public void onSet(CommandSender sender,
                     @Arg(name = "player") String playerName,
                     @Arg(name = "currency") String currencyType,
                     @Arg(name = "amount") double amount) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (amount < 0) {
            sendMessage(sender, "§cAmount cannot be negative");
            return;
        }

        plugin.getCurrencyManager().setCurrency(target.getUniqueId(), currencyType, amount);
        sendMessage(sender, "§aSet §e" + target.getName() + "'s " + currencyType + " §ato §e" + amount);

        if (target.isOnline()) {
            sendMessage(target, "§aYour " + currencyType + " was set to §e" + amount);
        }
    }

    @SubCommand(
        name = "reset",
        description = "Reset player currency",
        permission = "CelestialDungeons.currency.reset"
    )
    @CommandUsage("/edcurrency reset <player> [currency]")
    public void onReset(CommandSender sender,
                       @Arg(name = "player") String playerName,
                       @Arg(name = "currency", optional = true) @DefaultString("all") String currencyType) {

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sendMessageKey(sender, "errors.player-not-found", "{player}", playerName);
            return;
        }

        if (currencyType.equalsIgnoreCase("all")) {
            plugin.getCurrencyManager().setCurrency(target.getUniqueId(), "coins", 0);
            plugin.getCurrencyManager().setCurrency(target.getUniqueId(), "tokens", 0);
            plugin.getCurrencyManager().setCurrency(target.getUniqueId(), "souls", 0);
            sendMessage(sender, "§aReset all currencies for §e" + target.getName());
        } else {
            plugin.getCurrencyManager().setCurrency(target.getUniqueId(), currencyType, 0);
            sendMessage(sender, "§aReset " + currencyType + " for §e" + target.getName());
        }

        if (target.isOnline()) {
            sendMessage(target, "§cYour " + (currencyType.equalsIgnoreCase("all") ? "currencies were" : currencyType + " was") + " reset");
        }
    }
}
