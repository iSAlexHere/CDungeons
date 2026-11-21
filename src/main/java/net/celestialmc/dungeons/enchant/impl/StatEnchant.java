package net.celestialmc.dungeons.enchant.impl;

import net.celestialmc.dungeons.enchant.Enchant;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;

/**
 * Passive enchant that adds its value to one multiplier type.
 * Sharpness (damage), Greed (money), Soul Harvest (souls) and Wisdom (xp) are all this class
 * with a different {@code target}. value = additive bonus, e.g. 0.5 means +50%.
 */
public final class StatEnchant extends Enchant {

    private String target = "damage";

    public StatEnchant(String id) {
        super(id);
    }

    @Override
    protected void loadExtra(ConfigurationSection section) {
        target = section.getString("target", target).toLowerCase(Locale.ROOT);
    }

    @Override
    public double multiplierBonus(String type, int level) {
        return type.equals(target) ? Math.max(0, value(level)) : 0;
    }
}
