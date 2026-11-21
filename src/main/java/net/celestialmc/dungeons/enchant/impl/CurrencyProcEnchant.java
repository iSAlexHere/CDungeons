package net.celestialmc.dungeons.enchant.impl;

import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;

/** Chance on kill to find extra currency (Gem Finder). value = amount found. */
public final class CurrencyProcEnchant extends Enchant {

    private String target = "gems";
    private boolean applyMultipliers = true;

    public CurrencyProcEnchant(String id) {
        super(id);
    }

    @Override
    protected void loadExtra(ConfigurationSection section) {
        target = section.getString("target", target).toLowerCase(Locale.ROOT);
        applyMultipliers = section.getBoolean("apply-multipliers", applyMultipliers);
    }

    @Override
    public Trigger trigger() {
        return Trigger.KILL;
    }

    @Override
    public void proc(EnchantContext context) {
        if (!context.plugin().currencies().exists(target)) return;
        double amount = context.value();
        if (applyMultipliers) amount *= context.plugin().multipliers().get(context.player(), context.data(), target);
        if (amount <= 0) return;
        context.data().add(target, amount);
        context.plugin().rewards().add(context.player(), target, amount);
    }
}
