package net.celestialmc.dungeons.enchant.impl;

import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

/**
 * Chance on kill to run console commands (Key Finder: give crate keys with any crates plugin).
 * value = an amount exposed to the commands as {amount}. Placeholders: {player}, {amount}.
 */
public final class CommandEnchant extends Enchant {

    private List<String> commands = List.of();
    private String message = "";

    public CommandEnchant(String id) {
        super(id);
    }

    @Override
    protected void loadExtra(ConfigurationSection section) {
        commands = List.copyOf(section.getStringList("commands"));
        message = section.getString("message", "");
    }

    @Override
    public Trigger trigger() {
        return Trigger.KILL;
    }

    @Override
    public boolean canProc(EnchantContext context, int level) {
        return !commands.isEmpty();
    }

    @Override
    public void proc(EnchantContext context) {
        String amount = String.valueOf((long) Math.max(1, Math.floor(context.value())));
        for (String command : commands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    Text.replace(command, "player", context.player().getName(), "amount", amount));
        }
        if (!message.isEmpty()) {
            context.player().sendMessage(Text.mm(Text.replace(message, "player", context.player().getName(),
                    "amount", NumberFormatter.format(Double.parseDouble(amount)), "enchant", displayName())));
        }
    }
}
