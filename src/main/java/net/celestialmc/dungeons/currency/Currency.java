package net.celestialmc.dungeons.currency;

import net.celestialmc.dungeons.util.NumberFormatter;

/**
 * A currency defined in config.yml.
 *
 * @param id          lowercase key used in configs, commands, placeholders and the database
 * @param displayName MiniMessage name
 * @param format      MiniMessage template for amounts, {amount} is replaced with the short number
 * @param starting    balance given to new players
 */
public record Currency(String id, String displayName, String format, double starting) {

    /** MiniMessage string such as {@code <green>$1.2K}. */
    public String display(double amount) {
        return format.replace("{amount}", NumberFormatter.format(amount));
    }
}
