package net.celestialmc.dungeons.gui;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantManager;
import net.celestialmc.dungeons.util.NumberFormatter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.List;

/** Enchant upgrades: left click x1, right click x10, shift click = as many as the player can afford. */
public final class EnchantsMenu extends Menu {

    public EnchantsMenu(CelestialDungeons plugin, Player viewer, PlayerData data, YamlConfiguration config) {
        super(plugin, viewer, data, config);
    }

    @Override
    protected void draw() {
        List<Integer> slots = slotList(config, "enchant-slots");
        int index = 0;
        for (Enchant enchant : plugin.enchants().all()) {
            if (index >= slots.size()) break;
            int level = data.enchantLevel(enchant.id());
            boolean maxed = level >= enchant.maxLevel();
            String state = maxed ? "maxed" : plugin.enchants().meetsRequirements(data, enchant) ? "enchant" : "locked";
            ConfigurationSection template = config.getConfigurationSection("templates." + state);
            if (template == null) template = config.getConfigurationSection("templates.enchant");
            if (template == null) continue;
            EnchantManager.Quote max = maxed ? new EnchantManager.Quote(0, 0) : plugin.enchants().quote(data, enchant, Integer.MAX_VALUE);
            set(slots.get(index++), item(template, enchant.icon(),
                    "name", enchant.displayName(),
                    "description", String.join("\n", enchant.description()),
                    "level", NumberFormatter.commas(level),
                    "max_level", NumberFormatter.commas(enchant.maxLevel()),
                    "cost", plugin.currencies().display(enchant.currency(), enchant.cost(level)),
                    "max_levels", NumberFormatter.commas(max.levels()),
                    "max_cost", plugin.currencies().display(enchant.currency(), max.cost()),
                    "chance", trim(enchant.chance(level)),
                    "next_chance", trim(enchant.chance(Math.min(enchant.maxLevel(), level + 1))),
                    "value", NumberFormatter.format(enchant.value(level)),
                    "next_value", NumberFormatter.format(enchant.value(Math.min(enchant.maxLevel(), level + 1))),
                    "required_level", String.valueOf(enchant.requiredLevel()),
                    "required_rebirths", String.valueOf(enchant.requiredRebirths()),
                    "custom_model_data", String.valueOf(enchant.customModelData())),
                    event -> {
                        // Purchases always act on the viewer's own live profile.
                        int amount = event.isShiftClick() ? Integer.MAX_VALUE : event.isRightClick() ? 10 : 1;
                        plugin.enchants().upgrade(viewer, enchant, amount);
                        render();
                    });
        }
    }

    private static String trim(double percent) {
        return NumberFormatter.format(Math.round(percent * 100.0) / 100.0);
    }
}
